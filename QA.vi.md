# Kiểm thử Lumen RTX 0.3.1

Ngày 20/12/2026 • Minecraft Java 26.3 • Java 25 • Fabric Loader 0.20.1 • Windows x64

- Gradle chạy lại 33 kiểm thử JUnit, đạt 33, bỏ qua 0. Đã đọc phiên bản trong fabric.mod.json và kiểm tra lớp NimAdvisor trong JAR cuối.
- Cầu nối đạt 6 kiểm thử HTTP và 4 kiểm thử cửa sổ Tk. Đã thử nhập ký tự, Ctrl+V, nút Dán, phím Enter, nội dung trống, khóa sai và lỗi cổng bận. Kiểm thử dùng clipboard giả.
- Mã trong JAR thật đọc tên mô hình từ cầu nối qua HTTP cục bộ và nhận kết quả AUTO từ dịch vụ giả lập. Chưa kiểm chứng tài khoản, hạn mức hay độ trễ của dịch vụ NVIDIA trực tuyến.
- Đã chạy JAR trong hồ sơ quay riêng với Vulkan và RTX 4080 SUPER. Iris nhận đủ 96 ảnh màu, 96 ảnh pháp tuyến và 96 ảnh phản chiếu của Lumen Terra. Một lượt chuyển sang FSR 3 FG với pack đầy đủ bị kẹt ở bước trình chiếu của Salt’s AA sau khi có khung tạo thêm. Đã dừng lượt đó. Chưa xác định nguyên nhân. Nếu gặp hiện tượng này, ưu tiên DLSS Quality và giảm tải texture.

- Bản Core nạp 62 ảnh màu khi tắt shader pack và quay lại cả hai trạng thái F7 bằng Vulkan với DLSS Quality. Một số lần khởi động lại Vulkan thoát với mã `0xC0000005`. Chưa xác định nguyên nhân hoặc xác minh đầy đủ labPBR của Core. Không dùng lần game tự chuyển sang OpenGL để so sánh F7.
- Hai MP4 xuất ở 1920×1080, 3.120 khung trong 52 giây, âm thanh stereo 48 kHz. Giây 34 minh họa cách dùng Nemotron. Không có số đo Frame Generation của phiên bản này.

## Kiểm thử Lumen RTX 0.3.0

Ngày 20/12/2026 • Minecraft Java 26.3 • Java 25 • Fabric Loader 0.20.1 • Windows x64 • Vulkan • RTX 4080 SUPER • NVIDIA 621.47

Đạt 31 kiểm thử JUnit, bỏ qua 0. Có kiểm tra biên dịch cả shader dò tia lẫn mạng nơ-ron thành SPIR-V, cách chọn chất lượng, giới hạn số liệu, địa chỉ gửi khóa và xử lý lỗi HTTP.

`LumenRTX-0.3.0+26.3.jar` có SHA-256 `489ee2e3f03b8d1b5d0e5f59335a02f99f6ac8ebb8dbd3adac16c64dee94c5fb`. Dựng lại từ thư mục mã nguồn sạch đạt 31/31 và trùng SHA-256. Huấn luyện lại với PyTorch CPU tái tạo đúng trọng số GLSL.

## Đo trong thế giới đơn

Hồ sơ thử riêng dùng Salt’s AA 1.2, Sodium 0.9.3, Iris 1.12.3, Complementary Reimagined r5.10.1, LumenTerra 1024×, tầm nhìn 4 chunk. Khi bật shader, atlas có đủ 61 ảnh màu, 61 bản đồ pháp tuyến và 61 bản đồ phản xạ. Nhạc nền bằng 0, âm lượng chính giữ ở 1. Hồ sơ ngoại tuyến có cảnh báo xác thực Realms và bộ đếm Windows. Không dùng tài khoản cá nhân.

| Chế độ | Lần 1 | Lần 2 | Lần 3 |
| --- | ---: | ---: | ---: |
| AUTO | 332,85 | 355,62 | 358,04 |
| FAST | 379,23 | 382,81 | 383,86 |

