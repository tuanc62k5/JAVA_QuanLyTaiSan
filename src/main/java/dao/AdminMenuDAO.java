package dao;

import context.DBContext;
import model.AdminMenu;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.ArrayList;
import java.util.List;

public class AdminMenuDAO {
    public List<AdminMenu> getActiveMenus() {
        List<AdminMenu> list = new ArrayList<>();
        String query = "SELECT * FROM adminmenu WHERE IsActive = 1 ORDER BY ItemOrder ASC";
        
        try (Connection conn = new DBContext().getConnection();
             PreparedStatement ps = conn.prepareStatement(query);
             ResultSet rs = ps.executeQuery()) {
             
            while (rs.next()) {
                list.add(new AdminMenu(
                    rs.getLong("AdminMenuID"),
                    rs.getString("ItemName"),
                    rs.getInt("ItemLevel"),
                    rs.getInt("ParentLevel"),
                    rs.getInt("ItemOrder"),
                    rs.getInt("IsActive"),
                    rs.getString("ItemTarget"),
                    rs.getString("AreaName"),
                    rs.getString("ControllerName"),
                    rs.getString("ActionName"),
                    rs.getString("Icon"),
                    rs.getString("IdName")
                ));
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return list;
    }
}