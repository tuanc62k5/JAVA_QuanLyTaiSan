package controller;

import model.AdminMenu;
import model.AdminMenuDAO;
import java.io.IOException;
import java.util.List;
import jakarta.servlet.*;
import jakarta.servlet.annotation.WebFilter;

@WebFilter("/admin/*")
public class AdminMenuFilter implements Filter {
    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {
        
        AdminMenuDAO menuDAO = new AdminMenuDAO();
        List<AdminMenu> listMenu = menuDAO.getActiveMenus();
        request.setAttribute("listAdminMenu", listMenu);
        
        chain.doFilter(request, response);
    }
}