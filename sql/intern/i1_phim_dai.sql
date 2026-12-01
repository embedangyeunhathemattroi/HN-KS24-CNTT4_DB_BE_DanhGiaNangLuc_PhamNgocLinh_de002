-- I1. Phim chính kịch, hài dài từ 100 phút (xem đề). Viết MỘT câu SELECT bên dưới, kết thúc bằng dấu ;

-- 4.1.1. Phim dài thể loại chính kịch, hài – tệp sql/intern/i1_phim_dai.sql
-- • Liệt kê các phim thể loại DRAMA hoặc COMEDY có thời lượng từ 100 phút trở
-- lên.
-- • Cột kết quả: title, genre, duration_min.
-- • Sắp xếp: phim dài hơn trước; cùng thời lượng thì theo title tăng dần
SELECT title, genre, duration_min
FROM movies
WHERE genre IN ('DRAMA', 'COMEDY') AND duration_min >= 100
ORDER BY duration_min DESC, title ASC;