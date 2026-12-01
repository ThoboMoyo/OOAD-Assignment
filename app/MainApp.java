
package app;

import model.*;
import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Stage;

public class MainApp extends Application {

    @Override
    public void start(Stage stage) throws Exception {

        // Loads customer, account and transaction data from the database.
        BankData.initialiseFromDatabase();

        // Loads the login screen from the fxml folder.
        Parent root = FXMLLoader.load(
            getClass().getResource("/fxml/Login.fxml")
        );

        Scene scene = new Scene(root);

        stage.setTitle("Banking System");
        stage.setScene(scene);
        stage.setResizable(false);
        stage.show();
    }

    public static void main(String[] args) {
        launch(args);
    }
}
