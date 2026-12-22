package ua.coursework;

import java.sql.*;
import java.util.*;

public class DepartmentDao {
    private final Database db;

    public DepartmentDao(Database db) { this.db = db; }

    public List<Department> findAll() throws SQLException {
        try (Connection c = db.open();
             PreparedStatement st = c.prepareStatement("SELECT id, name FROM departments ORDER BY name");
             ResultSet rs = st.executeQuery()) {
            List<Department> list = new ArrayList<>();
            while (rs.next()) list.add(new Department(rs.getInt("id"), rs.getString("name")));
            return list;
        }
    }

    public void add(String name) throws SQLException {
        db.update("INSERT INTO departments (name) VALUES (?)", name);
    }

    public void rename(int id, String name) throws SQLException {
        db.update("UPDATE departments SET name = ? WHERE id = ?", name, id);
    }

    public void delete(int id) throws SQLException {
        db.update("DELETE FROM departments WHERE id = ?", id);
    }
}
