package context;

import java.sql.Connection;
import java.sql.DriverManager;

public class DBContext {
    
    public Connection getConnection() throws Exception {
        Class.forName("com.mysql.cj.jdbc.Driver");
        
        String url = "jdbc:mysql://localhost:3307/quanlytaisan1?useSSL=false&serverTimezone=UTC&characterEncoding=UTF-8";
        String username = "root";
        String password = "";
        
        return DriverManager.getConnection(url, username, password);
    }
}