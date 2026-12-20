package vn.minerua.lumen.mixin;

import com.mojang.blaze3d.pipeline.TextureTarget;
import org.betterLostItems.salts_anti_aliasing.client.config.AntiAliasingMode;
import org.betterLostItems.salts_anti_aliasing.client.render.vulkan.VulkanSceneFsrController;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.vulkan.VkCommandBuffer;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import vn.minerua.lumen.Shadows;
import vn.minerua.lumen.NeuralMotion;

@Mixin(value = VulkanSceneFsrController.class, remap = false)
abstract class FsrMixin {
    @Shadow private TextureTarget sceneTarget;
    @Shadow private TextureTarget linearSceneTarget;
    @Shadow private AntiAliasingMode activeMode;
    @Shadow private TextureTarget motionVectorTarget;
    @Shadow private TextureTarget previousLinearSceneTarget;
    @Shadow private TextureTarget presentationMotionDepthTarget;
    @Shadow private boolean maskHistoryValid;

    @Inject(method = "generateTemporalMasks", at = @At("HEAD"))
    private void lumen$refinePresentation(boolean reset, CallbackInfo ci) {
        if (!reset && maskHistoryValid && activeMode == AntiAliasingMode.FSR3_SUPER_RESOLUTION_FRAME_GENERATION)
            NeuralMotion.presentation(sceneTarget, linearSceneTarget, previousLinearSceneTarget,
                    motionVectorTarget, presentationMotionDepthTarget);
    }

    // Before FidelityFX transitions inputs to read-only. Its linear color and
    // view-space depth live on separate targets. The HUD is composed later.
    @Inject(method = "prepareEvaluateResources", at = @At("HEAD"))
    private void lumen$shade(VkCommandBuffer cmd, MemoryStack stack, CallbackInfo ci) {
        if (activeMode == AntiAliasingMode.FSR3_SUPER_RESOLUTION_FRAME_GENERATION)
            Shadows.draw(cmd, linearSceneTarget, sceneTarget);
    }
}
