package vn.minerua.lumen;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import static org.lwjgl.util.shaderc.Shaderc.*;

final class RayShader {
    // The caller consumes the SPIR-V while shaderc still owns its memory.
    static void compile(java.util.function.Consumer<ByteBuffer> upload) {
        String source;
        try (var in = RayShader.class.getResourceAsStream("/assets/lumenrtx/shadows.comp")) {
            if (in == null) throw new IllegalStateException("Missing shadows.comp");
            source = new String(in.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException e) { throw new IllegalStateException(e); }
        long compiler = shaderc_compiler_initialize();
        long options = shaderc_compile_options_initialize();
        long result = 0;
        try {
            if (compiler == 0 || options == 0) throw new IllegalStateException("shaderc unavailable");
            shaderc_compile_options_set_target_env(options, shaderc_target_env_vulkan, shaderc_env_version_vulkan_1_2);
            result = shaderc_compile_into_spv(compiler, source, shaderc_compute_shader, "shadows.comp", "main", options);
            if (result == 0 || shaderc_result_get_compilation_status(result) != shaderc_compilation_status_success)
                throw new IllegalStateException(result == 0 ? "shaderc failed" : shaderc_result_get_error_message(result));
            upload.accept(shaderc_result_get_bytes(result));
        } finally {
            if (result != 0) shaderc_result_release(result);
            if (options != 0) shaderc_compile_options_release(options);
            if (compiler != 0) shaderc_compiler_release(compiler);
        }
    }
}
