Phân tích logic
Qua việc xem xét mã nguồn của lớp InsecureTokenService, hệ thống đang đối mặt với hai lỗ hổng bảo mật nghiêm trọng (CWE-798: Use of Hardcoded Credentials và CWE-613: Insufficient Session Expiration).

1. Lỗ hổng 1: HARDCODED_SECRET_KEY (Khóa bí mật bị đóng cứng)
   Nguyên nhân: Chuỗi ký tự dùng để ký và xác thực token (ThisIsAVerySecretKeyButItsHardcodedAndTooShort) nằm lộ thiên ngay trong code. Chuỗi này cũng quá ngắn so với tiêu chuẩn mã hóa SHA-256 (yêu cầu tối thiểu 256-bit / 32 bytes).

Kịch bản khai thác: * Lộ mã nguồn: Kẻ tấn công có thể tiếp cận chuỗi này thông qua các kho lưu trữ Git công khai/nội bộ bị rò rỉ, hoặc sử dụng các công cụ dịch ngược (Reverse Engineering) file .class / .jar của ứng dụng.

Mạo danh toàn diện: Khi chiếm được Signature Key, kẻ tấn công hoàn toàn không cần bẻ khóa hệ thống. Họ tự tạo ra một JWT hoàn chỉnh trên các trang như jwt.io, đặt giá trị sub (subject) thành "admin", tự ký bằng khóa này rồi gửi lên server.

Hậu quả: Hệ thống chứng khoán sẽ phê duyệt token giả mạo này là hoàn toàn hợp lệ. Kẻ tấn công có thể đặt lệnh mua/bán trái phép, rút tiền hoặc đánh cắp toàn bộ thông tin tài khoản người dùng mà không để lại dấu vết bất thường ở tầng xác thực.

2. Lỗ hổng 2: ACCESS_TOKEN_EXPIRATION_DAYS = 30 (Thời gian sống quá dài)
   Nguyên nhân: Access Token đại diện cho quyền truy cập trực tiếp (Stateless Session) nhưng lại được cấu hình thời hạn lên tới 30 ngày.

Kịch bản khai thác: Khi người dùng truy cập mạng công cộng (WiFi quán cafe) bị tấn công Man-in-the-middle (MITM), hoặc thiết bị của họ dính phần mềm độc hại (Malware), Access Token có thể bị đánh cắp (Token Hijacking).

Hậu quả: Do bản chất của JWT truyền thống là không trạng thái (Server không lưu giữ phiên để thu hồi), token bị lộ sẽ giữ nguyên hiệu lực trên toàn hệ thống trong suốt 30 ngày. Kẻ tấn công có một khoảng thời gian khổng lồ để thực hiện các giao dịch tài chính bất hợp pháp mà người dùng không thể ngắt phiên từ xa một cách dễ dàng.