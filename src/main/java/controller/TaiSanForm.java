package controller;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import java.math.BigDecimal;
import java.sql.Date;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

// Quy tắc nhập liệu dùng chung cho tài sản và chi tiết phiếu thanh lý.
final class TaiSanForm {
    private TaiSanForm() {}

    static final Map<String, String> CONDITIONS = new LinkedHashMap<>();
    static {
        CONDITIONS.put("Tot", "Tốt");
        CONDITIONS.put("Moi", "Mới");
        CONDITIONS.put("Hong", "Hư hỏng");
        CONDITIONS.put("Mat", "Mất");
        CONDITIONS.put("ThieuPhuKien", "Thiếu phụ kiện");
        CONDITIONS.put("CanBaoTri", "Cần bảo trì");
    }

    static void prepare(HttpServletRequest req, String key) {
        HttpSession session = req.getSession();
        if (session.getAttribute(key) == null) session.setAttribute(key, UUID.randomUUID().toString());
        req.setAttribute("conditions", CONDITIONS);
    }

    static boolean validToken(HttpServletRequest req, String key) {
        Object token = req.getSession().getAttribute(key);
        return token != null && token.equals(req.getParameter("csrfToken"));
    }

    static String param(HttpServletRequest req, String name) {
        String value = req.getParameter(name);
        return value == null ? "" : value.strip();
    }

    static String field(HttpServletRequest req, String name, String label, int max, boolean required) {
        String value = param(req, name);
        if (required && value.isBlank()) throw new IllegalArgumentException("Vui lòng nhập " + label + ".");
        if (value.length() > max) throw new IllegalArgumentException("Độ dài tối đa của " + label + " là " + max + " ký tự.");
        return value.isEmpty() ? null : value;
    }

    static int id(String value) {
        try {
            int id = Integer.parseInt(value);
            if (id > 0) return id;
        } catch (NumberFormatException ignored) {
            // Giá trị trống hoặc ngoài phạm vi số nguyên.
        }
        throw new IllegalArgumentException("Mã định danh không hợp lệ.");
    }

    static Date date(String value) {
        if (value.isEmpty()) return null;
        try {
            LocalDate d = LocalDate.parse(value);
            if (d.getYear() >= 1000 && d.getYear() <= 9999) return Date.valueOf(d);
        } catch (DateTimeParseException ignored) {
            // Hiển thị thông báo chung cho ngày không tồn tại hoặc sai định dạng.
        }
        throw new IllegalArgumentException("Ngày không hợp lệ.");
    }

    static BigDecimal money(String value) {
        if (!value.matches("[0-9]{1,13}([.][0-9]{1,2})?")) {
            throw new IllegalArgumentException("Số tiền phải từ 0 đến 9.999.999.999.999,99 đồng, tối đa 2 chữ số thập phân.");
        }
        return new BigDecimal(value);
    }
}
