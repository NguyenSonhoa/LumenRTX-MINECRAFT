package vn.minerua.lumen;

import com.mojang.renderpearl.backend.vulkan.VulkanGpuTextureView;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.system.MemoryUtil;
import org.lwjgl.vulkan.*;
import java.nio.*;
import java.util.ArrayDeque;
import java.util.Arrays;

import static org.lwjgl.vulkan.VK12.*;
import static org.lwjgl.vulkan.KHRAccelerationStructure.*;
import static org.lwjgl.vulkan.KHRPushDescriptor.*;

/** Single graphics queue. No CPU access to in-flight resources and no per-frame queue stalls. */
final class RayPass implements AutoCloseable {
    final VkDevice device;
    private final ArrayDeque<Runnable> releases = new ArrayDeque<>();
    private record Buffer(long handle, long address, long size) {}
    private record Tree(long handle, long address, long scratch) {}
    private Buffer vertices, instances, pixels, materials, radiance;
    private Tree cube, world;
    private int alignment, sequence;
    private BlockScene built;
    private long sampler, layout;
    private final long[] pipelines = new long[3];
    private static final int[] BINDINGS = {VK_DESCRIPTOR_TYPE_ACCELERATION_STRUCTURE_KHR,
        VK_DESCRIPTOR_TYPE_COMBINED_IMAGE_SAMPLER, VK_DESCRIPTOR_TYPE_COMBINED_IMAGE_SAMPLER,
        VK_DESCRIPTOR_TYPE_STORAGE_BUFFER, VK_DESCRIPTOR_TYPE_STORAGE_BUFFER, VK_DESCRIPTOR_TYPE_STORAGE_BUFFER};

    RayPass(VkDevice device) { this.device = device; }

    private static void check(int code) {
        if (code != VK_SUCCESS) throw new IllegalStateException("Vulkan result " + code);
    }

    void init() {
        try (var s = MemoryStack.stackPush()) {
            var props = VkPhysicalDeviceAccelerationStructurePropertiesKHR.calloc(s).sType$Default();
            vkGetPhysicalDeviceProperties2(device.getPhysicalDevice(),
                    VkPhysicalDeviceProperties2.calloc(s).sType$Default().pNext(props));
            alignment = props.minAccelerationStructureScratchOffsetAlignment();
            int usage = VK_BUFFER_USAGE_TRANSFER_DST_BIT | VK_BUFFER_USAGE_ACCELERATION_STRUCTURE_BUILD_INPUT_READ_ONLY_BIT_KHR;
            vertices = buffer(36 * 12, usage);
            instances = buffer(BlockScene.MAX * 64, usage);
            materials = buffer(BlockScene.VOLUME * 4, VK_BUFFER_USAGE_STORAGE_BUFFER_BIT | VK_BUFFER_USAGE_TRANSFER_DST_BIT);
            cube = tree(s, false, 12);
            world = tree(s, true, BlockScene.MAX);
            initPipeline(s);
        }
    }

    private Buffer buffer(long size, int usage) {
        try (var s = MemoryStack.stackPush()) {
            var out = s.mallocLong(1);
            var create = VkBufferCreateInfo.calloc(s).sType$Default().size(size)
                .usage(usage | VK_BUFFER_USAGE_SHADER_DEVICE_ADDRESS_BIT).sharingMode(VK_SHARING_MODE_EXCLUSIVE);
            check(vkCreateBuffer(device, create, null, out));
            long handle = out.get(0);
            try {
                var req = VkMemoryRequirements.calloc(s);
                vkGetBufferMemoryRequirements(device, handle, req);
                var memory = VkPhysicalDeviceMemoryProperties.calloc(s);
                vkGetPhysicalDeviceMemoryProperties(device.getPhysicalDevice(), memory);
                int type = -1;
                for (int i = 0; i < memory.memoryTypeCount(); i++) {
                    if ((req.memoryTypeBits() & (1 << i)) != 0 &&
                        (memory.memoryTypes(i).propertyFlags() & VK_MEMORY_PROPERTY_DEVICE_LOCAL_BIT) != 0) {
                        type = i;
                        break;
                    }
                }
                if (type < 0) throw new IllegalStateException("No device local memory");
                var flags = VkMemoryAllocateFlagsInfo.calloc(s).sType$Default().flags(VK_MEMORY_ALLOCATE_DEVICE_ADDRESS_BIT);
                check(vkAllocateMemory(device, VkMemoryAllocateInfo.calloc(s).sType$Default().pNext(flags)
                        .allocationSize(req.size()).memoryTypeIndex(type), null, out));
            } catch (RuntimeException e) {
                vkDestroyBuffer(device, handle, null);
                throw e;
            }
            long mem = out.get(0);
            releases.push(() -> { vkDestroyBuffer(device, handle, null); vkFreeMemory(device, mem, null); });
            check(vkBindBufferMemory(device, handle, mem, 0));
            long address = vkGetBufferDeviceAddress(device, VkBufferDeviceAddressInfo.calloc(s).sType$Default().buffer(handle));
            if (address == 0) throw new IllegalStateException("No Vulkan buffer address");
            return new Buffer(handle, address, size);
        }
    }

