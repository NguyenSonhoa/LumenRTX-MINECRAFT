package vn.minerua.lumen.mixin;

import com.mojang.renderpearl.backend.vulkan.*;
import com.mojang.renderpearl.backend.vulkan.init.*;
import org.lwjgl.vulkan.*;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import vn.minerua.lumen.Lumen;
import java.util.HashSet;
import java.util.Set;

@Mixin(VulkanBackend.class)
abstract class BackendMixin {
    // Work inside the factory, after Salt's and Iris have contributed their requirements.
    @ModifyVariable(method = "createDevice(Lcom/mojang/renderpearl/backend/vulkan/init/FeatureSet;Lcom/mojang/renderpearl/backend/vulkan/VulkanPhysicalDevice;)Lorg/lwjgl/vulkan/VkDevice;",
            at = @At("HEAD"), argsOnly = true, ordinal = 0)
    private static FeatureSet lumen$features(FeatureSet original, FeatureSet argument, VulkanPhysicalDevice gpu) {
        if (gpu.vkPhysicalDeviceProperties().vendorID() != 0x10de || Boolean.getBoolean("lumen.disableRT")) return original;
        var required = Set.of("VK_KHR_acceleration_structure", "VK_KHR_ray_query",
                "VK_KHR_deferred_host_operations", "VK_KHR_push_descriptor");
        if (!gpu.getMissingExtensions(required).isEmpty()) return original;
        var features = Set.of(
            new VulkanFeature(VulkanFeatureSets.VK12_FEATURES_STRUCT, "bufferDeviceAddress",
                VkPhysicalDeviceVulkan12Features.BUFFERDEVICEADDRESS),
            new VulkanFeature(new VulkanPNextStruct(VkPhysicalDeviceRayQueryFeaturesKHR.class), "rayQuery",
                VkPhysicalDeviceRayQueryFeaturesKHR.RAYQUERY),
            new VulkanFeature(new VulkanPNextStruct(VkPhysicalDeviceAccelerationStructureFeaturesKHR.class),
                "accelerationStructure", VkPhysicalDeviceAccelerationStructureFeaturesKHR.ACCELERATIONSTRUCTURE));
        if (!new FeatureSet("Lumen RTX", required, features).allFeaturesSupported(gpu.vkPhysicalDevice())) return original;
        var ext = new HashSet<>(original.extensions());
        ext.addAll(required);
        var enabled = new HashSet<>(original.features());
        enabled.addAll(features);
        Lumen.LOG.info("Enabling Vulkan ray queries on {}", gpu.deviceName());
        return new FeatureSet(original.name(), Set.copyOf(ext), Set.copyOf(enabled), original.condition());
    }
}
