package vn.minerua.lumen.mixin;

import com.mojang.renderpearl.backend.vulkan.VulkanDevice;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import vn.minerua.lumen.Shadows;
import vn.minerua.lumen.NeuralMotion;

@Mixin(VulkanDevice.class)
abstract class DeviceMixin {
    @Inject(method = "<init>", at = @At("RETURN"))
    private void lumen$open(CallbackInfo ci) {
        Shadows.open(((VulkanDevice)(Object)this).vkDevice());
    }

    @Inject(method = "close", at = @At("HEAD"))
    private void lumen$close(CallbackInfo ci) {
        Shadows.close(((VulkanDevice)(Object)this).vkDevice());
        NeuralMotion.close();
    }
}