    private VkAccelerationStructureBuildGeometryInfoKHR.Buffer geometry(MemoryStack s, boolean top) {
        return buildInfo(s, top, top ? instances.address : vertices.address);
    }

    static VkAccelerationStructureBuildGeometryInfoKHR.Buffer buildInfo(MemoryStack s, boolean top, long address) {
        var g = VkAccelerationStructureGeometryKHR.calloc(1, s).sType$Default().flags(VK_GEOMETRY_OPAQUE_BIT_KHR);
        if (top) {
            g.geometryType(VK_GEOMETRY_TYPE_INSTANCES_KHR);
            g.geometry().instances().sType$Default().data().deviceAddress(address);
        } else {
            g.geometryType(VK_GEOMETRY_TYPE_TRIANGLES_KHR);
            g.geometry().triangles().sType$Default().vertexFormat(VK_FORMAT_R32G32B32_SFLOAT)
                    .vertexStride(12).maxVertex(35).indexType(VK_INDEX_TYPE_NONE_KHR).vertexData().deviceAddress(address);
        }
        return VkAccelerationStructureBuildGeometryInfoKHR.calloc(1, s).sType$Default()
            .type(top ? VK_ACCELERATION_STRUCTURE_TYPE_TOP_LEVEL_KHR : VK_ACCELERATION_STRUCTURE_TYPE_BOTTOM_LEVEL_KHR)
            .flags(top ? VK_BUILD_ACCELERATION_STRUCTURE_PREFER_FAST_BUILD_BIT_KHR : VK_BUILD_ACCELERATION_STRUCTURE_PREFER_FAST_TRACE_BIT_KHR)
            // LWJGL cannot infer geometryCount from the two alternative geometry pointer fields.
            .mode(VK_BUILD_ACCELERATION_STRUCTURE_MODE_BUILD_KHR).geometryCount(g.remaining()).pGeometries(g);
    }

    private Tree tree(MemoryStack s, boolean top, int max) {
        var info = geometry(s, top).get(0);
        var sizes = VkAccelerationStructureBuildSizesInfoKHR.calloc(s).sType$Default();
        vkGetAccelerationStructureBuildSizesKHR(device, VK_ACCELERATION_STRUCTURE_BUILD_TYPE_DEVICE_KHR,
                info, s.ints(max), sizes);
        var storage = buffer(sizes.accelerationStructureSize(), VK_BUFFER_USAGE_ACCELERATION_STRUCTURE_STORAGE_BIT_KHR);
        var scratch = buffer(sizes.buildScratchSize() + alignment - 1, VK_BUFFER_USAGE_STORAGE_BUFFER_BIT);
        var out = s.mallocLong(1);
        check(vkCreateAccelerationStructureKHR(device, VkAccelerationStructureCreateInfoKHR.calloc(s)
                .sType$Default().type(info.type()).buffer(storage.handle).size(storage.size), null, out));
        long as = out.get(0);
        releases.push(() -> vkDestroyAccelerationStructureKHR(device, as, null));
        long address = vkGetAccelerationStructureDeviceAddressKHR(device,
                VkAccelerationStructureDeviceAddressInfoKHR.calloc(s).sType$Default().accelerationStructure(as));
        if (address == 0) throw new IllegalStateException("No acceleration structure address");
        return new Tree(as, address, (scratch.address + alignment - 1) & -((long)alignment));
    }

