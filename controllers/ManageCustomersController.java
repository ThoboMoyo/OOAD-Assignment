package controllers;

import dao.CustomerDAO;
import model.Customer;
import model.CustomerRecord;

import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.GridPane;
import javafx.geometry.Insets;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.stage.Stage;

import java.sql.SQLException;
import java.util.Optional;

public class ManageCustomersController {

    @FXML
    private TableView<CustomerRecord> customersTable;

    @FXML
    private TableColumn<CustomerRecord, String> customerIdColumn;

    @FXML
    private TableColumn<CustomerRecord, String> firstNameColumn;

    @FXML
    private TableColumn<CustomerRecord, String> surnameColumn;

    @FXML
    private TableColumn<CustomerRecord, String> employmentColumn;

    @FXML
    private TableColumn<CustomerRecord, String> companyNameColumn;

    @FXML
    private TableColumn<CustomerRecord, String> addressColumn;

    @FXML
    private TextField searchField;

    private final ObservableList<CustomerRecord> allCustomers =
        FXCollections.observableArrayList();

    @FXML
    public void initialize() {

        // Connect table columns to customer information.
        customerIdColumn.setCellValueFactory(data ->
            new SimpleStringProperty(
                String.valueOf(data.getValue().getCustomerID())
            )
        );

        firstNameColumn.setCellValueFactory(data ->
            new SimpleStringProperty(data.getValue().getFirstName())
        );

        surnameColumn.setCellValueFactory(data ->
            new SimpleStringProperty(data.getValue().getSurname())
        );

        employmentColumn.setCellValueFactory(data ->
            new SimpleStringProperty(data.getValue().getEmploymentStatus())
        );

        companyNameColumn.setCellValueFactory(data ->
            new SimpleStringProperty(
                data.getValue().getCompanyName() == null
                    ? "N/A" : data.getValue().getCompanyName()
            )
        );

        addressColumn.setCellValueFactory(data ->
            new SimpleStringProperty(data.getValue().getAddress())
        );

        // Filter the table whenever the search text changes.
        searchField.textProperty().addListener(
            (observable, oldValue, newValue) -> filterCustomers(newValue)
        );

        loadCustomers();
    }

    // Loads all customers from SQL Server.
    private void loadCustomers() {

        try {
            CustomerDAO customerDAO = new CustomerDAO();

            allCustomers.setAll(
                customerDAO.getAllCustomerRecords()
            );

            filterCustomers(searchField.getText());

        } catch (SQLException e) {

            e.printStackTrace();

            showAlert(
                Alert.AlertType.ERROR,
                "Database Error",
                "Could not load customer records."
            );
        }
    }

    // Searches customers by ID, name or company.
    private void filterCustomers(String searchText) {

        if (searchText == null || searchText.trim().isEmpty()) {
            customersTable.setItems(allCustomers);
            return;
        }

        String search = searchText.toLowerCase().trim();

        ObservableList<CustomerRecord> filtered =
            FXCollections.observableArrayList();

        for (CustomerRecord customer : allCustomers) {

            String id = String.valueOf(customer.getCustomerID());
            String firstName = customer.getFirstName().toLowerCase();
            String surname = customer.getSurname().toLowerCase();

            String company = customer.getCompanyName() == null
                ? "" : customer.getCompanyName().toLowerCase();

            if (id.contains(search)
                    || firstName.contains(search)
                    || surname.contains(search)
                    || company.contains(search)) {

                filtered.add(customer);
            }
        }

        customersTable.setItems(filtered);
    }

