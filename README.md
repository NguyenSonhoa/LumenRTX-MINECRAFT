# Lumen RTX

Client-side Fabric mod for **Minecraft Java 26.3**. Lumen uses Vulkan ray queries for block shadows and two-bounce diffuse indirect lighting. It integrates with [Salt’s Anti-Aliasing 1.2](https://modrinth.com/mod/salts-anti-aliasing/version/1.2) for upscaling and frame generation. Tested on Windows x64 with a GeForce RTX 4080 SUPER.

[Download the release](https://github.com/NguyenSonhoa/LumenRTX/releases/latest) · [DLSS comparison](#dlss-comparison) · [Hướng dẫn tiếng Việt](README.vi.md) · [Changelog](CHANGELOG.md)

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

## DLSS comparison

Start with **Quality** at 1080p. If a demanding shader pack makes the game GPU-bound, try **Balanced**, then **Performance**. If the frame rate is already comfortable, compare **DLAA** with Off to see native-resolution anti-aliasing.

**F8** cycles Quality → Balanced → Performance → DLAA → Off. For **Ultra Performance** or **Auto**, open Video Settings → Anti Aliasing Settings → DLSS Super Resolution and use the quality slider. F9 switches to FSR 3 and exits DLSS.

| Mode | 1080p input | Pixels vs. native | When to try it |
| --- | ---: | ---: | --- |
| Off | 1920×1080 | 100% | Reference with Salt’s AA off |
| DLAA | 1920×1080 | 100% | Smooth leaf edges at native resolution |
| Quality | 1280×720 | 44.4% | First choice for a detailed forest at 1080p |
| Balanced | 1114×626 | 33.6% | Reduce GPU work while keeping distant detail |
| Performance | 960×540 | 25% | Try a heavy shader pack at higher output resolutions |
| Ultra Performance | 640×360 | 11.1% | Lowest input resolution, with the greatest risk of losing fine detail |
| Auto | 1280×720 | 44.4% | Let Salt’s AA choose by output height |

All images below are **1920×1080**. Pixel percentages count the rendered scene before reconstruction. They do not predict FPS gains.

### Same camera, seven modes

Look at the gaps along the treetop and the thin leaves on the right edge. Quality and Balanced look close in this scene. Ultra Performance merges many of the smaller leaves into larger patches.

| Off · 1920×1080 | DLAA · 1920×1080 |
| :---: | :---: |
| ![Leaves with DLSS off](docs/dlss/off.png) | ![Leaves with DLAA](docs/dlss/dlaa.png) |
| **Quality · 1280×720** | **Balanced · 1114×626** |
| ![DLSS Quality](docs/dlss/quality.png) | ![DLSS Balanced](docs/dlss/balanced.png) |
| **Performance · 960×540** | **Ultra Performance · 640×360** |
| ![DLSS Performance](docs/dlss/performance.png) | ![DLSS Ultra Performance](docs/dlss/ultra-performance.png) |

[View Auto at 1080p](docs/dlss/auto.png) · [Download all 7 originals and the comparison slider (ZIP, 33 MiB)](https://github.com/NguyenSonhoa/LumenRTX/releases/download/v0.2.0/LumenRTX-0.2.0-DLSS-1080p.zip)

Extract the ZIP and open `index.html`. Choose any two modes, then drag the divider or use the arrow keys. Select **Full frame** to switch from the canopy detail to the entire scene.

<details>
<summary>1440p and 4K input resolutions and capture method</summary>

| Mode | Output 2560×1440 | Output 3840×2160 |
| --- | ---: | ---: |
| Off / DLAA | 2560×1440 | 3840×2160 |
| Quality | 1707×960 | 2560×1440 |
| Balanced | 1485×835 | 2227×1253 |
| Performance | 1280×720 | 1920×1080 |
| Ultra Performance | 853×480 | 1280×720 |
| Auto | Balanced · 1485×835 | Performance · 1920×1080 |

In this test, **Auto** selected Quality at 1080p, Balanced at 1440p and Performance at 4K. The 1440p and 4K values come from SDK queries through Salt’s AA. Only the 1080p images were captured in-game.

Minecraft Java 26.3, Lumen RTX 0.2.0, Vulkan, RTX 4080 SUPER, Salt’s AA 1.2, Iris 1.12.3 and Complementary Reimagined r5.10.1. Fixed camera and world time. Leaf motion, shader TAA and FXAA, RT shadows, path tracing and frame generation were off. Each detail shows the same 440×260 region starting at (1010, 155) from the top left. Still frames cannot show shimmer in motion.

See [Salt’s AA quality controls](https://github.com/Salt-and-Fries/Salt-s-Anti-Aliasing/blob/fabric-26.3/docs/dlss-setup.md) and [NVIDIA’s resolution scaling guide](https://www.nvidia.com/en-my/geforce/news/nvidia-app-update-g-assist-new-dlss-override-and-more/).

</details>

## Rendering limits

The game rasterizes the primary image. Lumen traces local diffuse paths through opaque full blocks, using map colors, emitted light and sunlight. Two samples per pixel, up to two diffuse bounces, a depth-aware spatial filter and the selected temporal upscaler reduce noise. Results fade between 8 and 14 blocks. Shader packs keep their own lighting and receive short contact shadows. Some noise, light leaks and changes near the range boundary are possible. This version does not trace entities, transparent materials, reflections or the entire world. Path tracing is off by default. Use `-Dlumen.disableRT=true` to disable the ray pass.

## Compatibility

- A world-load `VerifyError` in `DefaultFluidRenderer` with Meteor Client 26.3-13 and Sodium 0.9.3 is a [known compatibility issue](https://github.com/MeteorDevelopment/meteor-client/issues/6789). The tested fix was updating Meteor Client to build 26.3-56 for the same game version. Meteor Client is optional.
- **CacheExit-1.0.0+26.3.jar** is a separate optional fix for a post-main shutdown watchdog involving the two persistent workers in Baritone Meteor 26.3-SNAPSHOT. Install only with that exact dependency and symptom. It saves the world cache on client shutdown and lets idle workers retire. It does not disable the watchdog. Cache Exit does not fix the fluid renderer crash.
- Client-only installation. Minecraft, shader packs, vendor DLLs and other mods are not included. Respect the respective distribution terms.

## Build and verify

Use JDK 25 and run `./gradlew clean build` or `.\gradlew.bat clean build` on Windows. Outputs are in `build/libs`. The two JARs are separate. Salt’s AA and Iris compile dependencies are pinned to Modrinth version IDs. Updating either requires rechecking the mixins and in-game results.

The 20 automated tests cover block geometry, native data layout, materials, shader compilation, sunlight and frame counters. The optional cache fix was tested in a separate client session with a real world load, cache flush and normal JVM exit. See [test notes](QA.vi.md).
