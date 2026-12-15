# Lumen RTX cho Minecraft Java 26.3

Mod phía client cho Fabric, Windows x64 và GPU NVIDIA RTX hỗ trợ Vulkan. Không cần cài trên máy chủ.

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

## Phạm vi

Lumen dò tia qua các khối đặc đã tải gần camera. Bóng mờ dần khi cách camera 8–14 block. Khi dùng shader pack, tầm dò bóng là 2,4 block để hạn chế bóng chồng. Khi tắt shader pack, tầm tối đa là 10 block.

Path Tracing lai bổ sung ánh sáng gián tiếp lên bề mặt có sẵn. Mỗi pixel lấy hai mẫu, mỗi mẫu tối đa hai lần phản xạ khuếch tán. Màu lấy gần đúng từ màu bản đồ và độ phát sáng của khối. Có thể thấy nhiễu hoặc lọt sáng ở biên. Chưa dựng sinh vật, vật liệu trong suốt, phản chiếu gương hoặc Path Tracing toàn cảnh.

F7 lưu vào `config/lumenrtx.txt`, F10 lưu vào `config/lumenrtx-path.txt`. Path Tracing mặc định tắt. Dùng đối số JVM `-Dlumen.disableRT=true` để tắt hẳn phần dò tia khi cần chẩn đoán. Khi đổi chế độ, chờ Iris tải lại shader.

## Xử lý lỗi

- Nếu bị `VerifyError` ở `DefaultFluidRenderer` với Meteor Client 26.3-13 và Sodium 0.9.3, cập nhật Meteor lên 26.3-56 hoặc bỏ mod xung đột. Đã thử cùng Distant Horizons 3.4.1. Lumen không cần Meteor.
- Chỉ dùng **CacheExit-1.0.0+26.3.jar** nếu có đúng Baritone Meteor 26.3-SNAPSHOT và gặp lỗi watchdog khi thoát do các luồng lưu cache. JAR phụ tách hai tác vụ nền, lưu cache khi đóng client và cho phép các luồng nhàn rỗi kết thúc. Không cần Cache Exit nếu chỉ dùng Lumen, Iris và Sodium.

## Build

Chạy `.\gradlew.bat clean build` bằng JDK 25. Kết quả ở `build/libs`. Phải kiểm tra lại mixin khi nâng Salt’s AA hoặc Iris. Xem [kết quả kiểm thử](QA.vi.md).
