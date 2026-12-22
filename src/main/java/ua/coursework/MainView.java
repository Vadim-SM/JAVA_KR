package ua.coursework;

import javafx.beans.property.SimpleObjectProperty;
import javafx.geometry.Insets;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.stage.FileChooser;
import java.math.BigDecimal;
import java.sql.SQLException;
import java.util.*;
import java.util.function.Function;

public class MainView extends VBox {
    private final EmployeeDao employees;
    private final DepartmentDao departments;
    private final JsonService json;
    private final TableView<Employee> table = new TableView<>();
    private final TextField name = field("Ім'я"), min = field("Зарплата від"), max = field("Зарплата до");
    private final ComboBox<Department> department = new ComboBox<>();
    private final CheckBox descending = new CheckBox("За спаданням");
    private final Label total = new Label();
    private List<Department> all = new ArrayList<>();

    public MainView(Database db) {
        super(8);
        employees = new EmployeeDao(db);
        departments = new DepartmentDao(db);
        json = new JsonService(db);
        setPadding(new Insets(10));
        column("Працівник", Employee::fullName);
        column("Посада", Employee::position);
        column("Зарплата", Employee::salary);
        column("Підрозділ", e -> all.stream().filter(d -> d.id() == e.departmentId())
                .map(Department::name).findFirst().orElse("?"));
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        VBox.setVgrow(table, Priority.ALWAYS);
        department.setPromptText("Усі підрозділи");

        getChildren().addAll(
            new FlowPane(6, 6, name, min, max, department, descending,
                button("Знайти", this::refresh),
                button("Скинути", () -> {
                    name.clear(); min.clear(); max.clear();
                    department.setValue(null); descending.setSelected(false);
                    refresh();
                })),
            table, total,
            new FlowPane(6, 6,
                button("Додати", () -> edit(null)),
                button("Редагувати", () -> edit(selected())),
                button("Видалити", () -> {
                    Employee e = selected();
                    if (confirm("Видалити працівника " + e.fullName() + "?")) employees.delete(e.id());
                    refresh();
                }),
                button("Перевести", this::transfer),
                button("Експорт JSON", () -> {
                    var file = chooser().showSaveDialog(getScene().getWindow());
                    if (file != null) json.exportTo(file);
                }),
                button("Імпорт JSON", () -> {
                    var file = chooser().showOpenDialog(getScene().getWindow());
                    if (file != null) { json.importFrom(file); refresh(); }
                })),
            new FlowPane(6, 6,
                button("Новий підрозділ", () -> {
                    String n = ask("");
                    if (n != null) { departments.add(n); refresh(); }
                }),
                button("Перейменувати", () -> {
                    Department d = chosen();
                    String n = ask(d.name());
                    if (n != null) { departments.rename(d.id(), n); refresh(); }
                }),
                button("Видалити підрозділ", () -> {
                    Department d = chosen();
                    if (confirm("Видалити підрозділ " + d.name() + "?")) departments.delete(d.id());
                    refresh();
                })));
        run(this::refresh);
    }

    private void refresh() throws Exception {
        Department current = department.getValue();
        all = departments.findAll();
        department.getItems().setAll(all);
        Department d = current == null ? null
                : all.stream().filter(x -> x.id() == current.id()).findFirst().orElse(null);
        department.setValue(d);
        BigDecimal from = money(min.getText()), to = money(max.getText());
        if (from != null && to != null && from.compareTo(to) > 0)
            throw new IllegalArgumentException("Нижня межа більша за верхню");
        table.getItems().setAll(employees.find(name.getText().trim(), from, to,
                d == null ? null : d.id(), descending.isSelected()));
        total.setText(d == null ? "Виберіть підрозділ і натисніть «Знайти», щоб побачити фонд зарплати"
                : "Фонд зарплати підрозділу «" + d.name() + "»: " + employees.payroll(d.id()) + " грн");
    }

