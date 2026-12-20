# Lumen RTX cho Minecraft Java 26.3

Mod phía client cho Fabric, Windows x64 và GPU NVIDIA RTX hỗ trợ Vulkan. Không cần cài trên máy chủ.

[Tải bản mới nhất](https://github.com/NguyenSonhoa/LumenRTX/releases/latest) · [So sánh bóng đổ](#so-sánh-bóng-đổ) · [So sánh DLSS](#so-sánh-dlss) · [Nhật ký thay đổi](CHANGELOG.md)

[![Trailer Lumen RTX trong Minecraft 26.3](docs/trailer.jpg)](https://github.com/NguyenSonhoa/LumenRTX/releases/download/v0.3.1/Lumen-RTX-Minecraft-26.3-Web.mp4)

[Trailer 52 giây · 1080p60](https://github.com/NguyenSonhoa/LumenRTX/releases/download/v0.3.1/Lumen-RTX-Minecraft-26.3-Web.mp4) · [MP4 chất lượng cao](https://github.com/NguyenSonhoa/LumenRTX/releases/download/v0.3.1/Lumen-RTX-Minecraft-26.3-1080p60.mp4) · [Cách bật Nemotron](tools/nemotron/HUONG-DAN.md)

Các cảnh so sánh dùng cùng đường máy quay. Từ giây 10, xem bóng đổ thay đổi khi bật F7. Từ giây 16, xem ánh sáng phản xạ khi bật F10. Giây 34 giới thiệu Nemotron bằng đồ họa. Video quay với DLSS Quality và xuất ở 60 fps. Lượt đo FSR 3 chưa hoàn tất nên video không công bố kết quả FPS.

## Cài đặt

1. Dùng Java 25 và Fabric Loader 0.19.5 hoặc 0.20.1. Cài Fabric API 0.165.2+26.3, [Salt’s AA 1.2 cho 26.3](https://modrinth.com/mod/salts-anti-aliasing/version/1.2) và `LumenRTX-0.3.1+26.3.jar`. Chỉ giữ một bản cho mỗi mod.
2. Để chạy shader pack, thêm [Iris 1.12.3](https://modrinth.com/mod/iris/version/fvZhQOqk) và [Sodium 0.9.3](https://modrinth.com/mod/sodium/version/tFcTKXDx). Đã thử với Complementary Reimagined r5.10.1.
3. Chọn Vulkan rồi khởi động lại game. Để dùng DLSS, giải nén [Streamline SDK 2.14.1 cho Windows x64](https://github.com/NVIDIA-RTX/Streamline/releases/tag/v2.14.1). Mở Video Settings → Anti Aliasing Settings → DLSS Super Resolution → Set up DLSS. Chọn `bin/x64/nvngx_dlss.dll` rồi mở lại game.
4. Vào Overworld và chọn DLSS, DLAA hoặc FSR 3 Frame Generation. Bật ánh sáng gián tiếp bằng F10. Có thể đổi phím trong Điều khiển → Lumen RTX.

| Phím | Tác dụng |
| --- | --- |
| F7 | Bật hoặc tắt bóng mặt trời bằng dò tia |
| F8 | Chuyển DLSS Quality → Balanced → Performance → DLAA → Tắt |
| F9 | Chuyển sang FSR 3 Frame Generation. Nhấn lại để về chế độ trước trong cùng phiên |
| F10 | Bật hoặc tắt Path Tracing hai lần phản xạ khuếch tán, độc lập với F7 |
| U | Chuyển AUTO → FAST → QUALITY → AUTO trong phiên hiện tại |
| J | Gửi một yêu cầu chọn chất lượng Path Tracing đến NVIDIA NIM |
| Y | Bật hoặc tắt hiệu chỉnh chuyển động bằng AI trên GPU |

## AI trên GPU cho DLSS, DLAA và Frame Generation

Lumen 0.3.0 chạy một mạng nơ-ron nhỏ ngay trong shader Vulkan. Mô hình dùng màu khung hiện tại và khung trước, độ sâu và vector chuyển động để đánh giá các hướng chuyển động lân cận ở biên vật thể. Mục tiêu là giảm bóng đôi do vector sai. Khi độ tin cậy thấp, mô hình giữ vector gốc. Mỗi lần hiệu chỉnh tối đa 2 pixel ở độ phân giải đầu vào, trước khi làm tròn FP16.

- **DLSS Super Resolution và DLAA** nhận vector đã chỉnh trước khi [NVIDIA Streamline xử lý khung](https://github.com/NVIDIA-RTX/Streamline/blob/main/docs/ProgrammingGuideDLSS.md). Lumen không sửa mô hình hoặc DLL của NVIDIA.
- **F9** bật FSR 3. Mạng nơ-ron hỗ trợ tính chuyển động cho [bước nội suy](https://gpuopen.com/manuals/fsr_sdk/techniques/frame-interpolation-api/). FSR 3 tiếp tục tạo và trình chiếu khung trung gian. HUD được xử lý riêng.

Chức năng này chạy cục bộ, độc lập với F10 và NIM. AI bật khi mở game trừ khi có đối số `-Dlumen.disableNeural=true`. Nhấn **Y** trong game để so sánh. Nếu thấy bóng đôi khi xoay camera hoặc cần giảm tải GPU, thử tắt Y. Mô hình huấn luyện trên chuyển động mô phỏng. Chất lượng thực tế phụ thuộc vào dữ liệu chuyển động từ game và shader.

## Bóng nắng và ánh sáng từ bản 0.3.0

**F7** dò nhiều tia trên [đĩa Mặt Trời có đường kính góc khoảng 0,53°](https://ntrs.nasa.gov/api/citations/20220013453/downloads/TFAWS-2022-Short%20Course-Environments_Vector_Shading_MERGED.pptx.pdf#page=21). Bóng rõ ở chân khối và mềm hơn khi vật cản cách xa mặt nhận bóng. Khi trời mưa, ánh nắng yếu dần. Lumen bám theo góc xoay quỹ đạo nắng của Iris và chỉ thêm bóng tiếp xúc khi có shader pack.

Để hạn chế vệt đen trên mặt phẳng, tia bắt đầu ngay phía ngoài mặt khối. Bề mặt phát sáng và mặt khuất nắng không nhận thêm bóng trực tiếp. Lumen tính bóng trong không gian màu tuyến tính trước khi cộng ánh sáng phản xạ. Hãy so sánh F7 bật và tắt ở cùng góc máy nếu shader có sẵn bóng đậm. Bóng của tán lá có lỗ, kính và sinh vật vẫn do game hoặc shader pack xử lý.

Chọn **DLSS Quality**, bật **F10** rồi chơi với **AUTO**. Nếu cần giảm tải, nhấn **U** sang **FAST**. Để chụp cảnh tĩnh hoặc ưu tiên ánh sáng, chọn **QUALITY**. Tùy chọn này độc lập với mức DLSS của F8. Mỗi lần mở game, Lumen bắt đầu ở AUTO.

| Mức | Tia bóng F7 | Mẫu phản xạ F10 | Cách điều chỉnh |
| --- | ---: | ---: | --- |
| AUTO | 2 hoặc 4 | 1–2 | Theo dõi thời gian dựng từng nhóm 90 khung. Giảm khi hai nhóm liên tiếp chậm, tăng lại sau ba nhóm còn dư thời gian. |
| FAST | 2 | 1 | Ưu tiên tốc độ. Vùng tối có thể nhiễu hơn. |
| QUALITY | 8 | 3 | Lấy thêm mẫu ở mép bóng và vùng phản xạ. Có thể giảm FPS. |

Mod đọc số nhân, số luồng, giới hạn luồng của JVM và dung lượng L3 lớn nhất. Tốc độ quét khối thay đổi theo cấu hình này, chuyển động camera và thời gian CPU vừa đo. Chỉ quét chunk đã tải. Mục tiêu ban đầu là 60 khung dựng/giây. Có thể dùng đối số JVM `-Dlumen.targetFps=120` (30–240). Giới hạn thấp hơn trong game vẫn được giữ. Khung nội suy của FSR không tính vào phép đo.

### So sánh bóng đổ

Nhìn nền đá sát cột gỗ. Hàng đầu cho thấy bóng do riêng Lumen tạo ra. Ở hai hàng sau, Complementary đã đổ bóng lên mặt đất nên F7 chỉ làm đậm thêm phần sát vật cản. Buổi chiều, bóng chuyển sang phía đối diện.

| Tắt F7 | Bật F7 |
| :---: | :---: |
| **Buổi sáng · tắt shader pack** | **Buổi sáng · tắt shader pack** |
| ![Nền đá buổi sáng khi tắt bóng dò tia](docs/shadows/bare-off.png) | ![Bóng nắng của Lumen trên nền đá buổi sáng](docs/shadows/bare-only.png) |
| **Buổi sáng · Iris + Complementary** | **Buổi sáng · Iris + Complementary** |
| ![Bóng buổi sáng của Complementary](docs/shadows/forest-off.png) | ![Bóng buổi sáng khi thêm bóng tiếp xúc của Lumen](docs/shadows/forest-only.png) |
| **Buổi chiều · Iris + Complementary** | **Buổi chiều · Iris + Complementary** |
| ![Bóng buổi chiều của Complementary](docs/shadows/sun-west-off.png) | ![Bóng buổi chiều khi thêm bóng tiếp xúc của Lumen](docs/shadows/sun-west.png) |

Mỗi cặp lấy cùng vùng 440×260 từ hai ảnh chụp trong game, cố định góc máy và giờ nắng, chỉ thay đổi F7. Dùng Lumen RTX 0.3.0, LumenTerra 1024×, DLSS Quality xuất 1080p, mức AUTO, tắt F10 và tạo khung hình.

[Tải 12 ảnh gốc 1080p và thanh kéo so sánh (ZIP, 52 MiB)](https://github.com/NguyenSonhoa/LumenRTX/releases/download/v0.3.0/LumenRTX-0.3.0-Shadow-1080p.zip). Giải nén rồi mở `index.html` để so bóng đổ, ánh sáng phản xạ và cảnh đêm.

### NVIDIA NIM tùy chọn

**Nemotron 3.5 Super VL** có thể chọn chất lượng dựa trên hiệu năng. Để giữ khóa ngoài Minecraft, tải [cầu nối Nemotron cho Windows](https://github.com/NguyenSonhoa/LumenRTX/releases/download/v0.3.1/LumenRTX-Nemotron-0.3.1.zip), giải nén ngoài thư mục mods rồi chạy **Run.bat** bằng Python 3.10+ có Tkinter. Gõ khóa, nhấn **Ctrl+V** hoặc chọn **Dán** rồi bấm **Bật Nemotron**. Cửa sổ hiện dấu chấm và đếm ký tự. Giữ cấu hình NIM mặc định của game. Đóng cửa sổ để dừng dịch vụ. [Hướng dẫn chi tiết](tools/nemotron/HUONG-DAN.md).

Từ 0.3.1, có thể kết nối trực tiếp bằng `LUMEN_NIM_MODE=nemotron` và `NVIDIA_API_KEY` trong môi trường của launcher nếu tin cậy tất cả các mod đang dùng. Chỉ chọn một cách kết nối. Cả hai cách đều có thể tiêu hao hạn mức NVIDIA khi nhấn J. Các bài thử dùng phản hồi mô phỏng.

AUTO chạy cục bộ kể cả khi không có NIM. Sau khi bật F10 trong Overworld và chờ ít nhất 90 khung dựng ổn định, nhấn **J** để NIM chọn một trong ba mức trên. Phản hồi hợp lệ được áp dụng trong phiên này. Nhấn **U** để tự chọn lại.

| Nơi chạy | Thiết lập trước khi khởi động launcher |
| --- | --- |
| [NIM trên máy](https://docs.nvidia.com/nim/large-language-models/get-started/quickstart) | Mặc định dùng `http://127.0.0.1:8000/v1` và chọn mô hình đầu tiên từ `/models`. Đổi cổng bằng `LUMEN_NIM_PORT`. |
| [API NVIDIA](https://docs.api.nvidia.com/nim/reference/meta-llama-3_3-70b-instruct-infer) | Đặt hai biến môi trường `LUMEN_NIM_MODE=cloud` và `NVIDIA_API_KEY` cho tiến trình launcher. Mô hình mặc định là `meta/llama-3.3-70b-instruct`. Có thể tiêu hao hạn mức của tài khoản. |

Đổi mô hình bằng `LUMEN_NIM_MODEL` nếu cần. Chỉ cấp khóa cho hồ sơ dùng các mod đáng tin cậy vì các mod cùng tiến trình có thể đọc biến môi trường. Không ghi khóa vào file mod, ảnh chụp màn hình hoặc Git. Khóa chỉ được gửi tới `https://integrate.api.nvidia.com/v1/chat/completions`.

Mỗi lần nhấn J gửi thông số CPU dạng số, độ phân giải đầu vào, mục tiêu FPS, thời gian khung trung vị và P90, thời gian quét khối, số mẫu và trạng thái Frame Generation. Tên máy, ảnh, tọa độ, chat và dữ liệu thế giới không nằm trong yêu cầu. Tối đa một lần mỗi 30 giây. Lỗi kết nối, phản hồi sai hoặc đổi chế độ trong lúc chờ đều giữ lựa chọn hiện tại. NIM chỉ hỗ trợ chọn mức. GPU tiếp tục dựng hình trong thời gian chờ.

**Frame Generation dùng AMD FidelityFX FSR 3** và chuyển bộ nâng độ phân giải sang FSR 3. Bản này chưa hỗ trợ NVIDIA DLSS Frame Generation hoặc kết hợp DLSS Super Resolution và nội suy FSR 3 cùng lúc. Lumen chỉ xác nhận có khung hình tạo thêm sau khi kiểm tra số lượt trình chiếu.

## So sánh DLSS

Ở **1080p**, hãy thử **Quality** trước. Nếu GPU chạy gần 100% mà FPS vẫn thấp khi bật shader, thử **Balanced**, rồi **Performance**. Nếu FPS đã ổn và bạn muốn giảm răng cưa ở mép lá, hãy so **DLAA** với chế độ **Tắt**.

**F8** chuyển Quality → Balanced → Performance → DLAA → Tắt. Để chọn **Ultra Performance** hoặc **Auto**, mở Video Settings → Anti Aliasing Settings → DLSS Super Resolution rồi kéo thanh chất lượng. F9 chuyển sang FSR 3 và ngừng dùng DLSS.

| Chế độ | Đầu vào khi xuất 1080p | Số điểm ảnh so với ảnh gốc | Khi nào nên thử |
| --- | ---: | ---: | --- |
| Tắt | 1920×1080 | 100% | Làm mốc so sánh khi tắt khử răng cưa của Salt’s AA |
| DLAA | 1920×1080 | 100% | Khử răng cưa ở độ phân giải gốc |
| Quality | 1280×720 | 44,4% | Bắt đầu ở đây nếu muốn giữ chi tiết tán lá |
| Balanced | 1114×626 | 33,6% | Giảm tải GPU thêm một bước so với Quality |
| Performance | 960×540 | 25% | Thử khi chạy shader nặng ở độ phân giải cao |
| Ultra Performance | 640×360 | 11,1% | Giảm số điểm ảnh nhiều nhất, dễ mất chi tiết nhỏ |
| Auto | 1280×720 | 44,4% | Để Salt’s AA chọn theo độ phân giải đầu ra |

Cả bảy ảnh đều xuất ở **1920×1080**. Tỷ lệ trong bảng tính theo số điểm ảnh game dựng trước khi DLSS xử lý. Không thể suy ra mức tăng FPS từ tỷ lệ này.

### Ảnh chụp cùng góc nhìn

Nhìn các khe sáng ở ngọn cây và dải lá sát mép phải. Trong cảnh này, Quality và Balanced khá giống nhau. Ở Ultra Performance, nhiều lá nhỏ nhập thành mảng lớn.

| Tắt · 1920×1080 | DLAA · 1920×1080 |
| :---: | :---: |
| ![Tán lá khi tắt DLSS](docs/dlss/off.png) | ![Tán lá với DLAA](docs/dlss/dlaa.png) |
| **Quality · 1280×720** | **Balanced · 1114×626** |
| ![DLSS Quality](docs/dlss/quality.png) | ![DLSS Balanced](docs/dlss/balanced.png) |
| **Performance · 960×540** | **Ultra Performance · 640×360** |
| ![DLSS Performance](docs/dlss/performance.png) | ![DLSS Ultra Performance](docs/dlss/ultra-performance.png) |

[Xem ảnh Auto ở 1080p](docs/dlss/auto.png) · [Tải 7 ảnh gốc và trình so sánh có thanh kéo (ZIP, 33 MiB)](https://github.com/NguyenSonhoa/LumenRTX/releases/download/v0.2.0/LumenRTX-0.2.0-DLSS-1080p.zip)

Giải nén rồi mở `index.html`. Chọn hai chế độ bất kỳ, kéo thanh chia hoặc dùng phím mũi tên. Chọn **Xem toàn cảnh** để chuyển từ vùng tán lá sang ảnh đầy đủ.

<details>
<summary>Độ phân giải đầu vào ở 1440p, 4K và cách chụp</summary>

| Chế độ | Xuất 2560×1440 | Xuất 3840×2160 |
| --- | ---: | ---: |
| Tắt / DLAA | 2560×1440 | 3840×2160 |
| Quality | 1707×960 | 2560×1440 |
| Balanced | 1485×835 | 2227×1253 |
| Performance | 1280×720 | 1920×1080 |
| Ultra Performance | 853×480 | 1280×720 |
| Auto | Balanced · 1485×835 | Performance · 1920×1080 |

Trong lần thử này, **Auto** chọn Quality ở 1080p, Balanced ở 1440p và Performance ở 4K. Các kích thước 1440p và 4K do SDK trả về qua Salt’s AA. Chỉ bộ ảnh 1080p được chụp trong game.

Minecraft Java 26.3, Lumen RTX 0.2.0, Vulkan, RTX 4080 SUPER, Salt’s AA 1.2, Iris 1.12.3 và Complementary Reimagined r5.10.1. Giữ nguyên camera và thời gian trong thế giới. Tắt hiệu ứng lá đung đưa, TAA và FXAA của shader, bóng RT, Path Tracing và Frame Generation. Mỗi ảnh chi tiết lấy cùng vùng 440×260 tại (1010, 155) tính từ góc trên trái. Ảnh tĩnh không cho biết độ nhấp nháy khi di chuyển.

Tham khảo [các mức chất lượng trong Salt’s AA](https://github.com/Salt-and-Fries/Salt-s-Anti-Aliasing/blob/fabric-26.3/docs/dlss-setup.md) và [cách NVIDIA tính tỷ lệ độ phân giải](https://www.nvidia.com/en-my/geforce/news/nvidia-app-update-g-assist-new-dlss-override-and-more/).

</details>

## Phạm vi

Lumen dò tia qua các khối đặc đã tải gần camera. Bóng mờ dần khi cách camera 8–14 block. Khi dùng shader pack, tầm dò bóng là 2,4 block để hạn chế bóng chồng. Khi tắt shader pack, tầm tối đa là 10 block.

Path Tracing lai bổ sung ánh sáng gián tiếp lên bề mặt có sẵn. Mỗi mẫu có tối đa hai lần phản xạ khuếch tán. Bộ lọc phân biệt hướng mặt, độ sâu và nhóm màu để giảm lem sáng. Màu lấy gần đúng từ màu bản đồ và độ phát sáng của khối. Có thể thấy nhiễu hoặc lọt sáng ở biên. Chưa dựng sinh vật, vật liệu trong suốt, phản chiếu gương hoặc Path Tracing toàn cảnh.

F7 lưu vào `config/lumenrtx.txt`, F10 lưu vào `config/lumenrtx-path.txt`. Path Tracing mặc định tắt. Dùng đối số JVM `-Dlumen.disableRT=true` để tắt hẳn phần dò tia khi cần chẩn đoán. Khi đổi chế độ, chờ Iris tải lại shader.

## Xử lý lỗi

- Nếu bị `VerifyError` ở `DefaultFluidRenderer` với Meteor Client 26.3-13 và Sodium 0.9.3, cập nhật Meteor lên 26.3-56 hoặc bỏ mod xung đột. Đã thử cùng Distant Horizons 3.4.1. Lumen không cần Meteor.
- Chỉ dùng **CacheExit-1.0.0+26.3.jar** nếu có đúng Baritone Meteor 26.3-SNAPSHOT và gặp lỗi watchdog khi thoát do các luồng lưu cache. JAR phụ tách hai tác vụ nền, lưu cache khi đóng client và cho phép các luồng nhàn rỗi kết thúc. Không cần Cache Exit nếu chỉ dùng Lumen, Iris và Sodium.

## Build

Chạy `.\gradlew.bat clean build` bằng JDK 25. Kết quả ở `build/libs`. Phải kiểm tra lại mixin khi nâng Salt’s AA hoặc Iris. Xem [kết quả kiểm thử](QA.vi.md).
