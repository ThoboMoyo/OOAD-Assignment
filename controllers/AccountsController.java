package controllers;

import dao.AccountDAO;
import dao.CustomerDAO;
import model.*;

import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.Alert;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.stage.Stage;

import javafx.scene.control.Dialog;
import javafx.scene.control.ButtonType;
import javafx.scene.control.TextField;
import javafx.scene.control.ComboBox;
import javafx.scene.layout.GridPane;
import javafx.geometry.Insets;

import java.util.Optional;
import java.sql.SQLException;

public class AccountsController {

    @FXML
    private TableView<Account> accountsTable;

    @FXML
    public void initialize() {

        TableColumn<Account, String> numberColumn =
            new TableColumn<>("Account Number");

        numberColumn.setCellValueFactory(data ->
            new SimpleStringProperty(data.getValue().getAccountNumber())
        );

        TableColumn<Account, String> typeColumn =
            new TableColumn<>("Account Type");

        typeColumn.setCellValueFactory(data -> {

            Account account = data.getValue();
            String type;

            if (account instanceof SavingsAccount) {
                type = "Savings Account";
            } else if (account instanceof InvestmentAccount) {
                type = "Investment Account";
            } else {
                type = "Cheque Account";
            }

            return new SimpleStringProperty(type);
        });

        TableColumn<Account, String> branchColumn =
            new TableColumn<>("Branch");

        branchColumn.setCellValueFactory(data ->
            new SimpleStringProperty(data.getValue().getBranch())
        );

        TableColumn<Account, String> balanceColumn =
            new TableColumn<>("Balance (BWP)");

        balanceColumn.setCellValueFactory(data ->
            new SimpleStringProperty(
                String.format("%.2f", data.getValue().getBalance())
            )
        );

        numberColumn.setPrefWidth(130);
        typeColumn.setPrefWidth(140);
        branchColumn.setPrefWidth(120);
        balanceColumn.setPrefWidth(150);

        accountsTable.getColumns().setAll(
            numberColumn, typeColumn, branchColumn, balanceColumn
        );

        // Load the latest accounts directly from SQL Server.
        loadAccounts();
    }

    private void loadAccounts() {

        try {
            AccountDAO accountDAO = new AccountDAO();

            accountsTable.setItems(
                FXCollections.observableArrayList(
                    accountDAO.getAccounts()
                )
            );

        } catch (SQLException e) {

            e.printStackTrace();

            Alert alert = new Alert(Alert.AlertType.ERROR);
            alert.setTitle("Database Error");
            alert.setHeaderText("Could not load accounts");
            alert.setContentText(
                "Please check your database connection and try again."
            );
            alert.showAndWait();
        }
    }


