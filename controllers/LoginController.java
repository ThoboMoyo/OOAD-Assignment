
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

    @FXML
    private TextField usernameField;

    @FXML
    private PasswordField passwordField;

    @FXML
    private void handleLogin() {

        String username = usernameField.getText();
        String password = passwordField.getText();

        // Checks whether either field is empty.
        if (username.isEmpty() || password.isEmpty()) {

            // Displays a warning if information is missing.
            Alert alert = new Alert(Alert.AlertType.WARNING);
            alert.setTitle("Login Error");
            alert.setHeaderText("Missing Information");
            alert.setContentText("Please enter your username and password.");
            alert.showAndWait();

        } else {

            try {
                // Loads the dashboard from the fxml folder.
                Parent root = FXMLLoader.load(
                    getClass().getResource("/fxml/Dashboard.fxml")
                );

                Stage stage = (Stage) usernameField.getScene().getWindow();

                stage.setScene(new Scene(root));
                stage.setTitle("Thobo's Bank - Dashboard");

            } catch (Exception e) {

                // Prints the error details in the console.
                e.printStackTrace();

                Alert alert = new Alert(Alert.AlertType.ERROR);
                alert.setTitle("Navigation Error");
                alert.setHeaderText("Dashboard Loading Failed");
                alert.setContentText(
                    e.getMessage() + "\n\nCause: " +
                    (e.getCause() == null ? "Unknown" :
                    e.getCause().getMessage())
                );
                alert.showAndWait();
            }
        }
    }
}