Mỗi lần đo khoảng 6 giây, đếm lượt dựng có dò tia mỗi giây ở góc máy cố định nhìn sân gạch, giữ nguyên giờ nắng. DLSS Quality nhận 1280×720, xuất 1920×1080. Bật F7, F10 và AI chuyển động. Tắt tạo khung. Số liệu không đại diện cho mọi cảnh hoặc FPS hiển thị. Chưa tách riêng chi phí của AI. Bản đo và bản cuối chỉ khác một dòng trống cuối shader chuyển động trong JAR.

Ryzen 7 7800X3D có 8 nhân, 16 luồng, JVM dùng 8 luồng, L3 96 MiB. Với 12 tổ hợp vị trí và chế độ màu, lưới vật liệu và khối khớp phép đọc tham chiếu. Sau 12 lượt làm nóng, trung vị 41 lượt quét giảm từ 1,173 xuống 0,180 ms trong sân và từ 1,234 xuống 0,178 ms ở gần rừng. Đây là thời gian quét khối trên CPU.

## Bóng, chuyển động và NIM

- So bốn tổ hợp F7/F10 trong mỗi nhóm có và không có shader pack. Giữ nguyên góc máy và thời gian trong từng nhóm. Khi tắt F10 và bật F7, trung bình ba kênh RGB tại vùng nền đá từ (1190,725) đến trước (1320,805) giảm 30,36 mức trên 255 khi tắt shader pack và 7,57 khi có Complementary. Vùng sáng từ (730,720) đến trước (830,805) thay đổi dưới 0,01 mức trung bình. Đây là phép đo ảnh đầu ra sau DLSS.
- Khi đứng yên, GPU giữ nguyên 921.600 vector trong khung lấy mẫu. Đọc thêm 24 khung khi camera di chuyển qua tán lá. Có 3 khung ghi nhận hiệu chỉnh, lần lượt 2.225 vector DLSS, 1.444 vector FSR 3 FG và 27.675 vector DLAA. Độ lệch lớn nhất 2,062 pixel sau làm tròn FP16. Không có giá trị vô hạn hoặc NaN. Trình chiếu FSR 3 xác nhận 34 lần trình chiếu trên 18 khung game ở lần kiểm tra đầu. Không suy ra độ trễ hay chất lượng hình ảnh chỉ từ bộ đếm.
- Với 28.239 cặp mô phỏng đủ điều kiện ngoài tập huấn luyện, sai số vị trí trung bình ở nửa bước chuyển động giảm từ 0,64720 xuống 0,44464 pixel. Chưa có dữ liệu chuẩn để đo mức giảm bóng đôi trong game.
- Phím J truy vấn danh sách mô hình và yêu cầu lựa chọn mức qua máy chủ HTTP mô phỏng trên loopback. Đã nhận AUTO, không gửi khóa. Chưa có máy chủ NIM thực hoặc khóa NVIDIA để kiểm tra suy luận trực tiếp.

## Kiểm tra JAR cuối

Mở lại thế giới với đúng JAR ở trên. Có 14.435 lượt DLSS thành công, 14.154 lượt AI cho DLSS/DLAA và 470 lượt AI cho FSR 3 FG. Có xác nhận khung trung gian. Đã đổi U, J qua HTTP mô phỏng, Y, F7, F9, F10 và độ phân giải DLAA. Thoát game bình thường.

Khi bật F7 và tắt F10, so từng cặp ảnh cùng giờ với ảnh tắt cả hai. Tính những pixel giảm hơn 5 mức trung bình RGB. Buổi sáng có 55.791/56.132 điểm ở nửa phải khung hình. Buổi chiều có 62.536/66.157 điểm ở nửa trái. Nửa đêm có 0 điểm và 0 lượt dò bóng nắng trong 2 giây quan sát. So sánh ảnh chỉ kiểm tra tác động trong cảnh này. Mưa được kiểm tra bằng JUnit.

---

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
