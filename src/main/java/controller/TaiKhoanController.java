package controller;

import dao.TaiKhoanDAO;
import model.TaiKhoan;
import java.io.IOException;
import java.util.List;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

@WebServlet(name = "TaiKhoanController", urlPatterns = {"/admin/taikhoan"})
public class TaiKhoanController extends HttpServlet {
    private static final long serialVersionUID = 1L;
    private TaiKhoanDAO taiKhoanDAO = new TaiKhoanDAO();

    private boolean isAdmin(HttpServletRequest request, HttpServletResponse response) throws IOException {
        HttpSession session = request.getSession(false);
        TaiKhoan acc = (session != null) ? (TaiKhoan) session.getAttribute("account") : null;
        if (acc == null) {
            response.sendRedirect(request.getContextPath() + "/login");
            return false;
        }
        if (!"Admin".equalsIgnoreCase(acc.getVaiTro())) {
            response.sendError(HttpServletResponse.SC_FORBIDDEN);
            return false;
        }
        return true;
    }

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        if (!isAdmin(request, response)) return;

        String action = request.getParameter("action");
        if (action == null) action = "index";

        switch (action) {
            case "create":
                request.setAttribute("departments", taiKhoanDAO.getDepartments(null));
                request.setAttribute("tk", new TaiKhoan());
                request.getRequestDispatcher("/admin/taikhoan/create.jsp").forward(request, response);
                break;

            case "edit":
                int idEdit = Integer.parseInt(request.getParameter("id"));
                TaiKhoan tkEdit = taiKhoanDAO.getTaiKhoanById(idEdit);
                if (tkEdit == null) {
                    response.sendError(HttpServletResponse.SC_NOT_FOUND);
                    return;
                }
                request.setAttribute("departments", taiKhoanDAO.getDepartments(tkEdit.getPbId()));
                request.setAttribute("tk", tkEdit);
                request.getRequestDispatcher("/admin/taikhoan/edit.jsp").forward(request, response);
                break;

            default:
                String keyword = request.getParameter("keyword");
                String vaiTro = request.getParameter("vaiTro");
                String trangThai = request.getParameter("trangThai");

                List<TaiKhoan> list = taiKhoanDAO.searchTaiKhoan(keyword, vaiTro, trangThai);
                request.setAttribute("listTaiKhoan", list);
                request.setAttribute("keyword", keyword);
                request.setAttribute("vaiTro", vaiTro);
                request.setAttribute("trangThai", trangThai);
                request.getRequestDispatcher("/admin/taikhoan/index.jsp").forward(request, response);
                break;
        }
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        if (!isAdmin(request, response)) return;
        request.setCharacterEncoding("UTF-8");
        HttpSession session = request.getSession();

        String action = request.getParameter("action");

        if ("delete".equals(action)) {
            int id = Integer.parseInt(request.getParameter("tkId"));
            TaiKhoan currentAcc = (TaiKhoan) session.getAttribute("account");

            if (currentAcc != null && currentAcc.getTkId() == id) {
                session.setAttribute("errorMsg", "Không thể tự xóa tài khoản đang đăng nhập!");
                response.sendRedirect(request.getContextPath() + "/admin/taikhoan");
                return;
            }

            String errorMsg = taiKhoanDAO.deleteTaiKhoan(id);
            if (errorMsg != null) {
                session.setAttribute("errorMsg", errorMsg);
            } else {
                session.setAttribute("successMsg", "Xóa tài khoản thành công.");
            }
            response.sendRedirect(request.getContextPath() + "/admin/taikhoan");
            return;
        }

        int tkId = "edit".equals(action) ? Integer.parseInt(request.getParameter("tkId")) : 0;
        String tenDangNhap = request.getParameter("tenDangNhap");
        String matKhau = request.getParameter("matKhau");
        String hoTen = request.getParameter("hoTen");
        String email = request.getParameter("email");
        String soDienThoai = request.getParameter("soDienThoai");
        String vaiTro = request.getParameter("vaiTro");
        int trangThai = "true".equals(request.getParameter("trangThai")) || "1".equals(request.getParameter("trangThai")) ? 1 : 0;
        String pbIdRaw = request.getParameter("pbId");
        Integer pbId = (pbIdRaw != null && !pbIdRaw.trim().isEmpty()) ? Integer.parseInt(pbIdRaw) : null;

        TaiKhoan tk = new TaiKhoan(tkId, tenDangNhap, matKhau, hoTen, email, soDienThoai, vaiTro, trangThai, pbId);

        String error = null;
        if (!"Admin".equals(vaiTro) && !"NhanVien".equals(vaiTro)) {
            error = "Vai trò không hợp lệ!";
        } else if (taiKhoanDAO.isUsernameExists(tenDangNhap, tkId)) {
            error = "Tên đăng nhập đã tồn tại!";
        } else if (taiKhoanDAO.isEmailExists(email, tkId)) {
            error = "Email đã tồn tại!";
        } else if ("create".equals(action) && (matKhau == null || matKhau.trim().isEmpty())) {
            error = "Vui lòng nhập mật khẩu!";
        }

        if (error != null) {
            request.setAttribute("error", error);
            request.setAttribute("tk", tk);
            request.setAttribute("departments", taiKhoanDAO.getDepartments(pbId));
            String view = "create".equals(action) ? "/admin/taikhoan/create.jsp" : "/admin/taikhoan/edit.jsp";
            request.getRequestDispatcher(view).forward(request, response);
            return;
        }

        if ("create".equals(action)) {
            taiKhoanDAO.insertTaiKhoan(tk);
            session.setAttribute("successMsg", "Thêm tài khoản thành công.");
        } else if ("edit".equals(action)) {
            taiKhoanDAO.updateTaiKhoan(tk);
            session.setAttribute("successMsg", "Cập nhật tài khoản thành công.");
        }

        response.sendRedirect(request.getContextPath() + "/admin/taikhoan");
    }
}