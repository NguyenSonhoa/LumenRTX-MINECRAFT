# Lumen RTX - Remix Minecraft

Client-side Fabric mod for **Minecraft Java 26.3**. Lumen uses Vulkan ray queries for block shadows and two-bounce diffuse indirect lighting. It integrates with [Salt’s Anti-Aliasing 1.2](https://modrinth.com/mod/salts-anti-aliasing/version/1.2) for upscaling and frame generation. Tested on Windows x64 with a GeForce RTX 4080 SUPER.

[Download the release](https://github.com/NguyenSonhoa/LumenRTX/releases/latest) · [Shadow comparison](#shadow-comparison) · [DLSS comparison](#dlss-comparison) · [Hướng dẫn tiếng Việt](README.vi.md) · [Changelog](CHANGELOG.md)

[![Watch Lumen RTX in Minecraft 26.3, including before and after comparisons](docs/trailer.jpg)](https://github.com/NguyenSonhoa/LumenRTX/releases/download/v0.3.1/Lumen-RTX-Minecraft-26.3-Web.mp4)

[Trailer · 52 seconds · 1080p60](https://github.com/NguyenSonhoa/LumenRTX/releases/download/v0.3.1/Lumen-RTX-Minecraft-26.3-Web.mp4) · [High bitrate MP4](https://github.com/NguyenSonhoa/LumenRTX/releases/download/v0.3.1/Lumen-RTX-Minecraft-26.3-1080p60.mp4) · [Nemotron setup](#nemotron-35-super-vl)

The trailer compares the same camera paths in Minecraft 26.3 with and without a shader pack, sun shadows (F7) and indirect lighting (F10). At 00:34, a graphic illustrates the optional Nemotron preset selector. The game footage uses DLSS Quality. The 60 fps export is independent of game performance. The FSR 3 benchmark did not finish, so the video reports no FPS results.

## Install

1. Use Java 25 and Fabric Loader 0.19.5 or 0.20.1 with Fabric API 0.165.2+26.3. Add **LumenRTX-0.3.1+26.3.jar** and **Salt’s AA 1.2 for 26.3** to the client mods folder. Remove older duplicates.
2. For shader packs, use [Iris 1.12.3](https://modrinth.com/mod/iris/version/fvZhQOqk) with [Sodium 0.9.3](https://modrinth.com/mod/sodium/version/tFcTKXDx). The tested shader pack was Complementary Reimagined r5.10.1.
3. Select Vulkan in Video Settings and restart. For DLSS, download [NVIDIA Streamline 2.14.1](https://github.com/NVIDIA-RTX/Streamline/releases/tag/v2.14.1) for Windows x64. Extract the SDK. Open Video Settings → Anti Aliasing Settings → DLSS Super Resolution → Set up DLSS. Select `bin/x64/nvngx_dlss.dll` and restart.
4. Enter the Overworld. Select DLSS, DLAA or FSR 3 with Frame Generation, then enable indirect lighting with F10. Rebind controls in Options → Controls → Lumen RTX.

| Key | Action |
| --- | --- |
| F7 | Toggle ray-traced sun shadows |
| F8 | Cycle DLSS Quality, Balanced, Performance, DLAA and Off |
| F9 | Switch to FSR 3 with Frame Generation or restore the previous method in the same session |
| F10 | Toggle diffuse path tracing independently of F7 |
| U | Cycle AUTO → FAST → QUALITY for shadows and path tracing in this session |
| J | Send performance metrics to NVIDIA NIM for a one-time preset selection |
| Y | Toggle GPU neural motion refinement for DLSS, DLAA and FSR 3 FG |

## Local neural motion

A small trained network in a Vulkan fragment shader compares current and previous color, depth and neighboring motion vectors. It scores alternative motion at edges, retaining the original on low confidence and limiting corrections to two input pixels before FP16 rounding. It runs before [Streamline DLSS evaluation](https://github.com/NVIDIA-RTX/Streamline/blob/main/docs/ProgrammingGuideDLSS.md) for DLSS Super Resolution and DLAA. In FSR 3 FG mode it refines the presentation motion supplied to [FidelityFX interpolation](https://gpuopen.com/manuals/fsr_sdk/techniques/frame-interpolation-api/). FSR handles intermediate frame synthesis and presentation. NVIDIA weights and libraries remain untouched.

Enabled by default, independent of path tracing and NIM. Toggle Y to compare while moving. Disable at startup with `-Dlumen.disableNeural=true`. This pass costs GPU time and may misclassify motion. The model uses synthetic two-layer motion fields. Reproduce its weights with Python and CPU PyTorch 2.12.1 using `python tools/train_motion.py`. Building the mod uses the checked-in shader weights and requires no Python.

**Frame Generation uses AMD FidelityFX FSR 3.** It switches the upscaler to FSR 3. NVIDIA DLSS Frame Generation and simultaneous DLSS SR with FSR interpolation are unsupported. The on-screen status waits for extra swapchain presents. Presentation counts do not measure display refresh, input latency or FPS gains across different scenes.

## Soft sun shadows

F7 samples a [0.53° solar disc](https://ntrs.nasa.gov/api/citations/20220013453/downloads/TFAWS-2022-Short%20Course-Environments_Vector_Shading_MERGED.pptx.pdf#page=21). A block resting on the ground casts a sharp contact edge. Increasing the gap between the block and the ground widens the penumbra. Lumen uses the surface normal to offset rays, skips emissive receivers and unlit faces, and reduces sunlight as rain increases. The direct shadow is applied in linear light before adding diffuse bounces.

FAST traces 2 shadow rays per eligible pixel, AUTO uses 2 or 4, and QUALITY uses 8. With an Iris pack active, Lumen follows the pack's sun path rotation and limits contact rays to 2.4 blocks. Without a pack, they can reach 10 blocks. The local scene contains solid full cubes. Foliage cutouts, mobs and glass still depend on the game's shader. Try F7 on and off with the camera fixed if your pack already produces deep shadows.

### Shadow comparison

Look at the paving beside the log. The first row shows Lumen's shadow on its own. Complementary already shades the ground in the next two rows, so the additional contact shadow is subtler. In the afternoon the shadow moves to the opposite side.

| F7 off | F7 on |
| :---: | :---: |
| **Morning · no shader pack** | **Morning · no shader pack** |
| ![Morning paving with ray-traced shadows off](docs/shadows/bare-off.png) | ![Morning paving with Lumen sun shadows](docs/shadows/bare-only.png) |
| **Morning · Iris + Complementary** | **Morning · Iris + Complementary** |
| ![Morning shadow from Complementary alone](docs/shadows/forest-off.png) | ![Morning shadow with Lumen contact shading](docs/shadows/forest-only.png) |
| **Afternoon · Iris + Complementary** | **Afternoon · Iris + Complementary** |
| ![Afternoon shadow from Complementary alone](docs/shadows/sun-west-off.png) | ![Afternoon shadow with Lumen contact shading](docs/shadows/sun-west.png) |

Each pair shows the same 440×260 crop of two in-game captures with the camera and time fixed. Only F7 changes. Lumen RTX 0.3.0, LumenTerra 1024×, DLSS Quality at 1080p, AUTO, F10 and frame generation off.

[Download 12 original 1080p captures and the comparison slider (ZIP, 52 MiB)](https://github.com/NguyenSonhoa/LumenRTX/releases/download/v0.3.0/LumenRTX-0.3.0-Shadow-1080p.zip). Extract the ZIP and open `index.html` to compare shadows, diffuse lighting and night scenes offline.

## Adaptive lighting and optional NVIDIA NIM

Start with F10 enabled and DLSS Quality. AUTO adjusts between one and two diffuse paths per pixel using the 90th percentile of intervals between rendered frames. Two slow windows of 90 frames lower the count. Three windows with headroom raise it. FAST fixes the count at one. QUALITY uses three. The default target is 60 rendered FPS, adjustable with `-Dlumen.targetFps=120` (30–240), subject to the game limit. Lumen uses CPU core count, JVM thread availability, the largest L3 cache, camera movement and measured capture cost to schedule scans of loaded blocks.

AUTO works offline. Press **J** in the Overworld after at least 90 steady path-traced frames to request a preset. The client applies only FAST, AUTO or QUALITY. U overrides the suggestion. Errors leave the current preset intact.

- [Local NIM](https://docs.nvidia.com/nim/large-language-models/get-started/quickstart) defaults to `127.0.0.1:8000` and the first model from `/v1/models`. Set `LUMEN_NIM_PORT` to override the port.
- [NVIDIA hosted inference](https://docs.api.nvidia.com/nim/reference/meta-llama-3_3-70b-instruct-infer) requires `LUMEN_NIM_MODE=cloud` and `NVIDIA_API_KEY` in the launcher environment. It uses `meta/llama-3.3-70b-instruct` by default. Requests may consume account quota. Use a trusted mod profile because other code in that JVM can read environment variables. Keep keys out of files and source control.

Set `LUMEN_NIM_MODEL` to select a model for either service. Each request includes numeric CPU counts and cache size, input resolution, target FPS, median and P90 frame intervals, capture cost, sample count and frame generation state. Images, coordinates, chat and world contents stay local. Requests run in the background with a 30-second cooldown. Only the fixed NVIDIA HTTPS endpoint receives a bearer token.

### Nemotron 3.5 Super VL

The optional [NVIDIA Nemotron model](https://build.nvidia.com/nvidia/nemotron-3.5-super-vl-120b-a12b/apireference) chooses a lighting preset from numeric performance metrics. **J** makes one request. The GPU handles motion refinement and rendering independently. Hosted requests may use account quota.

1. On Windows, extract the [Nemotron helper ZIP](https://github.com/NguyenSonhoa/LumenRTX/releases/download/v0.3.1/LumenRTX-Nemotron-0.3.1.zip) outside the mods folder. Use Python 3.10+ with Tkinter and keep the launcher's default local NIM settings.
2. Open **Run.bat**, type your NVIDIA key or press **Ctrl+V** and select **Bật Nemotron**. The entry masks the key and shows its length. Leave the window open. The key stays in the helper process. Clear your clipboard after pasting.
3. Enable F10 in the Overworld, wait for 90 stable rendered frames and press J. Check the response in the game and the helper window. Use U to override it. Close the helper to stop the loopback service on port 8000. Other local programs that know the protocol could also consume quota while the service is open.

Alternatively, 0.3.1 can call this model directly using `LUMEN_NIM_MODE=nemotron` and `NVIDIA_API_KEY` in the launcher's environment. Use a trusted mod profile. Choose just one connection method. The HTTP and UI checks used simulated responses and no live NVIDIA key. [Helper source and instructions](tools/nemotron/HUONG-DAN.md).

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

The game rasterizes the primary image. Lumen traces local diffuse paths through opaque full blocks, using map colors, emitted light and sunlight. Each path has up to two diffuse bounces. A spatial filter checks depth, face orientation and approximate color to reduce bleeding between materials. Results fade between 8 and 14 blocks. Shader packs keep their own lighting and receive short contact shadows. Some noise, light leaks and changes near the range boundary are possible. This version does not trace entities, transparent materials, reflections or the entire world. Path tracing is off by default. Use `-Dlumen.disableRT=true` to disable the ray pass.

## Compatibility

- A world-load `VerifyError` in `DefaultFluidRenderer` with Meteor Client 26.3-13 and Sodium 0.9.3 is a [known compatibility issue](https://github.com/MeteorDevelopment/meteor-client/issues/6789). The tested fix was updating Meteor Client to build 26.3-56 for the same game version. Meteor Client is optional.
- **CacheExit-1.0.0+26.3.jar** is a separate optional fix for a post-main shutdown watchdog involving the two persistent workers in Baritone Meteor 26.3-SNAPSHOT. Install only with that exact dependency and symptom. It saves the world cache on client shutdown and lets idle workers retire. It does not disable the watchdog. Cache Exit does not fix the fluid renderer crash.
- Client-only installation. Minecraft, shader packs, vendor DLLs and other mods are not included. Respect the respective distribution terms.

## Build and verify

Use JDK 25 and run `./gradlew clean build` or `.\gradlew.bat clean build` on Windows. Outputs are in `build/libs`. The two JARs are separate. Salt’s AA and Iris compile dependencies are pinned to Modrinth version IDs. Updating either requires rechecking the mixins and in-game results.

Automated tests cover block geometry, native data layout, materials, Vulkan shaders, sunlight, frame counters, adaptive quality and NIM HTTP handling. The optional cache fix was tested in a separate client session with a real world load, cache flush and normal JVM exit. See [test notes](QA.vi.md).
