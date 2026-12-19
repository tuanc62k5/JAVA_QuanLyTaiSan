package controller;

import model.TaiKhoan;

import java.io.IOException;

import dao.TaiKhoanDAO;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

@WebServlet(name = "LoginController", urlPatterns = {"/login"})
public class LoginController extends HttpServlet {
    private static final long serialVersionUID = 1L;
    private TaiKhoanDAO taiKhoanDAO = new TaiKhoanDAO();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) 
            throws ServletException, IOException {
        request.getRequestDispatcher("/login.jsp").forward(request, response);
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response) 
            throws ServletException, IOException {
        request.setCharacterEncoding("UTF-8");
        String user = request.getParameter("username");
        String pass = request.getParameter("password");

        TaiKhoan acc;
        try {
            acc = taiKhoanDAO.checkLogin(user, pass);
        } catch (Exception exception) {
            log("Không thể kết nối cơ sở dữ liệu khi đăng nhập", exception);
            response.setStatus(HttpServletResponse.SC_SERVICE_UNAVAILABLE);
            request.setAttribute("error", "Không thể kết nối cơ sở dữ liệu. Vui lòng kiểm tra MySQL và cấu hình kết nối.");
            request.getRequestDispatcher("/login.jsp").forward(request, response);
            return;
        }

        if (acc == null) {
            request.setAttribute("error", "Sai tên đăng nhập, mật khẩu hoặc tài khoản đã bị khóa!");
            request.getRequestDispatcher("/login.jsp").forward(request, response);
        } else {
            HttpSession session = request.getSession();
            session.setAttribute("account", acc);
            // JSP nhân viên dùng tên taiKhoan; giữ account cho các filter/controller hiện có.
            session.setAttribute("taiKhoan", acc);

            String role = acc.getVaiTro();
            if ("Admin".equalsIgnoreCase(role)) {
                response.sendRedirect(request.getContextPath() + "/admin/home");
            } else {
                response.sendRedirect(request.getContextPath() + "/user/home");
            }
        }
    }
}