    // Opens a form to update the selected customer.
    @FXML
    private void handleUpdateCustomer() {

        CustomerRecord selected = customersTable.getSelectionModel()
            .getSelectedItem();

        if (selected == null) {
            showAlert(
                Alert.AlertType.WARNING,
                "No Customer Selected",
                "Please select a customer to update."
            );
            return;
        }

        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.setTitle("Update Customer");
        dialog.setHeaderText(
            "Update customer ID: " + selected.getCustomerID()
        );

        ButtonType updateButton =
            new ButtonType("Save Changes", ButtonType.OK.getButtonData());

        dialog.getDialogPane().getButtonTypes().addAll(
            updateButton, ButtonType.CANCEL
        );

        TextField firstNameField = new TextField(selected.getFirstName());
        TextField surnameField = new TextField(selected.getSurname());
        TextField addressField = new TextField(selected.getAddress());

        ComboBox<String> employmentBox = new ComboBox<>();
        employmentBox.getItems().addAll("Employed", "Unemployed");
        employmentBox.setValue(selected.getEmploymentStatus());
        employmentBox.setMaxWidth(Double.MAX_VALUE);

        TextField companyNameField = new TextField(
            selected.getCompanyName() == null ? "" : selected.getCompanyName()
        );

        TextField companyAddressField = new TextField(
            selected.getCompanyAddress() == null
                ? "" : selected.getCompanyAddress()
        );

        GridPane grid = new GridPane();
        grid.setHgap(10);
        grid.setVgap(12);
        grid.setPadding(new Insets(20));

        grid.add(new Label("First Name:"), 0, 0);
        grid.add(firstNameField, 1, 0);

        grid.add(new Label("Surname:"), 0, 1);
        grid.add(surnameField, 1, 1);

        grid.add(new Label("Address:"), 0, 2);
        grid.add(addressField, 1, 2);

        grid.add(new Label("Employment:"), 0, 3);
        grid.add(employmentBox, 1, 3);

        grid.add(new Label("Company Name:"), 0, 4);
        grid.add(companyNameField, 1, 4);

        grid.add(new Label("Company Address:"), 0, 5);
        grid.add(companyAddressField, 1, 5);

        dialog.getDialogPane().setContent(grid);

        Optional<ButtonType> result = dialog.showAndWait();

        if (result.isPresent() && result.get() == updateButton) {

            String firstName = firstNameField.getText().trim();
            String surname = surnameField.getText().trim();
            String address = addressField.getText().trim();
            String employment = employmentBox.getValue();
            String companyName = companyNameField.getText().trim();
            String companyAddress = companyAddressField.getText().trim();

            if (firstName.isEmpty() || surname.isEmpty()
                    || address.isEmpty() || employment == null) {

                showAlert(
                    Alert.AlertType.WARNING,
                    "Missing Information",
                    "Please complete all required fields."
                );
                return;
            }

            if (employment.equals("Employed")
                    && (companyName.isEmpty() || companyAddress.isEmpty())) {

                showAlert(
                    Alert.AlertType.WARNING,
                    "Missing Company Details",
                    "Employed customers must provide company details."
                );
                return;
            }

            try {
                Customer customer = new Customer(
                    firstName, surname, address
                );

                CustomerDAO customerDAO = new CustomerDAO();

                customerDAO.updateCustomer(
                    selected.getCustomerID(),
                    customer,
                    employment,
                    companyName.isEmpty() ? null : companyName,
                    companyAddress.isEmpty() ? null : companyAddress
                );

                loadCustomers();

                showAlert(
                    Alert.AlertType.INFORMATION,
                    "Update Successful",
                    "Customer information updated successfully."
                );

            } catch (SQLException e) {

                e.printStackTrace();

                showAlert(
                    Alert.AlertType.ERROR,
                    "Update Failed",
                    "Could not update the customer."
                );
            }
        }
    }

    // Deletes the selected customer after confirmation.
    @FXML
    private void handleDeleteCustomer() {

        CustomerRecord selected = customersTable.getSelectionModel()
            .getSelectedItem();

        if (selected == null) {
            showAlert(
                Alert.AlertType.WARNING,
                "No Customer Selected",
                "Please select a customer to delete."
            );
            return;
        }

        Alert confirmation = new Alert(Alert.AlertType.CONFIRMATION);
        confirmation.setTitle("Delete Customer");
        confirmation.setHeaderText("Confirm customer deletion");
        confirmation.setContentText(
            "Are you sure you want to delete "
            + selected.getFirstName() + " " + selected.getSurname()
            + " (ID: " + selected.getCustomerID() + ")?"
        );

        Optional<ButtonType> result = confirmation.showAndWait();

        if (result.isPresent() && result.get() == ButtonType.OK) {

            try {
                CustomerDAO customerDAO = new CustomerDAO();

                customerDAO.deleteCustomerSafely(
                    selected.getCustomerID()
                );

                loadCustomers();

                showAlert(
                    Alert.AlertType.INFORMATION,
                    "Deletion Successful",
                    "Customer deleted successfully."
                );

            } catch (SQLException e) {

                showAlert(
                    Alert.AlertType.WARNING,
                    "Cannot Delete Customer",
                    "This customer may still have bank accounts, "
                    + "or the customer record could not be found. "
                    + "Remove their accounts first if deletion is required."
                );
            }
        }
    }

    @FXML
    private void handleRefresh() {
        searchField.clear();
        loadCustomers();
    }

    @FXML
    private void handleDashboard() {
        openScreen("/fxml/Dashboard.fxml", "Thobo's Bank - Dashboard");
    }

    @FXML
    private void handleAccounts() {
        openScreen("/fxml/Accounts.fxml", "Thobo's Bank - Accounts");
    }

    // Handles navigation between screens.
    private void openScreen(String path, String title) {

        try {
            Parent root = FXMLLoader.load(
                getClass().getResource(path)
            );

            Stage stage = (Stage) customersTable.getScene().getWindow();

            stage.setScene(new Scene(root));
            stage.setTitle(title);

        } catch (Exception e) {

            e.printStackTrace();

            showAlert(
                Alert.AlertType.ERROR,
                "Navigation Error",
                "Could not open the requested screen."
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
