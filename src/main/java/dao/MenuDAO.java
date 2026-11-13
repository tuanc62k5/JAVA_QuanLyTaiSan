
package dao;

import model.Menu;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class MenuDAO {

    public List<Menu> getActiveMenus(Connection connection)
            throws SQLException {

        List<Menu> menuList = new ArrayList<>();

        String sql = "SELECT "
                + "`MenuID`, `MenuName`, `IsActive`, "
                + "`ControllerName`, `ActionName`, "
                + "`Levels`, `ParentID`, `Link`, "
                + "`MenuOrder`, `Position` "
                + "FROM `tblMenu` "
                + "WHERE `IsActive` = 1 "
                + "ORDER BY `MenuOrder` ASC";

        try (PreparedStatement ps = connection.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {

                Menu menu = new Menu();

                menu.setMenuID(rs.getInt("MenuID"));
                menu.setMenuName(rs.getString("MenuName"));
                menu.setActive(rs.getBoolean("IsActive"));

                menu.setControllerName(
                    rs.getString("ControllerName")
                );

                menu.setActionName(
                    rs.getString("ActionName")
                );

                menu.setLevels(rs.getInt("Levels"));

                int parentID = rs.getInt("ParentID");

                if (rs.wasNull()) {
                    menu.setParentID(null);
                } else {
                    menu.setParentID(parentID);
                }

                menu.setLink(rs.getString("Link"));
                menu.setMenuOrder(rs.getInt("MenuOrder"));
                menu.setPosition(rs.getString("Position"));

                menuList.add(menu);
            }
        }

        return menuList;
    }
}
