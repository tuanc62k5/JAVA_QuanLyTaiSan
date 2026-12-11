package controller;

import model.TaiSan;

import java.io.IOException;
import java.util.List;

import dao.TaiSanDAO;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

@WebServlet(name = "TaiSanController", urlPatterns = {"/admin/taisan"})
public class TaiSanController extends HttpServlet {
    private static final long serialVersionUID = 1L;

    @Override
    protected void doGet(HttpServletRequest request,
            HttpServletResponse response)
            throws ServletException, IOException {

        TaiSanDAO dao = new TaiSanDAO();

        List<TaiSan> list = dao.getAllTaiSan();

        request.setAttribute("listTS", list);

        request.getRequestDispatcher("/admin/taisan/index.jsp")
               .forward(request, response);
    }
}