    @FXML
    private void handleOpenAccount() {

        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.setTitle("Open Bank Account");
        dialog.setHeaderText("Enter the new account details");

        ButtonType openButton =
            new ButtonType("Open Account", ButtonType.OK.getButtonData());

        dialog.getDialogPane().getButtonTypes().addAll(
            openButton, ButtonType.CANCEL
        );

        // Load registered customers from the database.
        ComboBox<CustomerOption> customerBox = new ComboBox<>();
        customerBox.setMaxWidth(Double.MAX_VALUE);

        ComboBox<String> accountTypeBox = new ComboBox<>();
        accountTypeBox.getItems().addAll(
            "Savings", "Investment", "Cheque"
        );
        accountTypeBox.setPromptText("Select account type");
        accountTypeBox.setMaxWidth(Double.MAX_VALUE);

        TextField depositField = new TextField();
        depositField.setPromptText("Opening deposit (BWP)");

        TextField branchField = new TextField();
        branchField.setPromptText("Branch name");

        try {
            CustomerDAO customerDAO = new CustomerDAO();

            customerBox.getItems().setAll(
                customerDAO.getCustomerOptions()
            );

        } catch (SQLException e) {

            e.printStackTrace();

            Alert alert = new Alert(Alert.AlertType.ERROR);
            alert.setTitle("Database Error");
            alert.setHeaderText("Could not load customers");
            alert.setContentText("Please check your database connection.");
            alert.showAndWait();
            return;
        }

        // Arrange the form.
        GridPane grid = new GridPane();
        grid.setHgap(10);
        grid.setVgap(12);
        grid.setPadding(new Insets(20));

        grid.add(new javafx.scene.control.Label("Customer:"), 0, 0);
        grid.add(customerBox, 1, 0);

        grid.add(new javafx.scene.control.Label("Account Type:"), 0, 1);
        grid.add(accountTypeBox, 1, 1);

        grid.add(new javafx.scene.control.Label("Opening Deposit:"), 0, 2);
        grid.add(depositField, 1, 2);

        grid.add(new javafx.scene.control.Label("Branch:"), 0, 3);
        grid.add(branchField, 1, 3);

        dialog.getDialogPane().setContent(grid);

        Optional<ButtonType> result = dialog.showAndWait();

        if (result.isPresent() && result.get() == openButton) {

            CustomerOption selectedCustomer = customerBox.getValue();
            String accountType = accountTypeBox.getValue();
            String branch = branchField.getText().trim();

            if (selectedCustomer == null || accountType == null
                    || branch.isEmpty() || depositField.getText().trim().isEmpty()) {

                showAccountAlert(
                    Alert.AlertType.WARNING,
                    "Missing Information",
                    "Please complete all fields."
                );
                return;
            }

            double openingDeposit;

            try {
                openingDeposit = Double.parseDouble(
                    depositField.getText().trim()
                );

            } catch (NumberFormatException e) {

                showAccountAlert(
                    Alert.AlertType.WARNING,
                    "Invalid Deposit",
                    "Please enter a valid deposit amount."
                );
                return;
            }

            if (!Double.isFinite(openingDeposit) || openingDeposit <= 0) {

                showAccountAlert(
                    Alert.AlertType.WARNING,
                    "Invalid Deposit",
                    "The opening deposit must be greater than zero."
                );
                return;
            }

            // Investment accounts require at least BWP500.
            if (accountType.equals("Investment") && openingDeposit < 500) {

                showAccountAlert(
                    Alert.AlertType.WARNING,
                    "Minimum Deposit",
                    "Investment accounts require a minimum opening deposit of BWP500."
                );
                return;
            }

            // Cheque accounts are only available to employed customers.
            if (accountType.equals("Cheque")
                    && !selectedCustomer.getEmploymentStatus()
                        .equalsIgnoreCase("Employed")) {

                showAccountAlert(
                    Alert.AlertType.WARNING,
                    "Account Not Allowed",
                    "Only employed customers can open Cheque Accounts."
                );
                return;
            }

            try {

                AccountDAO accountDAO = new AccountDAO();

                // Generate a unique account number.
                String prefix;

                switch (accountType) {
                    case "Savings":
                        prefix = "SA";
                        break;
                    case "Investment":
                        prefix = "IA";
                        break;
                    default:
                        prefix = "CA";
                        break;
                }

                String accountNumber;

                do {
                    String randomPart = java.util.UUID.randomUUID()
                        .toString()
                        .replace("-", "")
                        .substring(0, 8)
                        .toUpperCase();

                    accountNumber = prefix + randomPart;

                } while (accountDAO.accountExists(accountNumber));

                // Create the appropriate account object.
                Account account;

                switch (accountType) {

                    case "Savings":
                        account = new SavingsAccount(
                            accountNumber, openingDeposit, branch
                        );
                        break;

                    case "Investment":
                        account = new InvestmentAccount(
                            accountNumber, openingDeposit, branch
                        );
                        break;

                    default:
                        account = new ChequeAccount(
                            accountNumber,
                            openingDeposit,
                            branch,
                            "Not provided",
                            "Not provided",
                            selectedCustomer.getEmploymentStatus()
                        );
                        break;
                }

                // Save the account and link it to the selected customer.
                accountDAO.insertAccount(
                    account, selectedCustomer.getCustomerID()
                );

                loadAccounts();

                showAccountAlert(
                    Alert.AlertType.INFORMATION,
                    "Account Created",
                    "Account opened successfully!\n\n"
                        + "Account Number: " + accountNumber
                        + "\nAccount Type: " + accountType
                        + "\nOpening Balance: BWP "
                        + String.format("%.2f", openingDeposit)
                );

            } catch (SQLException e) {

                e.printStackTrace();

                showAccountAlert(
                    Alert.AlertType.ERROR,
                    "Database Error",
                    "Could not open the account. Please check the database."
                );
            }
        }
    }

    // Reusable alert method.
    private void showAccountAlert(
            Alert.AlertType type, String title, String message) {

        Alert alert = new Alert(type);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }

    @FXML
    private void handleRegisterCustomer() {

        // Create the registration form.
        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.setTitle("Register Customer");
        dialog.setHeaderText("Enter the new customer's details");

        ButtonType registerButton =
            new ButtonType("Register", ButtonType.OK.getButtonData());

        dialog.getDialogPane().getButtonTypes().addAll(
            registerButton, ButtonType.CANCEL
        );

        // Form fields.
        TextField firstNameField = new TextField();
        firstNameField.setPromptText("First name");

        TextField surnameField = new TextField();
        surnameField.setPromptText("Surname");

        TextField addressField = new TextField();
        addressField.setPromptText("Residential address");

        TextField companyNameField = new TextField();
        companyNameField.setPromptText("Company name");

        TextField companyAddressField = new TextField();
        companyAddressField.setPromptText("Company address");

        ComboBox<String> employmentBox = new ComboBox<>();
        employmentBox.getItems().addAll("Employed", "Unemployed");
        employmentBox.setPromptText("Select employment status");
        employmentBox.setMaxWidth(Double.MAX_VALUE);

        // Arrange the fields in a grid.
        GridPane grid = new GridPane();
        grid.setHgap(10);
        grid.setVgap(12);
        grid.setPadding(new Insets(20));

        grid.add(new javafx.scene.control.Label("First Name:"), 0, 0);
        grid.add(firstNameField, 1, 0);

        grid.add(new javafx.scene.control.Label("Surname:"), 0, 1);
        grid.add(surnameField, 1, 1);

        grid.add(new javafx.scene.control.Label("Address:"), 0, 2);
        grid.add(addressField, 1, 2);

        grid.add(new javafx.scene.control.Label("Employment:"), 0, 3);
        grid.add(employmentBox, 1, 3);

        grid.add(new javafx.scene.control.Label("Company Name:"), 0, 4);
        grid.add(companyNameField, 1, 4);

        grid.add(new javafx.scene.control.Label("Company Address:"), 0, 5);
        grid.add(companyAddressField, 1, 5);

        dialog.getDialogPane().setContent(grid);

        // Display the form.
        Optional<ButtonType> result = dialog.showAndWait();

        if (result.isPresent() && result.get() == registerButton) {

            String firstName = firstNameField.getText().trim();
            String surname = surnameField.getText().trim();
            String address = addressField.getText().trim();
            String employmentStatus = employmentBox.getValue();
            String companyName = companyNameField.getText().trim();
            String companyAddress = companyAddressField.getText().trim();

            // Check that all required fields are completed.
            if (firstName.isEmpty() || surname.isEmpty()
                || address.isEmpty() || employmentStatus == null
                || (employmentStatus.equals("Employed")
                && (companyName.isEmpty() || companyAddress.isEmpty()))) {

            Alert alert = new Alert(Alert.AlertType.WARNING);
            alert.setTitle("Missing Information");
            alert.setHeaderText("Registration incomplete");
            alert.setContentText(
                "Please complete all required fields. Employed customers must provide company details."
            );
            alert.showAndWait();
            return;
        }

            try {
                Customer customer = new Customer(
                    firstName, surname, address
                );

                CustomerDAO customerDAO = new CustomerDAO();

                // Company details are not collected in this form.
                customerDAO.insertCustomer(
                    customer,
                    employmentStatus,
                    companyName.isEmpty() ? null : companyName,
                    companyAddress.isEmpty() ? null : companyAddress
                );

                Alert alert = new Alert(Alert.AlertType.INFORMATION);
                alert.setTitle("Registration Successful");
                alert.setHeaderText("Customer registered");
                alert.setContentText(
                    firstName + " " + surname + " was registered successfully."
                );
                alert.showAndWait();

            } catch (SQLException e) {

                e.printStackTrace();

                Alert alert = new Alert(Alert.AlertType.ERROR);
                alert.setTitle("Database Error");
                alert.setHeaderText("Could not register customer");
                alert.setContentText(
                    "Please check the database connection and try again."
                );
                alert.showAndWait();
            }
        }
    }


    @FXML
    private void handleDashboard() {

        try {
            // Loads the dashboard from the fxml folder.
            Parent root = FXMLLoader.load(
                getClass().getResource("/fxml/Dashboard.fxml")
            );

            Stage stage = (Stage) accountsTable.getScene().getWindow();

            stage.setScene(new Scene(root));
            stage.setTitle("Thobo's Bank - Dashboard");

        } catch (Exception e) {
            e.printStackTrace();

            Alert alert = new Alert(Alert.AlertType.ERROR);
            alert.setContentText("Could not open the dashboard.");
            alert.showAndWait();
        }
    }

    @FXML
    private void handleManageCustomers() {

        try {
            Parent root = FXMLLoader.load(
                getClass().getResource("/fxml/ManageCustomers.fxml")
            );

            Stage stage = (Stage) accountsTable.getScene().getWindow();

            stage.setScene(new Scene(root));
            stage.setTitle("Thobo's Bank - Manage Customers");

        } catch (Exception e) {

            e.printStackTrace();

            Alert alert = new Alert(Alert.AlertType.ERROR);
            alert.setTitle("Navigation Error");
            alert.setHeaderText("Could not open customer management");
            alert.setContentText("Please check the FXML file and try again.");
            alert.showAndWait();
        }
    }
}
