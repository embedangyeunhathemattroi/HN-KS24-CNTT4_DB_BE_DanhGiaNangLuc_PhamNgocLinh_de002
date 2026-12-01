# Bài làm CinemaBox – Database + Backend

Họ tên:Phạm Ngoc Linh
Mã sinh viên:HN_PTIT_082
Lớp:HNK24CNTT4

## Pha 1 (không dùng AI)

Tự đánh dấu phần đã xong trước mốc 1 (chỉ để GV tham khảo, không thay cho kết quả chấm):

- [x] I1  - [x] I2  - [x] I3  - [x] Endpoint GET /api/bookings/{id}
- [x] F1  - [x] F2  - [x] F3  - [ ] API khách hàng (tạo, xem, danh sách, validate, lỗi)

Ghi chú (nếu có):

## Pha 2 (được dùng AI)

### Chống bán vượt số ghế

Mỗi giao dịch đặt vé lấy khoá ghi bi quan trên dòng suất chiếu trước khi kiểm tra số ghế. Giao dịch giữ khoá đến khi commit hoặc rollback, nên yêu cầu tiếp theo cho cùng suất đọc số ghế đã cập nhật. Khi hủy, khoá dòng vé bảo đảm mỗi vé chỉ chuyển sang CANCELLED một lần, rồi khoá dòng suất chiếu để cộng ghế mà không ghi đè giao dịch đặt vé đang chạy. Ràng buộc CHECK trong H2 chặn số ghế âm ngay tại cơ sở dữ liệu.

### Hoàn tác khi thanh toán lỗi

Trong phương thức có @Transactional, số ghế được trừ trên entity đang được quản lý và vé chỉ được lưu sau khi cổng thanh toán trả mã. PaymentFailedException là ngoại lệ runtime nên Spring rollback giao dịch, rồi bộ xử lý lỗi tập trung trả 402 PAYMENT_FAILED.

### Kiểm thử

- TuKiemTraTest kiểm tra API phim mẫu và cấu trúc lỗi 404.
- Pha1IntegrationTest kiểm tra truy vấn SQL trên dữ liệu mẫu, các ràng buộc promotions, chi tiết vé và API khách hàng.
- BookingIntegrationTest.paymentFailureRollsBackSeatsAndBooking kiểm tra 402, giữ nguyên ghế và không tạo lượt đặt.
- BookingIntegrationTest.concurrentBookingsSellExactlyAvailableSeats gửi 12 yêu cầu tranh 5 ghế và kiểm tra đúng 5 lượt thành công, 7 lượt bị từ chối, không còn ghế.
- BookingIntegrationTest.concurrentPaymentRejectionsLeaveSeatsForSuccessfulRequests gửi đồng thời 4 lượt hợp lệ và 4 lượt vượt hạn mức, kiểm tra mã HTTP và đối chiếu ghế, vé, mã thanh toán trong DB.
- BookingIntegrationTest.concurrentBookingsOnTwoShowtimesPreserveBothInvariants kiểm tra hai suất cùng nhận yêu cầu, số ghế và vé của từng suất khớp nhau.
- BookingIntegrationTest.goldDiscountRoundsDownAndConcurrentCancellationRestoresSeatsOnce kiểm tra giảm 10% làm tròn xuống, hủy đồng thời chỉ hoàn ghế một lần, hủy lại trả INVALID_STATE.
- BookingIntegrationTest.databaseRejectsNegativeSeats thử cập nhật ghế âm trực tiếp và kiểm tra H2 từ chối.

Gradle 8.14.3 chạy thành công hai tác vụ test và bootJar. Cả 12 test đều đạt trên H2.

### Nhật ký dùng AI

| # | Yêu cầu gửi AI | Gợi ý của AI | Xử lý và kiểm chứng |
|---|---|---|---|
| 1 | Rà soát mã theo đề và kiểm tra các lỗi còn lại | Phát hiện mức giảm GOLD và hai DTO đặt, xem vé cần kiểm tra lại | Theo yêu cầu mới của tôi, dùng mức giảm 10% làm tròn xuống; JUnit kiểm tra 3 vé giá 125.001 đồng cho tổng 337.502 đồng và API GET trả đúng cấu trúc. Đề gốc ghi giảm 15%, cần xác nhận trước khi nộp. |
| 2 | Hoàn thiện chống bán vượt ghế, rollback và hủy vé | Giữ khóa dòng suất chiếu đang có, thêm khóa dòng vé khi hủy và CHECK số ghế | Giữ cơ chế khóa dòng và rollback của Spring. Bổ sung hủy và CHECK, xác minh bằng các test đồng thời và truy vấn trực tiếp H2. |
| 3 | Kiểm tra các đầu vào có thể làm API trả sai mã lỗi | Chặn số thập phân cho trường số nguyên, xử lý kiểu nội dung không hỗ trợ và tránh tràn giới hạn offset JPA | Áp dụng trong cấu hình JSON, bộ xử lý lỗi và phân trang khách hàng. |
