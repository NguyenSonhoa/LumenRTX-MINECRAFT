package vn.minerua.lumen;

import org.junit.jupiter.api.Test;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.ByteOrder;
import static org.lwjgl.util.shaderc.Shaderc.*;
import static org.junit.jupiter.api.Assertions.*;

class NeuralMotionTest {
    private static String read(String name) throws IOException {
        try (var in = NeuralMotionTest.class.getResourceAsStream("/assets/lumenrtx/shaders/" + name)) {
            assertNotNull(in);
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    @Test void trainedMotionPassCompilesAsVulkanFragmentShader() throws IOException {
        String model = read("include/motion_model.glsl");
        String source = read("post/neural_motion.fsh").replace("#include <lumenrtx:motion_model.glsl>", model);
        assertTrue(source.contains("float motionConfidence("));
        long compiler = shaderc_compiler_initialize();
        long options = shaderc_compile_options_initialize();
        long result = 0;
        try {
            assertNotEquals(0,compiler);
            assertNotEquals(0,options);
            shaderc_compile_options_set_auto_bind_uniforms(options,true);
            result = shaderc_compile_into_spv(compiler,source,shaderc_fragment_shader,"neural_motion.fsh","main",options);
            assertNotEquals(0,result);
            assertEquals(shaderc_compilation_status_success,shaderc_result_get_compilation_status(result),
                    shaderc_result_get_error_message(result));
            assertEquals(0x07230203,shaderc_result_get_bytes(result).order(ByteOrder.LITTLE_ENDIAN).getInt(0));
        } finally {
            if (result != 0) shaderc_result_release(result);
            if (options != 0) shaderc_compile_options_release(options);
            if (compiler != 0) shaderc_compiler_release(compiler);
        }
    }
}
