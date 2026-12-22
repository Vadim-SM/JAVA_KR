package ua.coursework;

import java.sql.*;

public class Database {
    private final String url, user, password;

    public Database(String url, String user, String password) {
        this.url = url;
        this.user = user;
        this.password = password;
    }

    public Connection open() throws SQLException {
        return DriverManager.getConnection(url, user, password);
    }

    /** Виконує INSERT, UPDATE або DELETE з параметрами. */
    public void update(String sql, Object... params) throws SQLException {
        try (Connection c = open()) {
            update(c, sql, params);
        }
    }

    public static void update(Connection c, String sql, Object... params) throws SQLException {
        try (PreparedStatement st = c.prepareStatement(sql)) {
            for (int i = 0; i < params.length; i++) st.setObject(i + 1, params[i]);
            st.executeUpdate();
        }
    }
}
