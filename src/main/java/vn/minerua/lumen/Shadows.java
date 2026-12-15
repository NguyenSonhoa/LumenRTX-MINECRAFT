package vn.minerua.lumen;

import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.renderpearl.api.GpuFormat;
import com.mojang.renderpearl.api.textures.GpuTexture;
import com.mojang.renderpearl.backend.vulkan.VulkanGpuTextureView;
import net.minecraft.client.Minecraft;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.dimension.DimensionType.Skybox;
import org.betterLostItems.salts_anti_aliasing.client.render.vulkan.VulkanSceneTemporalController;
import org.lwjgl.vulkan.*;
import static org.lwjgl.vulkan.VK12.*;

public final class Shadows {
    private static volatile BlockScene scene;
    private static volatile boolean capable;
    private static RayPass pass;
    private static int cooldown;
    private static boolean lastCaptureHadColors;
    private static long evaluations, dispatches, pathFrames;
    private static boolean formatWarned;
    private static boolean useIris = FabricLoader.getInstance().isModLoaded("iris");

    private static Sunlight sunlight(float angle, float rainBrightness) {
        if (useIris) {
            try {
                var rotation = IrisLight.rotation();
                if (rotation != null) return Sunlight.of(angle, rainBrightness, rotation, true);
            } catch (RuntimeException | LinkageError e) {
                useIris = false;
                Lumen.LOG.warn("Iris light direction unavailable, using the vanilla sun", e);
            }
        }
        return Sunlight.of(angle, rainBrightness, 0f, false);
    }

    public static void open(VkDevice device) {
        var c = device.getCapabilities();
        capable = !Boolean.getBoolean("lumen.disableRT") && c.VK_KHR_ray_query &&
                c.VK_KHR_acceleration_structure && c.VK_KHR_push_descriptor;
        Lumen.LOG.info("Vulkan ray query device enabled={}", capable);
    }

    public static void close(VkDevice device) {
        if (pass != null && pass.device == device) {
            vkDeviceWaitIdle(device);
            pass.close();
            pass = null;
        }
        scene = null;
        capable = false;
        Lumen.LOG.info("Device closed · DLSS successes={} · RT frames={} · Path tracing frames={}", evaluations, dispatches, pathFrames);
    }

    static boolean available() { return capable; }

    // Only the client thread touches live blocks. Never request chunks from the server.
    static void tick(Minecraft mc, boolean active) {
        var level = mc.level;
        if (!capable || !active || level == null || level.dimension() != Level.OVERWORLD || mc.player == null) {
            cooldown = 0;
            scene = null;
            return;
        }
        var center = mc.gameRenderer.mainCamera().blockPosition();
        if (center == null || !level.hasChunkAt(center)) { scene = null; return; }
        if (cooldown-- > 0 && scene != null && Lumen.paths == lastCaptureHadColors) return;
        cooldown = 3;
        var pos = new BlockPos.MutableBlockPos();
        boolean captureColors = Lumen.paths;
        lastCaptureHadColors = captureColors;
        var next = BlockScene.captureMaterials(center.getX(), center.getY(), center.getZ(), (x,y,z) -> {
            var block = level.getBlockState(pos.set(x,y,z));
            if (!block.isSolidRender()) return 0;
            if (!captureColors) return BlockScene.pack(0xffffff, 0);
            int rgb = block.getMapColor(level, pos).col;
            return BlockScene.pack(rgb == 0 ? 0x999999 : rgb, block.getLightEmission());
        });
        if (!next.matches(scene)) scene = next;
    }

    public static void evaluated(int result) {
        if (result == 0 && ++evaluations == 1) Lumen.LOG.info("First DLSS evaluation succeeded");
        if (result != 0) Lumen.LOG.warn("DLSS evaluation returned {}", result);
    }

    public static void draw(VkCommandBuffer cmd, TextureTarget target) {
        draw(cmd, target, target);
    }

    public static void draw(VkCommandBuffer cmd, TextureTarget target, TextureTarget depthTarget) {
        var blocks = scene;
        boolean paths = Lumen.paths;
        if (!capable || (!Lumen.enabled && !paths) || blocks == null || blocks.runs().length == 0
                || target == null || depthTarget == null) return;
        try {
            var state = Minecraft.getInstance().gameRenderer.gameRenderState().levelRenderState;
            var sky = state.skyRenderState;
            var eye = state.cameraRenderState.pos;
            var temporal = VulkanSceneTemporalController.instance();
            if (sky.skybox != Skybox.OVERWORLD || eye == null || !temporal.hasValidFrameMatrices()) return;
            var sun = sunlight(sky.sunAngle, sky.rainBrightness);
            if (!paths && !(sun.strength() > 0.001f)) return;
            float x = (float)(eye.x - blocks.x()), y = (float)(eye.y - blocks.y()), z = (float)(eye.z - blocks.z());
            if (Math.max(Math.max(Math.abs(x), Math.abs(y)), Math.abs(z)) > 6f) return;
            var format = target.getColorTexture().getFormat();
            if (!(target.getColorTextureView() instanceof VulkanGpuTextureView color)
                || !(depthTarget.getDepthTextureView() instanceof VulkanGpuTextureView depth)
                || (format != GpuFormat.RGBA8_UNORM && format != GpuFormat.RGBA16_FLOAT)
                || (color.texture().usage() & GpuTexture.USAGE_COPY_DST) == 0
                || color.texture().getWidth(0) != depth.texture().getWidth(0)
                || color.texture().getHeight(0) != depth.texture().getHeight(0)) {
                if (!formatWarned) Lumen.LOG.warn("Skipping unsupported scene target {}", format);
                formatWarned = true;
                return;
            }
            if (pass == null) {
                pass = new RayPass(cmd.getDevice());
                pass.init();
            }
            if (cmd.getDevice() != pass.device) return;
            pass.record(cmd, blocks, color, depth, temporal.currentJitteredClipToWorldArray(),
                    x, y, z, sun, format == GpuFormat.RGBA16_FLOAT, Lumen.enabled, paths);
            if (paths && ++pathFrames == 1)
                Lumen.LOG.info("Path tracing active · 2 diffuse bounces · {}x{} · {} · {}", target.width, target.height, format, sun);
            if (++dispatches == 1) Lumen.LOG.info("First RT shadow dispatch {}x{} · {} instances · {} · {}",
                    target.width, target.height, blocks.runs().length, format, sun);
        } catch (RuntimeException | LinkageError e) {
            capable = false;
            Lumen.LOG.error("Ray pass disabled for this device. Upscaling remains independent", e);
        }
    }
}
