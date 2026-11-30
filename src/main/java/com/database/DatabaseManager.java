
package com.database;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

public class DatabaseManager {

    private final String driver;
    private final String url;
    private final String username;
    private final String password;

    public DatabaseManager(String driver, String url, String username, String password)
            throws ClassNotFoundException {

        this.driver = driver;
        this.url = url;
        this.username = username;
        this.password = password;

        // Chargement du driver JDBC
        Class.forName(driver);
    }

    // Obtenir une connexion
    public Connection getConnection() throws SQLException {
        return DriverManager.getConnection(url, username, password);
    }

    // Tester la connexion
    public boolean testConnection() {
        try (Connection connection = getConnection()) {
            return connection.isValid(3);
        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }

    // Accesseurs
    public String getUrl() {
        return url;
    }

    public String getUsername() {
        return username;
    }
}
