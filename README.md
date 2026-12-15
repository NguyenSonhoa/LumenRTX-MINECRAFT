# Lumen RTX

Client-side Fabric mod for **Minecraft Java 26.3**. Lumen uses Vulkan ray queries for block shadows and two-bounce diffuse indirect lighting. It integrates with [Salt’s Anti-Aliasing 1.2](https://modrinth.com/mod/salts-anti-aliasing/version/1.2) for upscaling and frame generation. Tested on Windows x64 with a GeForce RTX 4080 SUPER.

[Download the release](https://github.com/NguyenSonhoa/LumenRTX/releases/latest) · [Hướng dẫn tiếng Việt](README.vi.md) · [Changelog](CHANGELOG.md)

## Install

1. Use Java 25 and Fabric Loader 0.19.5 or 0.20.1 with Fabric API 0.165.2+26.3. Add **LumenRTX-0.2.0+26.3.jar** and **Salt’s AA 1.2 for 26.3** to the client mods folder. Remove older duplicates.
2. For shader packs, use [Iris 1.12.3](https://modrinth.com/mod/iris/version/fvZhQOqk) with [Sodium 0.9.3](https://modrinth.com/mod/sodium/version/tFcTKXDx). The tested shader pack was Complementary Reimagined r5.10.1.
3. Select Vulkan in Video Settings and restart. For DLSS, download [NVIDIA Streamline 2.14.1](https://github.com/NVIDIA-RTX/Streamline/releases/tag/v2.14.1) for Windows x64. Extract the SDK. Open Video Settings → Anti Aliasing Settings → DLSS Super Resolution → Set up DLSS. Select `bin/x64/nvngx_dlss.dll` and restart.
4. Enter the Overworld. Select DLSS, DLAA or FSR 3 with Frame Generation, then enable indirect lighting with F10. Rebind controls in Options → Controls → Lumen RTX.

| Key | Action |
| --- | --- |
| F7 | Toggle ray-traced sun shadows |
| F8 | Cycle DLSS Quality, Balanced, Performance, DLAA and Off |
| F9 | Switch to FSR 3 with Frame Generation or restore the previous method in the same session |
| F10 | Toggle diffuse path tracing independently of F7 |

**Frame Generation uses AMD FidelityFX FSR 3.** It switches the upscaler to FSR 3. NVIDIA DLSS Frame Generation and simultaneous DLSS SR with FSR interpolation are unsupported. The on-screen status waits for extra swapchain presents. Presentation counts do not measure display refresh, input latency or FPS gains across different scenes.

## Rendering limits

The game rasterizes the primary image. Lumen traces local diffuse paths through opaque full blocks, using map colors, emitted light and sunlight. Two samples per pixel, up to two diffuse bounces, a depth-aware spatial filter and the selected temporal upscaler reduce noise. Results fade between 8 and 14 blocks. Shader packs keep their own lighting and receive short contact shadows. Some noise, light leaks and changes near the range boundary are possible. This version does not trace entities, transparent materials, reflections or the entire world. Path tracing is off by default. Use `-Dlumen.disableRT=true` to disable the ray pass.

## Compatibility

- A world-load `VerifyError` in `DefaultFluidRenderer` with Meteor Client 26.3-13 and Sodium 0.9.3 is a [known compatibility issue](https://github.com/MeteorDevelopment/meteor-client/issues/6789). The tested fix was updating Meteor Client to build 26.3-56 for the same game version. Meteor Client is optional.
- **CacheExit-1.0.0+26.3.jar** is a separate optional fix for a post-main shutdown watchdog involving the two persistent workers in Baritone Meteor 26.3-SNAPSHOT. Install only with that exact dependency and symptom. It saves the world cache on client shutdown and lets idle workers retire. It does not disable the watchdog. Cache Exit does not fix the fluid renderer crash.
- Client-only installation. Minecraft, shader packs, vendor DLLs and other mods are not included. Respect the respective distribution terms.

## Build and verify

Use JDK 25 and run `./gradlew clean build` or `.\gradlew.bat clean build` on Windows. Outputs are in `build/libs`. The two JARs are separate. Salt’s AA and Iris compile dependencies are pinned to Modrinth version IDs. Updating either requires rechecking the mixins and in-game results.

The 20 automated tests cover block geometry, native data layout, materials, shader compilation, sunlight and frame counters. The optional cache fix was tested in a separate client session with a real world load, cache flush and normal JVM exit. See [test notes](QA.vi.md).
