# Lumen RTX cho Minecraft Java 26.3

Mod phía client cho Fabric, Windows x64 và GPU NVIDIA RTX hỗ trợ Vulkan. Không cần cài trên máy chủ.

[So sánh DLSS bằng ảnh trong game](#so-sánh-dlss) · [Tải bộ ảnh 1080p có thanh kéo](https://github.com/NguyenSonhoa/LumenRTX/releases/download/v0.2.0/LumenRTX-0.2.0-DLSS-1080p.zip)

## Cài đặt

1. Dùng Java 25 và Fabric Loader 0.19.5 hoặc 0.20.1. Cài Fabric API 0.165.2+26.3, [Salt’s AA 1.2 cho 26.3](https://modrinth.com/mod/salts-anti-aliasing/version/1.2) và [Lumen RTX](https://github.com/NguyenSonhoa/LumenRTX/releases/latest). Chỉ giữ một bản cho mỗi mod.
2. Để chạy shader pack, thêm [Iris 1.12.3](https://modrinth.com/mod/iris/version/fvZhQOqk) và [Sodium 0.9.3](https://modrinth.com/mod/sodium/version/tFcTKXDx). Đã thử với Complementary Reimagined r5.10.1.
3. Chọn Vulkan rồi khởi động lại game. Để dùng DLSS, giải nén [Streamline SDK 2.14.1 cho Windows x64](https://github.com/NVIDIA-RTX/Streamline/releases/tag/v2.14.1). Mở Video Settings → Anti Aliasing Settings → DLSS Super Resolution → Set up DLSS. Chọn `bin/x64/nvngx_dlss.dll` rồi mở lại game.
4. Vào Overworld và chọn DLSS, DLAA hoặc FSR 3 Frame Generation. Bật ánh sáng gián tiếp bằng F10. Có thể đổi phím trong Điều khiển → Lumen RTX.

| Phím | Tác dụng |
| --- | --- |
| F7 | Bật hoặc tắt bóng mặt trời bằng dò tia |
| F8 | Chuyển DLSS Quality → Balanced → Performance → DLAA → Tắt |
| F9 | Chuyển sang FSR 3 Frame Generation. Nhấn lại để về chế độ trước trong cùng phiên |
| F10 | Bật hoặc tắt Path Tracing hai lần phản xạ khuếch tán, độc lập với F7 |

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

Path Tracing lai bổ sung ánh sáng gián tiếp lên bề mặt có sẵn. Mỗi pixel lấy hai mẫu, mỗi mẫu tối đa hai lần phản xạ khuếch tán. Màu lấy gần đúng từ màu bản đồ và độ phát sáng của khối. Có thể thấy nhiễu hoặc lọt sáng ở biên. Chưa dựng sinh vật, vật liệu trong suốt, phản chiếu gương hoặc Path Tracing toàn cảnh.

F7 lưu vào `config/lumenrtx.txt`, F10 lưu vào `config/lumenrtx-path.txt`. Path Tracing mặc định tắt. Dùng đối số JVM `-Dlumen.disableRT=true` để tắt hẳn phần dò tia khi cần chẩn đoán. Khi đổi chế độ, chờ Iris tải lại shader.

## Xử lý lỗi

- Nếu bị `VerifyError` ở `DefaultFluidRenderer` với Meteor Client 26.3-13 và Sodium 0.9.3, cập nhật Meteor lên 26.3-56 hoặc bỏ mod xung đột. Đã thử cùng Distant Horizons 3.4.1. Lumen không cần Meteor.
- Chỉ dùng **CacheExit-1.0.0+26.3.jar** nếu có đúng Baritone Meteor 26.3-SNAPSHOT và gặp lỗi watchdog khi thoát do các luồng lưu cache. JAR phụ tách hai tác vụ nền, lưu cache khi đóng client và cho phép các luồng nhàn rỗi kết thúc. Không cần Cache Exit nếu chỉ dùng Lumen, Iris và Sodium.

## Build

Chạy `.\gradlew.bat clean build` bằng JDK 25. Kết quả ở `build/libs`. Phải kiểm tra lại mixin khi nâng Salt’s AA hoặc Iris. Xem [kết quả kiểm thử](QA.vi.md).
