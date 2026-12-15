# Kiểm thử Lumen RTX 0.2.0 và Cache Exit 1.0.0

Ngày 16/12/2026 • Windows x64 • Java 25 • RTX 4080 SUPER • NVIDIA 621.47 • Minecraft Java 26.3

Gradle clean build chạy 20 kiểm thử, đạt 20, bỏ qua 0. Kiểm tra cấu trúc Vulkan, biên dịch GLSL thành SPIR-V, dữ liệu khối đặc và phát sáng, ánh nắng và bộ đếm khung hình. Bản dựng thứ hai dùng thư mục sạch, tải các phụ thuộc Modrinth theo phiên bản đã ghim. Cả hai JAR trùng mã băm với lần thử trong game.

| JAR | SHA-256 |
| --- | --- |
| LumenRTX-0.2.0+26.3.jar | `e3c27498d3c0a872db95d4a1b596c5ebc47b863e1e8418128ffd0422d06ddf39` |
| CacheExit-1.0.0+26.3.jar | `4056c8d448eaadb45b9d98f32abc5830d6efe8024df2f985e2e19e67854ac3ff` |

## Thử trong game

Dùng hồ sơ thử riêng với Fabric API 0.165.2+26.3, Salt’s AA 1.2, Iris 1.12.3, Sodium 0.9.3 và Complementary Reimagined r5.10.1. Cửa sổ 960 × 540, đầu vào Quality 640 × 360, khoảng nhìn 4 chunk. Phím F7, F8, F9, F10 được gửi qua KeyMapping trong client thử. Mod tự động thử nghiệm không nằm trong bản phát hành.

- Loader 0.20.1, chuyển DLSS → FSR 3 FG → DLSS. Lumen ghi nhận 726 lần DLSS thành công và 720 khung hình có lệnh Path Tracing. Kiểm tra thêm chế độ Balanced sau khi trở lại DLSS. Thoát mã 0.
- Loader 0.20.1, khởi động ngay với FSR 3 FG rồi bật Path Tracing. Từ tick 120 đến 200, bộ đếm game tăng 532 → 731 và số lượt trình chiếu tăng 793 → 1.191. Chênh lệch tương ứng 199 khung game dựng và 398 lượt trình chiếu. Thoát mã 0.
- Loader 0.19.5, bộ mod mở rộng có Distant Horizons 3.4.1 và Meteor Client 26.3-56. Vào thế giới thành công, không gặp lại VerifyError của bản 26.3-13. Chuyển DLSS → FSR 3 FG → DLSS, ghi nhận 714 lượt DLSS thành công và 716 khung có lệnh Path Tracing. Trong khoảng tick 240 đến 280 có 100 khung game dựng và 200 lượt trình chiếu.
- Trong bộ mở rộng, trước khi cài Cache Exit, luồng đóng gói và lưu cache Baritone khiến watchdog báo lỗi sau khi đóng client. Sau khi cài, cache nạp lại được, hoàn tất lưu và client thoát với mã 0.

Bộ đếm trên đo lượt trình chiếu do SDK trả về. Chưa đo mức tăng FPS, độ trễ, chạy dài hạn, GPU khác hay máy chủ nhiều người chơi. Shader pack vẫn cảnh báo về BIOME_ICE_CAVES và thuộc tính của stone_slab. Chưa kiểm thử mọi shader pack.
