package vn.minerua.lumen;

import com.google.gson.JsonParser;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.URI;
import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.Test;

import static java.nio.charset.StandardCharsets.UTF_8;
import static org.junit.jupiter.api.Assertions.*;

class NimAdvisorTest {
    private final RenderTuning.Stats stats = new RenderTuning.Stats(
            new RenderTuning.Cpu(8,16,8,96),1280,720,60,13500,15000,251,2,false);
    private static final String ANSWER = """
            {"choices":[{"finish_reason":"stop","message":{"content":" QUALITY\\n"}}]}
            """;

    @Test void nemotronRequiresExplicitCloudOptInAndUsesOnlyMetrics() {
        assertThrows(IllegalArgumentException.class,
                () -> new NimAdvisor(Map.of("LUMEN_NIM_MODE","nemotron")));
        var client = new NimAdvisor(Map.of("LUMEN_NIM_MODE","nemotron","NVIDIA_API_KEY","test-only"));
        var body = client.payload(NimAdvisor.NEMOTRON,stats);
        var req = JsonParser.parseString(body).getAsJsonObject();
        assertEquals("nvidia/nemotron-3.5-super-vl-120b-a12b",req.get("model").getAsString());
        assertFalse(req.get("stream").getAsBoolean());
        assertFalse(req.getAsJsonObject("chat_template_kwargs").get("enable_thinking").getAsBoolean());
        assertEquals(32,req.get("max_tokens").getAsInt());
        assertFalse(body.contains("test-only"));
        assertFalse(body.contains("image_url"));
        assertEquals(URI.create("https://integrate.api.nvidia.com/v1/chat/completions"),client.request(body).uri());
        assertEquals("Bearer test-only",client.request(body).headers().firstValue("Authorization").orElseThrow());
    }

    @Test void localNemotronBridgeCannotForwardTheGameKey() {
        var local = new NimAdvisor(Map.of("NVIDIA_API_KEY","test-only"));
        var body = local.payload(NimAdvisor.NEMOTRON,stats);
        assertFalse(body.contains("chat_template_kwargs"));
        assertFalse(body.contains("test-only"));
        assertTrue(local.request(body).headers().firstValue("Authorization").isEmpty());
        assertEquals("127.0.0.1", local.request(body).uri().getHost());
    }

    @Test void acceptsOnlyOneCompletePreset() {
        assertEquals(RenderTuning.Mode.QUALITY, NimAdvisor.parse(ANSWER));
        for (String bad : new String[]{"AUTO FAST", "1", "quality", "FAST now", "run a command", ""}) {
            assertThrows(IllegalArgumentException.class, () -> NimAdvisor.parse(ANSWER.replace("QUALITY",bad)));
        }
        assertThrows(IllegalArgumentException.class, () -> NimAdvisor.parse(ANSWER.replace("stop","length")));
        assertThrows(RuntimeException.class, () -> NimAdvisor.parse("{}"));
    }

    @Test void cloudTokenOnlyGoesToFixedNvidiaEndpoint() {
        var env = Map.of("LUMEN_NIM_MODE","cloud", "NVIDIA_API_KEY","test-only", "LUMEN_NIM_PORT","9999");
        var request = new NimAdvisor(env).request("{}");
        assertEquals(URI.create("https://integrate.api.nvidia.com/v1/chat/completions"),request.uri());
        assertEquals("Bearer test-only", request.headers().firstValue("Authorization").orElseThrow());
        assertThrows(IllegalArgumentException.class, () -> new NimAdvisor(Map.of("LUMEN_NIM_MODE","cloud")));
        assertThrows(IllegalArgumentException.class, () -> new NimAdvisor(Map.of("LUMEN_NIM_MODE","arbitrary")));
        assertThrows(IllegalArgumentException.class, () -> new NimAdvisor(Map.of("LUMEN_NIM_PORT","65536")));
        assertThrows(IllegalArgumentException.class, () -> new NimAdvisor(Map.of("LUMEN_NIM_MODEL","a\nb")));
    }

    @Test void loopbackDiscoversLocalModelAndSendsOnlyMetrics() throws Exception {
        var body = new AtomicReference<String>();
        var auth = new AtomicReference<String>();
        var server = HttpServer.create(new InetSocketAddress("127.0.0.1",0),0);
        server.createContext("/v1/", e -> {
            try (e) {
                if (e.getRequestHeaders().containsKey("Authorization")) auth.set("unexpected");
                boolean models = e.getRequestURI().getPath().equals("/v1/models");
                if (!models) body.set(new String(e.getRequestBody().readAllBytes(),UTF_8));
                var bytes = (models ? "{\"data\":[{\"id\":\"test/model\"}]}" : ANSWER).getBytes(UTF_8);
                e.sendResponseHeaders(200,bytes.length);
                e.getResponseBody().write(bytes);
            }
        });
        server.start();
        try {
            var advisor = new NimAdvisor(Map.of("LUMEN_NIM_PORT",String.valueOf(server.getAddress().getPort()),
                    "NVIDIA_API_KEY","do-not-send"));
            assertEquals(RenderTuning.Mode.QUALITY, advisor.recommend(stats));
            assertNull(auth.get());
            var request = JsonParser.parseString(body.get()).getAsJsonObject();
            assertFalse(body.get().contains("do-not-send"));
            assertEquals("test/model",request.get("model").getAsString());
            var content = request.getAsJsonArray("messages").get(1).getAsJsonObject().get("content").getAsString();
            var metrics = JsonParser.parseString(content).getAsJsonObject();
            assertEquals(9,metrics.size());
            assertEquals(15000,metrics.get("p90Us").getAsInt());
            assertEquals(96,metrics.getAsJsonObject("cpu").get("l3MiB").getAsInt());
        } finally { server.stop(0); }
    }

    @Test void rejectsRedirectsAndUnboundedBodies() throws Exception {
        for (int code : new int[]{307,429,200}) {
            var server = HttpServer.create(new InetSocketAddress("127.0.0.1",0),0);
            server.createContext("/v1/chat/completions", e -> {
                try(e) {
                    if (code==307) e.getResponseHeaders().set("Location","/answer");
                    var bytes = (code==200?" ".repeat(32768)+ANSWER:ANSWER).getBytes(UTF_8);
                    e.sendResponseHeaders(code,bytes.length);
                    e.getResponseBody().write(bytes);
                }
            });
            server.createContext("/answer",e -> {
                try(e) {
                    var bytes=ANSWER.getBytes(UTF_8);
                    e.sendResponseHeaders(200,bytes.length);
                    e.getResponseBody().write(bytes);
                }
            });
            server.start();
            try {
                var advisor = new NimAdvisor(Map.of("LUMEN_NIM_PORT", String.valueOf(server.getAddress().getPort()),
                        "LUMEN_NIM_MODEL","test"));
                assertThrows(IOException.class, () -> advisor.recommend(stats));
            } finally { server.stop(0); }
        }
    }
}
