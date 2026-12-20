package vn.minerua.lumen;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import org.betterLostItems.salts_anti_aliasing.client.SaltsAntiAliasingClient;
import org.betterLostItems.salts_anti_aliasing.client.config.*;
import org.betterLostItems.salts_anti_aliasing.client.render.vulkan.fsr.FsrRuntime;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import java.io.IOException;
import java.nio.file.*;

public final class Lumen implements ClientModInitializer {
    public static final Logger LOG = LoggerFactory.getLogger("LumenRTX");
    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("lumenrtx.txt");
    private static final Path PATH_FILE = FILE.resolveSibling("lumenrtx-path.txt");
    private static final AntiAliasingMode FG = AntiAliasingMode.FSR3_SUPER_RESOLUTION_FRAME_GENERATION;
    private static AntiAliasingMode previous;
    private static final DlssQualityPreset[] MODES = { DlssQualityPreset.QUALITY, DlssQualityPreset.BALANCED,
            DlssQualityPreset.PERFORMANCE, DlssQualityPreset.DLAA };
    static volatile boolean enabled = true;
    static volatile boolean paths;
    static final RenderTuning TUNING = new RenderTuning(Integer.getInteger("lumen.targetFps", 60));
    private KeyMapping quality, shadows, pathKey, frames, tuning, nim, neural;
    private int revision;
    private boolean pending;
    private long lastRequest;
    private net.minecraft.client.multiplayer.ClientLevel lastLevel;
    private AntiAliasingMode lastMode;
    private boolean lastPaths;
    private final FrameMonitor monitor = new FrameMonitor();

    @Override public void onInitializeClient() {
        try {
            if (Files.isRegularFile(FILE)) enabled = !"off".equalsIgnoreCase(Files.readString(FILE).strip());
        } catch (IOException e) { LOG.warn("Cannot read {}", FILE, e); }
        try {
            paths = Files.isRegularFile(PATH_FILE) && "on".equalsIgnoreCase(Files.readString(PATH_FILE).strip());
        } catch (IOException e) { LOG.warn("Cannot read {}", PATH_FILE, e); }
        var category = KeyMapping.Category.register(Identifier.parse("lumenrtx:video"));
        quality = key("dlss", InputConstants.KEY_F8, category);
        shadows = key("shadows", InputConstants.KEY_F7, category);
        frames = key("frames", InputConstants.KEY_F9, category);
        pathKey = key("paths", InputConstants.KEY_F10, category);
        tuning = key("tuning", InputConstants.KEY_U, category);
        nim = key("nim", InputConstants.KEY_J, category);
        neural = key("neural", InputConstants.KEY_Y, category);
        CpuProbe.start(TUNING);
        ClientTickEvents.END_CLIENT_TICK.register(this::tick);
        LOG.info("Iris {} · RT preference {}", FabricLoader.getInstance().getModContainer("iris")
            .map(c -> c.getMetadata().getVersion().getFriendlyString()).orElse("absent"), enabled);
    }

    private KeyMapping key(String name, int code, KeyMapping.Category category) {
        return KeyMappingHelper.registerKeyMapping(new KeyMapping("key.lumenrtx." + name,
                InputConstants.Type.KEYBOARD, code, category));
    }

    private void tick(Minecraft mc) {
        var rt = SaltsAntiAliasingClient.runtimeOrNull();
        if (rt == null) return;
        while (quality.consumeClick()) cycle(mc);
        while (frames.consumeClick()) toggleFrames(mc);
        while (pathKey.consumeClick()) togglePath(mc);
        if (lastLevel != mc.level || lastMode != rt.activeMode() || lastPaths != paths) {
            revision++;
            lastLevel = mc.level;
            lastMode = rt.activeMode();
            lastPaths = paths;
            TUNING.reset();
        }
        while (tuning.consumeClick()) select(mc, TUNING.mode().next(), false);
        while (neural.consumeClick()) {
            revision++;
            NeuralMotion.enabled = !NeuralMotion.enabled;
            TUNING.reset();
            String state = !NeuralMotion.available() ? "failed" : NeuralMotion.enabled ? "on" : "off";
            say(mc, Component.translatable("lumenrtx.neural_" + state));
        }
        while (shadows.consumeClick()) {
            enabled = !enabled;
            revision++;
            TUNING.reset();
            try { Files.writeString(FILE, enabled ? "on" : "off"); }
            catch (IOException e) { LOG.warn("Cannot save {}", FILE, e); }
            String status = !enabled ? "off" : !Shadows.available() ? "unsupported" :
                !lightingReady() ? "needs_dlss" : "on";
            say(mc, Component.translatable("lumenrtx." + status));
        }
        while (nim.consumeClick()) requestNim(mc);
        Shadows.tick(mc, (enabled || paths) && lightingReady());
        if (rt.activeMode() == FG && mc.level != null && mc.player != null) {
            var fsr = FsrRuntime.instance();
            var message = monitor.sample(fsr.isFrameGenerationSwapchainActive(), fsr.isFrameGenerationOutputConfirmed(),
                    fsr.renderedPresentCount(), fsr.frameGenerationPresentCount());
            if (message != null) {
                LOG.info("FSR 3 FG {} · {}", message, rt.frameGenerationStatusText());
                say(mc, Component.translatable("lumenrtx.fg_" + message));
            }
        } else monitor.reset();
    }

