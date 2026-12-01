-- I2. Suất chiếu giá từ 90.000 đến 110.000 còn ghế (xem đề). Viết MỘT câu SELECT bên dưới, kết thúc bằng dấu ;
-- 4.1.2. Suất chiếu theo khoảng giá – tệp sql/intern/i2_suat_theo_gia.sql
-- • Liệt kê các suất chiếu có giá vé từ 90.000 đến 110.000 đồng (tính cả hai mức) và
-- còn ít nhất 1 ghế trống.
-- • Cột kết quả: title (tên phim), room_name (tên phòng), start_time, price.
-- • Sắp xếp: theo price giảm dần; cùng giá thì theo start_time tăng dần
SELECT m.title, r.name AS room_name, s.start_time, s.price
FROM showtimes s
JOIN movies m ON s.movie_id = m.id
JOIN rooms r ON s.room_id = r.id
WHERE s.price BETWEEN 90000 AND 110000 AND s.available_seats > 0
ORDER BY s.price DESC, s.start_time ASC;
