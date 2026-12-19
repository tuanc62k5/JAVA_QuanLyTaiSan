package filter;

import model.TaiKhoan;
import dao.TaiKhoanDAO;
import java.io.IOException;
import jakarta.servlet.*;
import jakarta.servlet.annotation.WebFilter;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

@WebFilter(urlPatterns = {"/admin/*", "/user/*"})
public class AuthFilter implements Filter {

    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {
        
        HttpServletRequest req = (HttpServletRequest) request;
        HttpServletResponse res = (HttpServletResponse) response;
        HttpSession session = req.getSession(false);

        TaiKhoan acc = (session != null) ? (TaiKhoan) session.getAttribute("account") : null;
        String path = req.getServletPath();

        if (acc == null) {
            res.sendRedirect(req.getContextPath() + "/login");
            return;
        }

        // Áp dụng việc khóa/xóa/đổi quyền cho cả các phiên đã đăng nhập trước đó.
        try {
            TaiKhoan current = new TaiKhoanDAO().getTaiKhoanById(acc.getTkId());
            if (current == null || current.getTrangThai() != 1) {
                session.invalidate();
                res.sendRedirect(req.getContextPath() + "/login");
                return;
            }
            acc = current;
            session.setAttribute("account", current);
            session.setAttribute("taiKhoan", current);
        } catch (Exception exception) {
            req.getServletContext().log("Không thể kiểm tra quyền truy cập", exception);
            res.sendError(HttpServletResponse.SC_SERVICE_UNAVAILABLE,
                    "Không thể kiểm tra quyền truy cập. Vui lòng thử lại.");
            return;
        }

        String role = acc.getVaiTro();
        boolean admin = "Admin".equalsIgnoreCase(role);
        // LoginController đưa các tài khoản không phải Admin về /user/home.
        boolean user = "NhanVien".equalsIgnoreCase(role) || "QuanLyTaiSan".equalsIgnoreCase(role);
        if (!admin && !user) {
            res.sendError(HttpServletResponse.SC_FORBIDDEN);
            return;
        }

        if (path.startsWith("/admin/") && !admin) {
            res.sendRedirect(req.getContextPath() + "/user/home");
            return;
        }
        if (path.startsWith("/user/") && admin) {
            res.sendRedirect(req.getContextPath() + "/admin/home");
            return;
        }

        chain.doFilter(request, response);
    }
}