    private void initPipeline(MemoryStack s) {
        var out = s.mallocLong(1);
        check(vkCreateSampler(device, VkSamplerCreateInfo.calloc(s).sType$Default()
                .minFilter(VK_FILTER_NEAREST).magFilter(VK_FILTER_NEAREST), null, out));
        sampler = out.get(0);
        releases.push(() -> vkDestroySampler(device, sampler, null));
        var bindings = VkDescriptorSetLayoutBinding.calloc(BINDINGS.length, s);
        for (int i = 0; i < BINDINGS.length; i++) {
            bindings.get(i).binding(i).descriptorType(BINDINGS[i]).descriptorCount(1).stageFlags(VK_SHADER_STAGE_COMPUTE_BIT);
        }
        check(vkCreateDescriptorSetLayout(device, VkDescriptorSetLayoutCreateInfo.calloc(s).sType$Default()
            .flags(VK_DESCRIPTOR_SET_LAYOUT_CREATE_PUSH_DESCRIPTOR_BIT_KHR).pBindings(bindings), null, out));
        long set = out.get(0);
        releases.push(() -> vkDestroyDescriptorSetLayout(device, set, null));
        var constants = VkPushConstantRange.calloc(1, s).stageFlags(VK_SHADER_STAGE_COMPUTE_BIT).size(128);
        check(vkCreatePipelineLayout(device, VkPipelineLayoutCreateInfo.calloc(s).sType$Default()
                .pSetLayouts(s.longs(set)).pPushConstantRanges(constants), null, out));
        layout = out.get(0);
        releases.push(() -> vkDestroyPipelineLayout(device, layout, null));
        RayShader.compile(code -> {
            check(vkCreateShaderModule(device, VkShaderModuleCreateInfo.calloc(s).sType$Default().pCode(code), null, out));
            long module = out.get(0);
            try {
                var compute = VkComputePipelineCreateInfo.calloc(1, s).sType$Default().layout(layout);
                compute.stage().sType$Default().stage(VK_SHADER_STAGE_COMPUTE_BIT).module(module).pName(s.UTF8("main"));
                // Specialize at initialization. A dynamic ray loop inflates register pressure even at one path.
                var map = VkSpecializationMapEntry.calloc(1, s).constantID(0).offset(0).size(4);
                var value = s.malloc(4);
                compute.stage().pSpecializationInfo(VkSpecializationInfo.calloc(s).pMapEntries(map).pData(value));
                for (int i = 0; i < pipelines.length; i++) {
                    value.putInt(0, i + 1);
                    check(vkCreateComputePipelines(device, 0, compute, null, out));
                    long pipeline = out.get(0);
                    pipelines[i] = pipeline;
                    releases.push(() -> vkDestroyPipeline(device, pipeline, null));
                }
            } finally { vkDestroyShaderModule(device, module, null); }
        });
    }

    static void writeCube(ByteBuffer data) {
        // Six faces, two triangles per face. Ray traversal uses double-sided geometry.
        for (int axis = 0; axis < 3; axis++) for (int side = 0; side < 2; side++) {
            for (int vertex : new int[]{0, 1, 3, 0, 3, 2}) {
                for (int i = 0; i < 3; i++) data.putFloat(i == axis ? side :
                        i == (axis + 1) % 3 ? vertex & 1 : vertex >> 1);
            }
        }
    }

    static void writeInstance(ByteBuffer dst, int run, long reference) {
        // VkAccelerationStructureInstanceKHR, row major 3x4 transform and two packed bitfields.
        dst.putFloat(run >>> 24).putFloat(0).putFloat(0).putFloat((byte)run);
        dst.putFloat(0).putFloat(1).putFloat(0).putFloat((byte)(run >>> 8));
        dst.putFloat(0).putFloat(0).putFloat(1).putFloat((byte)(run >>> 16));
        dst.putInt(0xff000000).putInt(VK_GEOMETRY_INSTANCE_TRIANGLE_FACING_CULL_DISABLE_BIT_KHR << 24).putLong(reference);
    }

    private static void barrier(MemoryStack s, VkCommandBuffer cmd, int from, int to, int read, int write) {
        var b = VkMemoryBarrier.calloc(1, s).sType$Default().srcAccessMask(read).dstAccessMask(write);
        vkCmdPipelineBarrier(cmd, from, to, 0, b, null, null);
    }

