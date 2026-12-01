-- F2. Doanh thu theo phòng chiếu (xem đề). Viết MỘT câu SELECT bên dưới, kết thúc bằng dấu ;
-- Với mọi phòng (kể cả phòng chưa bán được vé nào), tính số suất chiếu của phòng
-- và doanh thu, doanh thu chỉ tính vé CONFIRMED.
-- • Cột kết quả: room_name, so_suat (số suất chiếu của phòng, mỗi suất đếm một
-- lần), doanh_thu (tổng total_amount). Phòng chưa có vé CONFIRMED thì
-- doanh_thu bằng 0, không để NULL.
-- • Sắp xếp: doanh_thu giảm dần; bằng nhau thì theo room_name tăng dần
SELECT r.name AS room_name, COUNT(DISTINCT s.id) AS so_suat,
       COALESCE(SUM(b.total_amount),0) AS doanh_thu
FROM rooms r
LEFT JOIN showtimes s ON s.room_id = r.id
LEFT JOIN bookings b ON b.showtime_id = s.id
                    AND b.status = 'CONFIRMED'
GROUP BY r.id, r.name
ORDER BY doanh_thu DESC, r.name ASC;
