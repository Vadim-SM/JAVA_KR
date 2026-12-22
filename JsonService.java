package ua.coursework;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.*;
import java.sql.*;
import java.util.List;

public class JsonService {
    public record Data(List<Department> departments, List<Employee> employees) {}

    private final Database db;
    private final ObjectMapper mapper = new ObjectMapper();

    public JsonService(Database db) { this.db = db; }

    public void exportTo(File file) throws IOException, SQLException {
        Data data = new Data(new DepartmentDao(db).findAll(),
                new EmployeeDao(db).find("", null, null, null, false));
        mapper.writerWithDefaultPrettyPrinter().writeValue(file, data);
    }

    /** Додає нові записи й оновлює наявні (за id) в одній транзакції. */
    public void importFrom(File file) throws IOException, SQLException {
        Data data = mapper.readValue(file, Data.class);
        if (data == null || data.departments() == null || data.employees() == null)
            throw new IllegalArgumentException("У файлі мають бути departments та employees");
        try (Connection c = db.open()) {
            c.setAutoCommit(false);
            try {
                for (Department d : data.departments()) {
                    if (d.id() <= 0 || d.name() == null || d.name().isBlank())
                        throw new IllegalArgumentException("Некоректний підрозділ у файлі");
                    Database.update(c, "INSERT INTO departments (id, name) VALUES (?, ?) "
                            + "ON CONFLICT (id) DO UPDATE SET name = EXCLUDED.name", d.id(), d.name());
                }
                for (Employee e : data.employees()) {
                    if (e.id() <= 0) throw new IllegalArgumentException("Некоректний id працівника");
                    Database.update(c, "INSERT INTO employees (id, full_name, position, salary, department_id) "
                            + "VALUES (?, ?, ?, ?, ?) ON CONFLICT (id) DO UPDATE SET full_name = EXCLUDED.full_name, "
                            + "position = EXCLUDED.position, salary = EXCLUDED.salary, "
                            + "department_id = EXCLUDED.department_id",
                            e.id(), e.fullName(), e.position(), e.salary(), e.departmentId());
                }
                // Щоб наступні INSERT не отримали вже зайнятий id
                for (String table : List.of("departments", "employees")) {
                    try (PreparedStatement st = c.prepareStatement("SELECT setval(pg_get_serial_sequence('"
                            + table + "', 'id'), COALESCE(MAX(id), 0) + 1, false) FROM " + table)) {
                        st.execute();
                    }
                }
                c.commit();
            } catch (Exception ex) {
                c.rollback();
                throw ex;
            }
        }
    }
}