    private void build(MemoryStack s, VkCommandBuffer cmd, boolean top, int count) {
        var tree = top ? world : cube;
        var info = geometry(s, top).dstAccelerationStructure(tree.handle);
        info.scratchData().deviceAddress(tree.scratch);
        var range = VkAccelerationStructureBuildRangeInfoKHR.calloc(s).primitiveCount(count);
        vkCmdBuildAccelerationStructuresKHR(cmd, info, s.pointers(range.address()));
        barrier(s, cmd, VK_PIPELINE_STAGE_ACCELERATION_STRUCTURE_BUILD_BIT_KHR,
                top ? VK_PIPELINE_STAGE_COMPUTE_SHADER_BIT : VK_PIPELINE_STAGE_ACCELERATION_STRUCTURE_BUILD_BIT_KHR,
                VK_ACCESS_ACCELERATION_STRUCTURE_WRITE_BIT_KHR, VK_ACCESS_ACCELERATION_STRUCTURE_READ_BIT_KHR);
    }

    private void updateScene(MemoryStack s, VkCommandBuffer cmd, BlockScene scene) {
        // vkCmdUpdateBuffer copies data at record time. Each write is limited to 64 KiB.
        var data = MemoryUtil.memAlloc(65536);
        try {
            if (built == null) {
                writeCube(data);
                vkCmdUpdateBuffer(cmd, vertices.handle, 0, data.flip());
            }
            int[] runs = scene.runs();
            boolean rebuild = built == null || !Arrays.equals(runs, built.runs());
            boolean recolor = built == null || !Arrays.equals(scene.materials(), built.materials());
            for (int i = 0; rebuild && i < runs.length; i += 1024) {
                data.clear();
                for (int j = i; j < Math.min(i + 1024, runs.length); j++) writeInstance(data, runs[j], cube.address);
                vkCmdUpdateBuffer(cmd, instances.handle, 64L * i, data.flip());
            }
            int[] cells = scene.materials();
            for (int i = 0; recolor && i < cells.length; i += 16384) {
                int count = Math.min(16384, cells.length - i);
                data.clear().asIntBuffer().put(cells, i, count);
                vkCmdUpdateBuffer(cmd, materials.handle, 4L * i, data.limit(count * 4));
            }
            barrier(s, cmd, VK_PIPELINE_STAGE_TRANSFER_BIT,
                    VK_PIPELINE_STAGE_ACCELERATION_STRUCTURE_BUILD_BIT_KHR | VK_PIPELINE_STAGE_COMPUTE_SHADER_BIT,
                    VK_ACCESS_TRANSFER_WRITE_BIT, VK_ACCESS_SHADER_READ_BIT);
            if (built == null) build(s, cmd, false, 12);
            if (rebuild) build(s, cmd, true, runs.length);
            built = scene;
        } finally { MemoryUtil.memFree(data); }
    }

    private void bind(MemoryStack s, VkCommandBuffer cmd, long color, long depth, long size, int samples) {
        var descriptors = VkWriteDescriptorSet.calloc(BINDINGS.length, s);
        for (int i = 0; i < BINDINGS.length; i++) {
            descriptors.get(i).sType$Default().dstBinding(i).descriptorType(BINDINGS[i]).descriptorCount(1);
        }
        var as = VkWriteDescriptorSetAccelerationStructureKHR.calloc(s).sType$Default()
                .pAccelerationStructures(s.longs(world.handle));
        descriptors.get(0).pNext(as);
        for (int i = 1; i <= 2; i++) {
            descriptors.get(i).pImageInfo(VkDescriptorImageInfo.calloc(1, s).sampler(sampler)
                    .imageView(i == 1 ? color : depth).imageLayout(VK_IMAGE_LAYOUT_GENERAL));
        }
        descriptors.get(3).pBufferInfo(VkDescriptorBufferInfo.calloc(1, s).buffer(pixels.handle).range(size));
        descriptors.get(4).pBufferInfo(VkDescriptorBufferInfo.calloc(1, s).buffer(materials.handle).range(materials.size));
        descriptors.get(5).pBufferInfo(VkDescriptorBufferInfo.calloc(1, s).buffer(radiance.handle).range(radiance.size));
        vkCmdBindPipeline(cmd, VK_PIPELINE_BIND_POINT_COMPUTE, pipelines[Math.max(1, samples) - 1]);
        vkCmdPushDescriptorSetKHR(cmd, VK_PIPELINE_BIND_POINT_COMPUTE, layout, 0, descriptors);
    }

