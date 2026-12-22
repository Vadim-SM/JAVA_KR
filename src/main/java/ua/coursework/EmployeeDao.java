package ua.coursework;

import java.math.BigDecimal;
import java.sql.*;
import java.util.*;

public class EmployeeDao {
    private final Database db;

    public EmployeeDao(Database db) { this.db = db; }

    /** Пошук за ім'ям, фільтр за зарплатою та підрозділом, сортування. null означає "без обмеження". */
    public List<Employee> find(String name, BigDecimal min, BigDecimal max,
                               Integer departmentId, boolean descending) throws SQLException {
        StringBuilder sql = new StringBuilder("SELECT * FROM employees WHERE full_name ILIKE ?");
        List<Object> params = new ArrayList<>();
        params.add("%" + name.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_") + "%");
        if (min != null) { sql.append(" AND salary >= ?"); params.add(min); }
        if (max != null) { sql.append(" AND salary <= ?"); params.add(max); }
        if (departmentId != null) { sql.append(" AND department_id = ?"); params.add(departmentId); }
        sql.append(" ORDER BY salary ").append(descending ? "DESC" : "ASC").append(", full_name");

        try (Connection c = db.open(); PreparedStatement st = c.prepareStatement(sql.toString())) {
            for (int i = 0; i < params.size(); i++) st.setObject(i + 1, params.get(i));
            try (ResultSet rs = st.executeQuery()) {
                List<Employee> list = new ArrayList<>();
                while (rs.next()) list.add(new Employee(rs.getInt("id"), rs.getString("full_name"),
                        rs.getString("position"), rs.getBigDecimal("salary"), rs.getInt("department_id")));
                return list;
            }
        }
    }

    public void save(Employee e) throws SQLException {
        if (e.id() == 0) {
            db.update("INSERT INTO employees (full_name, position, salary, department_id) VALUES (?, ?, ?, ?)",
                    e.fullName(), e.position(), e.salary(), e.departmentId());
        } else {
            db.update("UPDATE employees SET full_name = ?, position = ?, salary = ?, department_id = ? WHERE id = ?",
                    e.fullName(), e.position(), e.salary(), e.departmentId(), e.id());
        }
    }

    public void delete(int id) throws SQLException {
        db.update("DELETE FROM employees WHERE id = ?", id);
    }

    public void transfer(int id, int departmentId) throws SQLException {
        db.update("UPDATE employees SET department_id = ? WHERE id = ?", departmentId, id);
    }

    public BigDecimal payroll(int departmentId) throws SQLException {
        try (Connection c = db.open(); PreparedStatement st = c.prepareStatement(
                "SELECT COALESCE(SUM(salary), 0) FROM employees WHERE department_id = ?")) {
            st.setInt(1, departmentId);
            try (ResultSet rs = st.executeQuery()) {
                rs.next();
                return rs.getBigDecimal(1);
            }
        }
    }
}