    private void select(Minecraft mc, RenderTuning.Mode mode, boolean fromNim) {
        revision++;
        TUNING.select(mode);
        String source = fromNim ? "NVIDIA NIM" : "Lumen RTX";
        say(mc, Component.translatable("lumenrtx.profile", source, mode.name(), TUNING.rays()));
    }

    private void requestNim(Minecraft mc) {
        var stats = TUNING.stats();
        if (!paths || !Shadows.available() || !lightingReady() || mc.level == null ||
                mc.level.dimension() != net.minecraft.world.level.Level.OVERWORLD || stats == null) {
            say(mc, Component.translatable("lumenrtx.nim_warmup"));
            return;
        }
        long now = System.nanoTime();
        if (pending || (lastRequest != 0 && now - lastRequest < 30_000_000_000L)) {
            say(mc, Component.translatable("lumenrtx.nim_wait"));
            return;
        }
        final NimAdvisor advisor;
        try { advisor = new NimAdvisor(System.getenv()); }
        catch (IllegalArgumentException e) {
            say(mc, Component.translatable("lumenrtx.nim_config"));
            return;
        }
        int token = revision;
        pending = true;
        lastRequest = now;
        say(mc, Component.translatable("lumenrtx.nim_pending", stats.p90Us() / 1000.0));
        Thread.ofVirtual().name("Lumen NIM").start(() -> {
            RenderTuning.Mode answer = null;
            try { answer = advisor.recommend(stats); }
            catch (InterruptedException e) { Thread.currentThread().interrupt(); }
            catch (IOException | RuntimeException e) {
                // Never log response bodies, headers, keys or an untrusted exception message.
                LOG.warn("NIM request failed ({})", e.getClass().getSimpleName());
            }
            var result = answer;
            mc.execute(() -> {
                pending = false;
                if (revision != token || lastLevel != mc.level || !paths) return;
                var current = TUNING.stats();
                if (result == null || current == null || current.width() != stats.width()
                        || current.height() != stats.height() || current.frameGeneration() != stats.frameGeneration()) {
                    say(mc, Component.translatable("lumenrtx.nim_unavailable"));
                } else select(mc, result, true);
            });
        });
    }

    static boolean lightingReady() {
        var rt = SaltsAntiAliasingClient.runtime();
        return usingDlss() ? rt.dlssRuntimeStatus().ready()
                : rt.activeMode() == FG && FsrRuntime.instance().isUpscalingReady();
    }

    static void toggleFrames(Minecraft mc) {
        var rt = SaltsAntiAliasingClient.runtime();
        if (!rt.canUseAntiAliasing()) { say(mc, Component.translatable("lumenrtx.vulkan")); return; }
        if (rt.activeMode() == FG) {
            var restore = previous;
            if (restore == null || !rt.canConfigureMode(restore))
                restore = rt.dlssRuntimeStatus().ready() ? AntiAliasingMode.DLSS_SUPER_RESOLUTION : AntiAliasingMode.OFF;
            previous = null;
            var selected = rt.setMode(restore);
            say(mc, Component.translatable("lumenrtx.fg_off", selected.displayName()));
            return;
        }
        if (!rt.canSelectMode(FG)) {
            say(mc, Component.translatable("lumenrtx.fg_unavailable", rt.modeUnavailableReason(FG)));
            return;
        }
        previous = rt.activeMode();
        if (rt.setMode(FG) != FG) {
            rt.setMode(previous);
            previous = null;
            say(mc, Component.translatable("lumenrtx.fg_unavailable", rt.fsrRuntimeStatus().name()));
            return;
        }
        say(mc, Component.translatable("lumenrtx.fg_pending"));
    }

    static void togglePath(Minecraft mc) {
        paths = !paths;
        try { Files.writeString(PATH_FILE, paths ? "on" : "off"); }
        catch (IOException e) { LOG.warn("Cannot save {}", PATH_FILE, e); }
        var status = !paths ? "paths_off" : !Shadows.available() ? "unsupported"
                : !lightingReady() ? "needs_dlss" : "paths_on";
        say(mc, Component.translatable("lumenrtx." + status));
    }

    static boolean usingDlss() {
        return SaltsAntiAliasingClient.runtime().activeMode() == AntiAliasingMode.DLSS_SUPER_RESOLUTION;
    }

    static void cycle(Minecraft mc) {
        var rt = SaltsAntiAliasingClient.runtime();
        if (!rt.canUseAntiAliasing()) { say(mc, Component.translatable("lumenrtx.vulkan")); return; }
        if (!rt.dlssRuntimeStatus().ready()) {
            say(mc, Component.translatable("lumenrtx.setup", rt.dlssRuntimeStatus().name()));
            return;
        }
        int next = usingDlss() ? java.util.List.of(MODES).indexOf(rt.dlssQualityPreset()) + 1 : 0;
        if (next == MODES.length) {
            rt.setMode(AntiAliasingMode.OFF);
            say(mc, Component.translatable("lumenrtx.disabled"));
        } else {
            rt.setDlssQualityPreset(MODES[next]);
            if (!usingDlss()) rt.setMode(AntiAliasingMode.DLSS_SUPER_RESOLUTION);
            say(mc, Component.literal("Lumen RTX · " + rt.activeMode().displayName() + " · " + rt.dlssQualityPreset().displayName()));
        }
    }

    private static void say(Minecraft mc, Component message) {
        if (mc.player != null) mc.player.sendOverlayMessage(message);
        LOG.info("{}", message.getString());
    }
}
