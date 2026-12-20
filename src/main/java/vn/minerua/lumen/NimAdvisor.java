package vn.minerua.lumen;

import com.google.gson.Gson;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse.BodyHandlers;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.List;
import java.util.Map;

/** One explicit request per key press. Only numeric performance data leaves the client. */
final class NimAdvisor {
    private static final URI CLOUD = URI.create("https://integrate.api.nvidia.com/v1/");
    static final String NEMOTRON = "nvidia/nemotron-3.5-super-vl-120b-a12b";
    private static final String TASK = """
            Select the path tracing preset for a real-time game. Reply with exactly one word:
            FAST, AUTO or QUALITY. FAST uses one path per pixel, AUTO adjusts between one and two,
            QUALITY uses three. Each path has up to two bounces. Times are in microseconds.
            Prefer AUTO for uncertain data or near the target. Choose FAST for sustained slow
            rendering and QUALITY only with ample headroom. Judge p90 against 1000000 / targetFps.
            Frame generation does not reduce the cost of a rendered frame.
            """;

    private final URI base;
    private final String model;
    private final String key;

    NimAdvisor(Map<String, String> env) {
        String provider = env.getOrDefault("LUMEN_NIM_MODE", "local").strip();
        model = provider.equals("nemotron") ? NEMOTRON : env.getOrDefault("LUMEN_NIM_MODEL",
                provider.equals("cloud") ? "meta/llama-3.3-70b-instruct" : "").strip();
        if (!model.isEmpty() && !model.matches("[A-Za-z0-9][A-Za-z0-9._:/-]{0,159}"))
            throw new IllegalArgumentException("Invalid model");
        switch (provider) {
            case "cloud", "nemotron" -> {
                base = CLOUD;
                key = env.getOrDefault("NVIDIA_API_KEY", "").strip();
                if (key.isEmpty() || model.isEmpty()) throw new IllegalArgumentException("Cloud not configured");
            }
            case "local" -> {
                int port = Integer.parseInt(env.getOrDefault("LUMEN_NIM_PORT", "8000"));
                if (port < 1 || port > 65535) throw new IllegalArgumentException("Invalid port");
                base = URI.create("http://127.0.0.1:" + port + "/v1/");
                key = null;
            }
            default -> throw new IllegalArgumentException("Invalid provider");
        }
    }

    String payload(String id, RenderTuning.Stats data) {
        var gson = new Gson();
        var messages = List.of(Map.of("role", "system", "content", TASK),
                Map.of("role", "user", "content", gson.toJson(data)));
        if (key != null && NEMOTRON.equals(id)) {
            return gson.toJson(Map.of("model", id, "messages", messages, "temperature", 0,
                    "max_tokens", 32, "stream", false, "seed", 42,
                    "chat_template_kwargs", Map.of("enable_thinking", false)));
        }
        return gson.toJson(Map.of("model", id, "messages", messages, "temperature", 0,
                "max_tokens", 16, "stream", false));
    }

    HttpRequest request(String body) {
        var r = HttpRequest.newBuilder(base.resolve(body == null ? "models" : "chat/completions")).timeout(Duration.ofSeconds(12))
                .header("Accept", "application/json");
        if (key != null) r.header("Authorization", "Bearer " + key);
        if (body != null) r.header("Content-Type", "application/json").POST(HttpRequest.BodyPublishers.ofString(body));
        return r.build();
    }

    private String send(HttpClient client, String body) throws IOException, InterruptedException {
        var response = client.send(request(body),
                BodyHandlers.limiting(BodyHandlers.ofString(StandardCharsets.UTF_8), 32768));
        if (response.statusCode() != 200) throw new IOException("HTTP " + response.statusCode());
        return response.body();
    }

    RenderTuning.Mode recommend(RenderTuning.Stats data) throws IOException, InterruptedException {
        try (var client = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(3))
                .proxy(HttpClient.Builder.NO_PROXY).followRedirects(HttpClient.Redirect.NEVER).build()) {
            String id = model;
            if (id.isEmpty()) {
                var models = JsonParser.parseString(send(client, null)).getAsJsonObject().getAsJsonArray("data");
                id = models.get(0).getAsJsonObject().get("id").getAsString();
                if (!id.matches("[A-Za-z0-9][A-Za-z0-9._:/-]{0,159}")) throw new IOException("Invalid model");
            }
            return parse(send(client, payload(id, data)));
        }
    }

    static RenderTuning.Mode parse(String json) {
        var choice = JsonParser.parseString(json).getAsJsonObject().getAsJsonArray("choices").get(0).getAsJsonObject();
        if (choice.has("finish_reason") && !"stop".equals(choice.get("finish_reason").getAsString()))
            throw new IllegalArgumentException("Incomplete output");
        var text = choice.getAsJsonObject("message").getAsJsonPrimitive("content");
        if (!text.isString()) throw new IllegalArgumentException("Invalid content");
        return RenderTuning.Mode.valueOf(text.getAsString().strip());
    }
}