    void record(VkCommandBuffer cmd, BlockScene scene, VulkanGpuTextureView color, VulkanGpuTextureView depth,
                float[] inverse, float x, float y, float z, Sunlight sun, boolean hdr, boolean shadows,
                boolean paths, int samples) {
        int w = color.texture().getWidth(0), h = color.texture().getHeight(0);
        long size = (long)w * h * (hdr ? 8 : 4);
        if (size < 4 || size > 128L << 20) throw new IllegalArgumentException("Unsupported storage size " + size);
        // Geometric growth bounds total memory of old buffers still referenced by submitted frames.
        if (pixels == null || pixels.size < size)
            pixels = buffer(Long.highestOneBit(size - 1) << 1, VK_BUFFER_USAGE_TRANSFER_SRC_BIT | VK_BUFFER_USAGE_STORAGE_BUFFER_BIT);
        long bytes = paths ? (long)w * h * 8 : 8;
        if (bytes > (128L << 20)) throw new IllegalArgumentException("Path buffer too large");
        if (radiance == null || radiance.size < bytes)
            radiance = buffer(Long.highestOneBit(bytes - 1) << 1, VK_BUFFER_USAGE_STORAGE_BUFFER_BIT);
        try (var s = MemoryStack.stackPush()) {
            // Scope the shared scratch space to this dispatch even when the FSR input barrier follows us.
            barrier(s, cmd, VK_PIPELINE_STAGE_ALL_COMMANDS_BIT, VK_PIPELINE_STAGE_ALL_COMMANDS_BIT,
                    VK_ACCESS_MEMORY_WRITE_BIT, VK_ACCESS_MEMORY_READ_BIT | VK_ACCESS_MEMORY_WRITE_BIT);
            if (built != scene) updateScene(s, cmd, scene);
            bind(s, cmd, color.vkImageView(), depth.vkImageView(), size, samples);
            var constants = s.mallocFloat(32).put(inverse).put(x).put(y).put(z).put(hdr ? 1f : 0f)
                    .put(sun.x()).put(sun.y()).put(sun.z()).put(sun.strength())
                    .put(sun.reach()).put(paths ? sun.daylight() : -1f)
                    .put(shadows ? Sunlight.DISC_SLOPE : 0f).put(sequence++ & 255)
                    .put(0).put(BlockScene.R).put(BlockScene.BELOW).put(BlockScene.ABOVE).flip();
            if (paths) {
                vkCmdPushConstants(cmd, layout, VK_SHADER_STAGE_COMPUTE_BIT, 0, constants);
                vkCmdDispatch(cmd, (w + 7) / 8, (h + 7) / 8, 1);
                barrier(s, cmd, VK_PIPELINE_STAGE_COMPUTE_SHADER_BIT, VK_PIPELINE_STAGE_COMPUTE_SHADER_BIT,
                        VK_ACCESS_SHADER_WRITE_BIT, VK_ACCESS_SHADER_READ_BIT);
            }
            constants.put(28, 1f);
            vkCmdPushConstants(cmd, layout, VK_SHADER_STAGE_COMPUTE_BIT, 0, constants);
            vkCmdDispatch(cmd, (w + 7) / 8, (h + 7) / 8, 1);
            barrier(s, cmd, VK_PIPELINE_STAGE_COMPUTE_SHADER_BIT, VK_PIPELINE_STAGE_TRANSFER_BIT,
                    VK_ACCESS_SHADER_WRITE_BIT, VK_ACCESS_TRANSFER_READ_BIT | VK_ACCESS_TRANSFER_WRITE_BIT);
            var copy = VkBufferImageCopy.calloc(1, s);
            copy.imageSubresource().aspectMask(VK_IMAGE_ASPECT_COLOR_BIT).layerCount(1);
            copy.imageExtent().set(w, h, 1);
            vkCmdCopyBufferToImage(cmd, pixels.handle, color.texture().vkImage(), VK_IMAGE_LAYOUT_GENERAL, copy);
            barrier(s, cmd, VK_PIPELINE_STAGE_TRANSFER_BIT, VK_PIPELINE_STAGE_ALL_COMMANDS_BIT,
                    VK_ACCESS_TRANSFER_WRITE_BIT, VK_ACCESS_MEMORY_READ_BIT | VK_ACCESS_MEMORY_WRITE_BIT);
        }
    }

    @Override public void close() { while (!releases.isEmpty()) releases.pop().run(); }
}
