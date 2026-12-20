package vn.minerua.lumen;

import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.GpuFormat;
import com.mojang.renderpearl.api.buffers.GpuBuffer;
import com.mojang.renderpearl.api.pipeline.*;
import com.mojang.renderpearl.api.textures.FilterMode;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;
import org.betterLostItems.salts_anti_aliasing.client.render.vulkan.VulkanSceneTemporalController;
import org.lwjgl.system.MemoryStack;

import java.util.Optional;

/** GPU-side motion refinement. DLSS consumes camera-space pixels, FSR FG consumes flipped presentation pixels. */
public final class NeuralMotion {
    private static RenderPipeline pipeline;
    private static GpuBuffer settings;
    private static TextureTarget history, refined;
    private static long lastFrame = -1, dlssFrames, fgFrames;
    private static boolean failed;
    static volatile boolean enabled = !Boolean.getBoolean("lumen.disableNeural");

    private NeuralMotion() {}

    static boolean available() { return !failed; }

    private static RenderPipeline build() {
        var layout = BindGroupLayout.builder();
        for (String texture : new String[]{"Flow","Current","History","Depth"})
            layout.withUniform(texture, UniformType.COMBINED_IMAGE_SAMPLER);
        layout.withUniform("MotionSettings", UniformType.UNIFORM_BUFFER);
        return RenderPipeline.builder(RenderPipelines.POST_PROCESSING_SNIPPET)
                .withLocation(Identifier.parse("lumenrtx:pipeline/neural_motion"))
                .withVertexShader(Identifier.withDefaultNamespace("core/screenquad"))
                .withFragmentShader(Identifier.parse("lumenrtx:post/neural_motion"))
                .withColorTargetState(new ColorTargetState(Optional.empty(), GpuFormat.RG16_FLOAT,
                        ColorTargetState.WRITE_RED | ColorTargetState.WRITE_GREEN))
                .withBindGroupLayout(layout.build())
                .withPrimitiveTopology(PrimitiveTopology.TRIANGLES).build();
    }

    private static boolean compatible(TextureTarget input, TextureTarget other) {
        return other != null && other.width == input.width && other.height == input.height
                && other.getColorTextureView() != null;
    }

    public static void dlss(TextureTarget scene, TextureTarget vectors, boolean reset) {
        if (!enabled || failed || scene == null || !compatible(scene, vectors)) {
            lastFrame = -1;
            return;
        }
        try {
            var temporal = VulkanSceneTemporalController.instance();
            long frame = temporal.frameIndex();
            var format = scene.getColorTexture().getFormat();
            if (!compatible(scene, history) || history.getColorTexture().getFormat() != format) {
                releaseImages();
                history = new TextureTarget("Lumen previous color", scene.width, scene.height, format, null);
            }
            if (!reset && !temporal.resetHistoryThisFrame() && temporal.hasValidFrameMatrices()
                    && lastFrame >= 0 && frame == lastFrame + 1) {
                refine(scene, scene, history, vectors, vectors, false);
                if (++dlssFrames == 1) Lumen.LOG.info("Neural motion active · DLSS input {}x{}", scene.width, scene.height);
            }
            history.copyColorFrom(scene);
            lastFrame = frame;
        } catch (RuntimeException | LinkageError e) { disable(e); }
    }

    public static void presentation(TextureTarget scene, TextureTarget current, TextureTarget previous,
                                    TextureTarget vectors, TextureTarget output) {
        lastFrame = -1;
        if (!enabled || failed || scene == null || !compatible(scene, vectors) || !compatible(scene, current)
                || !compatible(scene, previous) || !compatible(scene, output)) return;
        try {
            if (!VulkanSceneTemporalController.instance().hasValidFrameMatrices()) return;
            refine(scene, current, previous, vectors, output, true);
            if (++fgFrames == 1) Lumen.LOG.info("Neural motion active · FSR 3 FG input {}x{}", scene.width, scene.height);
        } catch (RuntimeException | LinkageError e) { disable(e); }
    }

    private static void refine(TextureTarget scene, TextureTarget current, TextureTarget previous,
                               TextureTarget vectors, TextureTarget output, boolean flip) {
        if (vectors.getColorTexture().getFormat() != GpuFormat.RG16_FLOAT
                || output.getColorTexture().getFormat() != GpuFormat.RG16_FLOAT || scene.getDepthTextureView() == null)
            throw new IllegalStateException("Unsupported motion target");
        if (pipeline == null) pipeline = build();
        var compiled = RenderSystem.getCompiledPipelineNullable(pipeline);
        if (compiled == null) throw new IllegalStateException("Neural motion shader unavailable");
        if (!compatible(scene, refined)) {
            if (refined != null) refined.destroyBuffers();
            refined = new TextureTarget("Lumen refined motion", scene.width, scene.height, GpuFormat.RG16_FLOAT, null);
        }
        var device = RenderSystem.getDevice();
        var encoder = device.createCommandEncoder();
        var temporal = VulkanSceneTemporalController.instance();
        try (var stack = MemoryStack.stackPush()) {
            var data = stack.malloc(16).putFloat(temporal.previousJitterTexelX() - temporal.currentJitterTexelX())
                    .putFloat(temporal.currentJitterTexelY() - temporal.previousJitterTexelY())
                    .putFloat(flip ? 1 : 0).putFloat(current.getColorTexture().getFormat() == GpuFormat.RGBA8_UNORM ? 1 : 0);
            if (settings == null || settings.isClosed()) settings = device.createBuffer(() -> "Lumen reprojection",
                    GpuBuffer.USAGE_UNIFORM | GpuBuffer.USAGE_COPY_DST, data.flip());
            else encoder.writeToBuffer(settings.slice(), data.flip());
        }

        var nearest = RenderSystem.getSamplerCache().getClampToEdge(FilterMode.NEAREST);
        var linear = RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR);
        try (var pass = encoder.createRenderPass(() -> "Lumen neural motion", refined.getColorTextureView(), Optional.empty())) {
            pass.setPipeline(compiled);
            RenderSystem.bindDefaultUniforms(pass);
            pass.setUniform("MotionSettings", settings);
            pass.setUniform("Current", current.getColorTextureView(), nearest);
            pass.setUniform("History", previous.getColorTextureView(), linear);
            pass.setUniform("Flow", vectors.getColorTextureView(), nearest);
            pass.setUniform("Depth", scene.getDepthTextureView(), nearest);
            pass.draw(3, 1, 0, 0);
        }
        // Publish only after a successful pass. Keep original depth and the unflipped FSR upscaler input.
        output.copyColorFrom(refined);
    }

    private static void disable(Throwable error) {
        failed = true;
        Lumen.LOG.error("Neural motion disabled. Retaining original motion vectors", error);
    }

    private static void releaseImages() {
        lastFrame = -1;
        if (history != null) history.destroyBuffers();
        if (refined != null) refined.destroyBuffers();
        history = refined = null;
    }

    public static void close() {
        releaseImages();
        if (settings != null && !settings.isClosed()) settings.close();
        settings = null;
        pipeline = null;
        failed = false;
        Lumen.LOG.info("Neural motion passes · DLSS={} · FSR FG={}", dlssFrames, fgFrames);
        dlssFrames = fgFrames = 0;
    }
}
