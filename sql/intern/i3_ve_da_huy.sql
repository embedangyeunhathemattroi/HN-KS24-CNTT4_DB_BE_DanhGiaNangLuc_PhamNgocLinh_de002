-- I3. Danh sách vé đã huỷ (xem đề). Viết MỘT câu SELECT bên dưới, kết thúc bằng dấu ;
-- 4.1.3. Danh sách vé đã huỷ – tệp sql/intern/i3_ve_da_huy.sql
-- • Liệt kê các vé có trạng thái CANCELLED kèm thông tin khách và phim.
-- • Cột kết quả: booking_id, full_name, email, title (tên phim), created_at
-- (thời điểm đặt vé).
-- • Sắp xếp: vé đặt gần nhất trước (created_at giảm dần).
SELECT b.booking_id, c.full_name, c.email, m.title, b.created_at
FROM bookings b
JOIN customers c ON b.customer_id = c.customer_id
JOIN movies m ON b.movie_id = m.movie_id
WHERE b.status = 'CANCELLED'
ORDER BY b.created_at DESC;
