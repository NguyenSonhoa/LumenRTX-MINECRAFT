# Nhật ký thay đổi

## 0.2.0 cho Minecraft Java 26.3 • 16/12/2026

- F9 chuyển sang FSR 3 Frame Generation và trở về chế độ trước trong cùng phiên. Thông báo phân biệt đang chờ với khi bộ trình chiếu đã nhận khung tạo thêm. Tính năng này chuyển bộ nâng độ phân giải sang FSR 3.
- F10 bật hoặc tắt ánh sáng gián tiếp bằng Path Tracing lai hai lần phản xạ. Dùng màu bản đồ, độ sáng khối và ánh sáng mặt trời. Giữ công tắc bóng nắng F7 độc lập. Hỗ trợ DLSS, DLAA và FSR 3 Frame Generation cùng Iris.
- Sửa cách lấy mốc đếm mới sau khi Vulkan tạo lại bộ trình chiếu. Kiểm tra hiệu ứng trong game với và không có shader ở các lần thử phát triển, kiểm tra chuyển chế độ trên JAR cuối với Iris và Complementary.
- Tài liệu nêu cách xử lý lỗi vào thế giới do Meteor Client 26.3-13 và Sodium 0.9.3. Đã xác minh với Meteor Client 26.3-56. Cung cấp riêng Cache Exit 1.0.0 cho lỗi chờ luồng Baritone khi đóng game.
- Gradle chạy 20 kiểm thử, đạt 20, bỏ qua 0. Bản build từ thư mục sạch trùng mã băm cả hai JAR. Kiểm tra thế giới đơn, chưa đo hiệu năng dài hạn hoặc kiểm tra máy chủ nhiều người chơi. Phát hành dành cho client, không thay đổi máy chủ.

## 0.1.0 • 16/12/2026

- Bổ sung bóng mặt trời qua Vulkan ray query, điều khiển DLSS và DLAA, hỗ trợ Iris 1.12.3 và Sodium 0.9.3. Đã thử trên client Windows và chạy 12 kiểm thử.
