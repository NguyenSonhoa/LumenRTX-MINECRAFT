# Nemotron 3.5 Super VL cho Lumen RTX 0.3.1

1. Tạo khóa qua [NVIDIA Build](https://build.nvidia.com/nvidia/nemotron-3.5-super-vl-120b-a12b/apireference). Thu hồi mọi khóa đã chia sẻ. Không lưu khóa trong tệp hoặc gửi vào chat.
2. Giải nén cả thư mục. Cài Python 3.10 trở lên có Tkinter. Mở **Run.bat** hoặc **Bat-Nemotron.cmd**. Gõ khóa, nhấn **Ctrl+V** hoặc chọn **Dán**. Nút Dán thay toàn bộ nội dung bằng văn bản từ clipboard. Ô nhập hiện dấu chấm và số ký tự. Nhấn **Bật Nemotron**. Nếu dùng clipboard, hãy xóa khóa khỏi đó sau khi dán.
3. Giữ cửa sổ này mở khi chơi. Dùng cấu hình mặc định của mod kết nối đến 127.0.0.1 cổng 8000, không đặt LUMEN_NIM_MODE=cloud hoặc LUMEN_NIM_MODEL cho launcher. Vào Overworld, chọn DLSS Quality, bật F10, chờ 90 khung ổn định và nhấn J. Đổi lại bằng U.
4. Chờ đề xuất hiện trong game và cửa sổ Nemotron. Trạng thái đang chờ chỉ xác nhận dịch vụ đã mở trên máy. Lần nhấn J đầu tiên mới gọi NVIDIA. Nhấn **Dừng và đóng** để thoát. Nếu chưa có khóa, AUTO và AI chuyển động trên GPU vẫn hoạt động.

Mỗi lần J có thể tiêu hao hạn mức tài khoản. Dịch vụ chỉ chấp nhận các thông số CPU, thời gian khung và quét khối, độ phân giải, mục tiêu FPS, số mẫu và trạng thái tạo khung. Nó gửi số liệu đó cho NVIDIA đến mô hình nvidia/nemotron-3.5-super-vl-120b-a12b. Không gửi ảnh, thế giới hay nội dung trò chuyện. Chỉ FAST, AUTO và QUALITY được chấp nhận. Nếu lỗi hoặc phản hồi chậm, mod giữ nguyên thiết lập.

Khóa nhập khi chạy chỉ ở bộ nhớ tiến trình. Dịch vụ chỉ lắng nghe trên máy này, từ chối truy vấn trình duyệt có Origin và giới hạn mỗi lần cách nhau khoảng 30 giây. Chương trình cục bộ khác biết giao thức vẫn có thể yêu cầu chọn chất lượng. Chỉ mở khi chơi trên máy tin cậy.

## Các cách chạy khác

- Cầu nối này dùng được với cả Lumen RTX 0.3.0 và 0.3.1. Nếu cửa sổ báo cổng 8000 đang bận, đóng phiên cầu nối cũ trước. Nếu thiếu Tkinter, cài thêm Tcl/Tk từ trình cài Python cho Windows.
- Khi dùng dòng lệnh, chạy `python -I -B -X utf8 nemotron.py`. Dùng biến NVIDIA_API_KEY riêng cho tiến trình này hoặc nhập ở dòng nhắc ẩn toàn bộ ký tự.
- Từ 0.3.1, có thể gọi trực tiếp bằng cách đặt LUMEN_NIM_MODE=nemotron và NVIDIA_API_KEY trong môi trường của launcher. Chỉ sử dụng cách này với hồ sơ tin cậy vì các mod khác trong JVM có thể đọc biến môi trường. Chọn một cách kết nối duy nhất.

Chạy `python -B Kiem-tra.py` và `python -B Kiem-tra-cua-so.py` để thử cục bộ bằng phản hồi và clipboard giả lập. Không cần khóa cho bài thử.