    private void edit(Employee old) throws Exception {
        TextField fullName = new TextField(old == null ? "" : old.fullName());
        TextField position = new TextField(old == null ? "" : old.position());
        TextField salary = new TextField(old == null ? "" : old.salary().toPlainString());
        ComboBox<Department> dept = new ComboBox<>();
        dept.getItems().setAll(all);
        all.stream().filter(d -> old != null && d.id() == old.departmentId()).findFirst().ifPresent(dept::setValue);
        GridPane grid = new GridPane();
        grid.setHgap(8); grid.setVgap(8);
        grid.addRow(0, new Label("Ім'я"), fullName);
        grid.addRow(1, new Label("Посада"), position);
        grid.addRow(2, new Label("Зарплата"), salary);
        grid.addRow(3, new Label("Підрозділ"), dept);
        Alert dialog = new Alert(Alert.AlertType.CONFIRMATION);
        dialog.setHeaderText(old == null ? "Новий працівник" : "Редагування");
        dialog.getDialogPane().setContent(grid);
        // Якщо дані некоректні, вікно не закривається
        dialog.getDialogPane().lookupButton(ButtonType.OK).addEventFilter(javafx.event.ActionEvent.ACTION, ev -> {
            boolean saved = run(() -> {
                if (dept.getValue() == null) throw new IllegalArgumentException("Виберіть підрозділ");
                employees.save(new Employee(old == null ? 0 : old.id(), fullName.getText().trim(),
                        position.getText().trim(), money(salary.getText()), dept.getValue().id()));
            });
            if (!saved) ev.consume();
        });
        dialog.showAndWait();
        refresh();
    }

    private void transfer() throws Exception {
        Employee e = selected();
        List<Department> others = all.stream().filter(d -> d.id() != e.departmentId()).toList();
        if (others.isEmpty()) throw new IllegalArgumentException("Немає іншого підрозділу");
        ChoiceDialog<Department> dialog = new ChoiceDialog<>(others.get(0), others);
        dialog.setHeaderText("Перевести: " + e.fullName());
        var choice = dialog.showAndWait();
        if (choice.isPresent()) employees.transfer(e.id(), choice.get().id());
        refresh();
    }

    private Employee selected() {
        Employee e = table.getSelectionModel().getSelectedItem();
        if (e == null) throw new IllegalArgumentException("Виберіть працівника в таблиці");
        return e;
    }

    private Department chosen() {
        if (department.getValue() == null) throw new IllegalArgumentException("Виберіть підрозділ у списку");
        return department.getValue();
    }

    private static BigDecimal money(String text) {
        if (text.isBlank()) return null;
        String s = text.trim().replace(',', '.');
        if (!s.matches("\\d{1,10}(\\.\\d{1,2})?"))
            throw new IllegalArgumentException("Зарплата: невід'ємне число, до 2 знаків після коми");
        return new BigDecimal(s);
    }

    private static String ask(String initial) {
        TextInputDialog dialog = new TextInputDialog(initial);
        dialog.setHeaderText("Назва підрозділу");
        String value = dialog.showAndWait().orElse(null);
        if (value == null) return null;
        if (value.isBlank() || value.trim().length() > 100)
            throw new IllegalArgumentException("Назва: від 1 до 100 символів");
        return value.trim();
    }

    private static boolean confirm(String text) {
        return new Alert(Alert.AlertType.CONFIRMATION, text).showAndWait().orElse(null) == ButtonType.OK;
    }

    private static FileChooser chooser() {
        FileChooser chooser = new FileChooser();
        chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("JSON", "*.json"));
        chooser.setInitialFileName("data.json");
        return chooser;
    }

    private void column(String title, Function<Employee, Object> value) {
        TableColumn<Employee, Object> col = new TableColumn<>(title);
        col.setCellValueFactory(c -> new SimpleObjectProperty<>(value.apply(c.getValue())));
        col.setSortable(false); // сортування виконує запит до БД
        table.getColumns().add(col);
    }

    private static TextField field(String prompt) {
        TextField f = new TextField();
        f.setPromptText(prompt);
        return f;
    }

    private static Button button(String text, Action action) {
        Button b = new Button(text);
        b.setOnAction(e -> run(action));
        return b;
    }

    interface Action { void execute() throws Exception; }

    /** Єдина обробка помилок: повертає false і показує повідомлення. */
    static boolean run(Action action) {
        try {
            action.execute();
            return true;
        } catch (Exception ex) {
            String message = ex.getMessage();
            if (ex instanceof SQLException sql) {
                if ("23505".equals(sql.getSQLState())) message = "Такий запис уже існує";
                if ("23503".equals(sql.getSQLState())) message = "Порушено зв'язок: у підрозділі є працівники або підрозділу не існує";
            }
            new Alert(Alert.AlertType.ERROR, message).showAndWait();
            return false;
        }
    }
}
