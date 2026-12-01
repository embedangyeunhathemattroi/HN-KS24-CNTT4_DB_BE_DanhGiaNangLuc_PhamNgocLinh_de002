package vn.rikkei.cinemabox;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.dao.DataAccessException;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
class Pha1IntegrationTest {
    @Autowired MockMvc mvc;
    @Autowired JdbcTemplate jdbc;

    private String sql(String path) throws Exception {
        return Files.readString(Path.of(path));
    }

    @Test
    void truyVanPha1ChayTrenSchemaMau() throws Exception {
        assertEquals(3, jdbc.queryForList(sql("sql/intern/i1_phim_dai.sql")).size());
        assertEquals(3, jdbc.queryForList(sql("sql/intern/i2_suat_theo_gia.sql")).size());
        assertEquals(2, jdbc.queryForList(sql("sql/intern/i3_ve_da_huy.sql")).size());
        var revenue = jdbc.queryForList(sql("sql/fresher/f2_doanh_thu_theo_phong.sql"));
        assertEquals(4, revenue.size());
        assertEquals(4L, ((Number) revenue.stream()
                .filter(row -> "Phòng 1".equals(row.get("ROOM_NAME")))
                .findFirst().orElseThrow().get("SO_SUAT")).longValue());
        assertFalse(jdbc.queryForList(sql("sql/fresher/f3_phim_ban_chay.sql")).isEmpty());
    }

    @Test
    void xemVeVaXuLyIdKhongTonTai() throws Exception {
        mvc.perform(get("/api/bookings/3"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.customerName").value("Nguyễn Văn An"))
                .andExpect(jsonPath("$.movieTitle").value("Hành Tinh Cát Đỏ"))
                .andExpect(jsonPath("$.startTime").value("2026-12-04T20:30:00"))
                .andExpect(jsonPath("$.status").value("CANCELLED"))
                .andExpect(jsonPath("$.customerId").doesNotExist());
        mvc.perform(get("/api/bookings/9999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error").value("NOT_FOUND"));
    }

    @Test
    void taoKhachVaKiemTraLoiDauVao() throws Exception {
        String body = "{\"fullName\":\"Khách Kiểm Tra\",\"email\":\"pha1-check@example.com\"}";
        mvc.perform(post("/api/customers").contentType("application/json").content(body))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.fullName").value("Khách Kiểm Tra"))
                .andExpect(jsonPath("$.memberLevel").value("STANDARD"))
                .andExpect(jsonPath("$.createdAt").exists());
        mvc.perform(post("/api/customers").contentType("application/json").content(body))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error").value("CONFLICT"));
        mvc.perform(post("/api/customers").contentType("application/json")
                        .content("{\"fullName\":\"   \",\"email\":\"bad\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("VALIDATION_FAILED"));
        mvc.perform(get("/api/customers?size=21"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("BAD_REQUEST"));
        mvc.perform(get("/api/customers?page=0&size=5"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.size").value(5))
                .andExpect(jsonPath("$.content[0].email").value("pha1-check@example.com"));
        mvc.perform(get("/api/customers?page=999&size=5"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").isEmpty());
    }

    @Test
    void promotionsChanDuLieuSai() throws Exception {
        jdbc.execute(sql("sql/fresher/f1_promotions.sql"));
        jdbc.update("INSERT INTO promotions(code, discount_percent, movie_id, valid_from, valid_to) VALUES (?, ?, ?, ?, ?)",
                "ALL", 20, null, "2026-12-01", "2026-12-01");
        assertThrows(DataAccessException.class, () -> jdbc.update(
                "INSERT INTO promotions(code, discount_percent, valid_from, valid_to) VALUES (?, ?, ?, ?)",
                "ALL", 20, "2026-12-01", "2026-12-02"));
        assertThrows(DataAccessException.class, () -> jdbc.update(
                "INSERT INTO promotions(code, discount_percent, movie_id, valid_from, valid_to) VALUES (?, ?, ?, ?, ?)",
                "BAD-MOVIE", 20, 9999, "2026-12-01", "2026-12-02"));
        assertThrows(DataAccessException.class, () -> jdbc.update(
                "INSERT INTO promotions(code, discount_percent, valid_from, valid_to) VALUES (?, ?, ?, ?)",
                "BAD-RATE", 51, "2026-12-01", "2026-12-02"));
        assertThrows(DataAccessException.class, () -> jdbc.update(
                "INSERT INTO promotions(code, discount_percent, valid_from, valid_to) VALUES (?, ?, ?, ?)",
                "BAD-DATE", 20, "2026-12-02", "2026-12-01"));
    }
}
