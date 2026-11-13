package filter;

import model.TaiKhoan;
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
        String uri = req.getRequestURI();

        if (acc == null) {
            res.sendRedirect(req.getContextPath() + "/login");
            return;
        }

        String role = acc.getVaiTro();

        if (uri.contains("/admin/") && !"Admin".equalsIgnoreCase(role)) {
            res.sendRedirect(req.getContextPath() + "/user/home");
            return;
        }
        if (uri.contains("/user/") && !"NhanVien".equalsIgnoreCase(role)) {
            res.sendRedirect(req.getContextPath() + "/admin/home");
            return;
        }

        chain.doFilter(request, response);
    }
}