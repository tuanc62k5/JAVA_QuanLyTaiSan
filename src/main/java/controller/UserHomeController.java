package controller;

import java.io.IOException;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

@WebServlet(name = "UserHomeController", urlPatterns = {"/user/home"})
public class UserHomeController extends HttpServlet {
    private static final long serialVersionUID = 1L;

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) 
            throws ServletException, IOException {
        
        // Sau này lấy ID nhân viên từ Session để truy vấn danh sách tài sản nhân viên đó đang sử dụng
        // List<TaiSan> myAssets = taiSanDAO.getTaiSanByNhanVien(userId);
        // request.setAttribute("myAssets", myAssets);
        
        request.getRequestDispatcher("/user/index.jsp").forward(request, response);
    }
}