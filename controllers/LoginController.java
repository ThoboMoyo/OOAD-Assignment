package controllers;

import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.stage.Stage;

public class LoginController {

    // Administrator demonstration credentials.
    private static final String ADMIN_USERNAME = "admin";
    private static final String ADMIN_PASSWORD = "1234";

    @FXML
    private TextField usernameField;

    @FXML
    private PasswordField passwordField;

    @FXML
    private void handleLogin() {

        String username = usernameField.getText().trim();
        String password = passwordField.getText();

        // Check whether either field is empty.
        if (username.isEmpty() || password.isEmpty()) {

            showAlert(
                Alert.AlertType.WARNING,
                "Missing Information",
                "Please enter your username and password."
            );

            return;
        }

        // Validate administrator credentials.
        if (!username.equals(ADMIN_USERNAME)
                || !password.equals(ADMIN_PASSWORD)) {

            showAlert(
                Alert.AlertType.ERROR,
                "Login Failed",
                "Incorrect username or password. Please try again."
            );

            passwordField.clear();
            return;
        }

        // Login successful: open the dashboard.
        try {

            Parent root = FXMLLoader.load(
                getClass().getResource("/fxml/Dashboard.fxml")
            );

            Stage stage = (Stage) usernameField.getScene().getWindow();

            stage.setScene(new Scene(root));
            stage.setTitle("Thobo's Bank - Dashboard");

        } catch (Exception e) {

            e.printStackTrace();

            showAlert(
                Alert.AlertType.ERROR,
                "Navigation Error",
                "Could not load the dashboard. Please try again."
            );
        }
    }

    // Reusable alert method.
    private void showAlert(
            Alert.AlertType type, String title, String message) {

        Alert alert = new Alert(type);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }
}
