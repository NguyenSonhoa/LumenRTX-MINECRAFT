package vn.minerua.lumen.mixin;

import com.mojang.blaze3d.pipeline.TextureTarget;
import org.betterLostItems.salts_anti_aliasing.client.render.vulkan.VulkanSceneDlssController;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.vulkan.VkCommandBuffer;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;
import vn.minerua.lumen.Shadows;
import vn.minerua.lumen.NeuralMotion;

@Mixin(value = VulkanSceneDlssController.class, remap = false)
abstract class DlssMixin {
    @Shadow private TextureTarget sceneTarget;
    @Shadow private TextureTarget motionVectorTarget;
    @Shadow private boolean resetHistoryPending;
    @Unique private boolean lumen$beforeEvaluation;

    @Inject(method = "evaluateDlss", at = @At("HEAD"))
    private void lumen$begin(CallbackInfoReturnable<Integer> ci) {
        NeuralMotion.dlss(sceneTarget, motionVectorTarget, resetHistoryPending);
        lumen$beforeEvaluation = true;
    }

    // The bridge brackets one NVIDIA evaluation with two identical barriers.
    // Record only after the first, before upscaling and before UI composition.
    @Inject(method = "nativeResourceBarrier", at = @At("RETURN"))
    private void lumen$shade(VkCommandBuffer cmd, MemoryStack stack, CallbackInfo ci) {
        if (lumen$beforeEvaluation) {
            lumen$beforeEvaluation = false;
            Shadows.draw(cmd, sceneTarget);
        }
    }

    @Inject(method = "evaluateDlss", at = @At("RETURN"))
    private void lumen$result(CallbackInfoReturnable<Integer> ci) {
        Shadows.evaluated(ci.getReturnValueI());
    }
}
