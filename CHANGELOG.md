# Nhật ký thay đổi

## 0.3.1 cho Minecraft Java 26.3 • 20/12/2026

- Đã phát hành công khai JAR, ZIP Nemotron và hai MP4 1080p60. Bản dựng cuối giới thiệu Nemotron ở giây 34. Lượt đo FSR 3 bị gián đoạn nên video không công bố FPS. Một số lần khởi động lại Vulkan thoát ngoài dự kiến. [Kết quả kiểm tra](QA.vi.md).

- Thêm tùy chọn `LUMEN_NIM_MODE=nemotron` để phím J gọi Nemotron 3.5 Super VL. Dịch vụ nhận số liệu hiệu năng và đề xuất FAST, AUTO hoặc QUALITY. AUTO mặc định, cơ chế dựng hình và chế độ NIM cục bộ vẫn giữ nguyên.
- Bổ sung [cầu nối Windows](tools/nemotron/HUONG-DAN.md) để dùng khóa riêng bên ngoài launcher. Mở Run.bat, gõ khóa, nhấn Ctrl+V hoặc bấm Dán. Cửa sổ che khóa, báo số ký tự và hiển thị kết quả sau khi nhấn J.
- Thay JAR cũ bằng `LumenRTX-0.3.1+26.3.jar`. Không cần đổi cấu hình đồ họa hay cài thêm trên máy chủ. Cầu nối tùy chọn cũng dùng được với 0.3.0.
- Thêm trailer 52 giây, ảnh bìa và liên kết trong hai hướng dẫn. Cảnh cầu gỗ dùng vật liệu Lumen Terra 1024× mới cho đèn, trụ, lan can, hoa anh đào và cỏ thấp.
- Đạt 33 kiểm thử Java và 10 kiểm thử Python, bỏ qua 0. Đã kiểm tra JAR với cầu nối qua HTTP cục bộ và phản hồi giả lập. Chưa thử với khóa NVIDIA thật. Bản dành cho máy khách đã chạy trong hồ sơ thử riêng. [Tệp phát hành v0.3.1](https://github.com/NguyenSonhoa/LumenRTX/releases/tag/v0.3.1).

## 0.3.0 cho Minecraft Java 26.3 • 20/12/2026

- F7 lấy 2, 4 hoặc 8 mẫu trên đĩa Mặt Trời. Mép bóng rõ ở điểm tiếp xúc, mềm hơn khi vật cản ở xa. Giữ ánh sáng phản xạ riêng và giới hạn tầm bóng bổ sung khi dùng Iris.
- Y bật hoặc tắt mạng nơ-ron chạy trên GPU trước DLSS Super Resolution, DLAA và bước nội suy FSR 3. Mô hình dùng dữ liệu huấn luyện mô phỏng. F9 vẫn dùng FSR 3 để tạo khung hình.
- U đổi AUTO, FAST và QUALITY cho bóng và phản xạ. AUTO dùng thời gian khung dựng và thông số CPU. Giảm chi phí quét khối đã tải, bỏ qua phần rỗng và tái sử dụng dữ liệu khi cảnh không đổi.
- J hỏi NVIDIA NIM một lần sau khi bật F10 và có đủ số liệu. Mặc định kết nối máy cục bộ. Dùng dịch vụ NVIDIA cần cấu hình riêng. Phản hồi chỉ được chọn một trong ba mức.
- Thay JAR cũ bằng `LumenRTX-0.3.0+26.3.jar`, giữ nguyên cấu hình F7/F10 và Salt’s AA 1.2. AI chuyển động mặc định bật. Xem [hướng dẫn](README.vi.md) để đổi phím hoặc tắt AI.
- Thêm [ba cặp ảnh so sánh bóng F7](README.vi.md#so-sánh-bóng-đổ) và bộ 12 ảnh 1080p có thanh kéo. [Bản phát hành công khai v0.3.0](https://github.com/NguyenSonhoa/LumenRTX/releases/tag/v0.3.0) gồm JAR cho Fabric 26.3 và tệp ZIP so sánh.
- Đạt 31/31 kiểm thử, bỏ qua 0. Đã thử trong hồ sơ riêng với Vulkan, DLSS, DLAA, FSR 3 FG và Iris bật/tắt shader pack. Đã thử NIM qua máy chủ HTTP mô phỏng. [Chi tiết kiểm thử](QA.vi.md). Chưa cài vào hồ sơ cá nhân. Không thay đổi máy chủ.

## 0.2.0 cho Minecraft Java 26.3 • 16/12/2026

- F9 chuyển sang FSR 3 Frame Generation và trở về chế độ trước trong cùng phiên. Thông báo phân biệt đang chờ với khi bộ trình chiếu đã nhận khung tạo thêm. Tính năng này chuyển bộ nâng độ phân giải sang FSR 3.
- F10 bật hoặc tắt ánh sáng gián tiếp bằng Path Tracing lai hai lần phản xạ. Dùng màu bản đồ, độ sáng khối và ánh sáng mặt trời. Giữ công tắc bóng nắng F7 độc lập. Hỗ trợ DLSS, DLAA và FSR 3 Frame Generation cùng Iris.
- Sửa cách lấy mốc đếm mới sau khi Vulkan tạo lại bộ trình chiếu. Kiểm tra hiệu ứng trong game với và không có shader ở các lần thử phát triển, kiểm tra chuyển chế độ trên JAR cuối với Iris và Complementary.
- Tài liệu nêu cách xử lý lỗi vào thế giới do Meteor Client 26.3-13 và Sodium 0.9.3. Đã xác minh với Meteor Client 26.3-56. Cung cấp riêng Cache Exit 1.0.0 cho lỗi chờ luồng Baritone khi đóng game.
- Gradle chạy 20 kiểm thử, đạt 20, bỏ qua 0. Bản build từ thư mục sạch trùng mã băm cả hai JAR. Kiểm tra thế giới đơn, chưa đo hiệu năng dài hạn hoặc kiểm tra máy chủ nhiều người chơi. Phát hành dành cho client, không thay đổi máy chủ.

## 0.1.0 • 16/12/2026

- Bổ sung bóng mặt trời qua Vulkan ray query, điều khiển DLSS và DLAA, hỗ trợ Iris 1.12.3 và Sodium 0.9.3. Đã thử trên client Windows và chạy 12 kiểm thử.
