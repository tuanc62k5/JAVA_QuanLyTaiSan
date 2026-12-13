package context;

import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.util.Properties;

public class DBContext {
    
    public Connection getConnection() throws Exception {
        Class.forName("com.mysql.cj.jdbc.Driver");
        
        Properties config = new Properties();
        Path configPath = Path.of(System.getProperty(
                "quanlytaisan.db.config", ".local/database.properties"));
        if (Files.exists(configPath)) {
            try (Reader reader = Files.newBufferedReader(configPath, StandardCharsets.UTF_8)) {
                config.load(reader);
            }
        }

        String url = setting("DB_URL", config, "db.url",
                "jdbc:mysql://127.0.0.1:3306/quanlytaisan1?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC&characterEncoding=UTF-8");
        String username = setting("DB_USER", config, "db.username", "root");
        String password = setting("DB_PASSWORD", config, "db.password", "");
        
        return DriverManager.getConnection(url, username, password);
    }

    private static String setting(String environmentName, Properties config,
                                  String key, String defaultValue) {
        String value = System.getenv(environmentName);
        return value != null ? value : config.getProperty(key, defaultValue);
    }
}
