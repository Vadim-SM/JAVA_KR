package ua.coursework;

import javafx.application.Application;
import javafx.geometry.Insets;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;

public class Main extends Application {
    @Override public void start(Stage stage) {
        TextField url = new TextField("jdbc:postgresql://localhost:5432/hr");
        TextField user = new TextField("postgres");
        PasswordField password = new PasswordField();
        Button login = new Button("Увійти");
        login.setDefaultButton(true);
        login.setOnAction(e -> MainView.run(() -> {
            Database db = new Database(url.getText().trim(), user.getText().trim(), password.getText());
            db.open().close(); // перевірка логіна та пароля
            stage.setScene(new Scene(new MainView(db), 850, 550));
            stage.centerOnScreen();
        }));
        VBox box = new VBox(8, new Label("Адреса БД"), url, new Label("Логін"), user,
                new Label("Пароль"), password, login);
        box.setPadding(new Insets(20));
        stage.setTitle("Облік працівників");
        stage.setScene(new Scene(box, 380, 260));
        stage.show();
    }

    public static void main(String[] args) { launch(args); }
}
