
package controllers;

import app.BankData;
import dao.*;
import model.*;

import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.ChoiceDialog;
import javafx.scene.control.Label;
import javafx.scene.control.TableView;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TextInputDialog;
import javafx.collections.FXCollections;
import javafx.beans.property.SimpleStringProperty;
import javafx.stage.Stage;

import java.util.Optional;
import java.sql.SQLException;

// Controls the dashboard and handles banking operations.
public class DashboardController {

    // Connects Java variables to elements in Dashboard.fxml.
    @FXML
    private Label totalBalanceLabel;

    @FXML
    private Label savingsCountLabel;

    @FXML
    private Label investmentCountLabel;

    @FXML
    private TableView<Transaction> transactionTable;

    // Runs automatically when the dashboard is loaded.
    @FXML
    public void initialize() {
        setupTransactionTable();
        refreshDashboard();
        refreshTransactions();
    }

    // Creates and configures the transaction table columns.
    private void setupTransactionTable() {

        TableColumn<Transaction, String> idColumn =
            new TableColumn<>("Transaction ID");

        // Retrieves the transaction ID for each row.
        idColumn.setCellValueFactory(data ->
            new SimpleStringProperty(
                String.valueOf(data.getValue().getTransactionID())
            )
        );

        TableColumn<Transaction, String> accountColumn =
            new TableColumn<>("Account");

        // Retrieves the account number.
        accountColumn.setCellValueFactory(data ->
            new SimpleStringProperty(
                data.getValue().getAccountNumber()
            )
        );

        TableColumn<Transaction, String> typeColumn =
            new TableColumn<>("Type");

        // Retrieves the transaction type.
        typeColumn.setCellValueFactory(data ->
            new SimpleStringProperty(
                data.getValue().getTransactionType()
            )
        );

        TableColumn<Transaction, String> amountColumn =
            new TableColumn<>("Amount");

        // Displays the transaction amount in BWP currency format.
        amountColumn.setCellValueFactory(data ->
            new SimpleStringProperty(
                String.format("BWP %.2f", data.getValue().getAmount())
            )
        );

        // Sets the width of each column.
        idColumn.setPrefWidth(120);
        accountColumn.setPrefWidth(120);
        typeColumn.setPrefWidth(120);
        amountColumn.setPrefWidth(140);

        // Adds all columns to the transaction table.
        transactionTable.getColumns().setAll(
            idColumn, accountColumn, typeColumn, amountColumn
        );
    }

    // Calculates and updates the dashboard information.
    private void refreshDashboard() {

        double totalBalance = 0;
        int savingsCount = 0;
        int investmentCount = 0;

        // Loops through all accounts belonging to the customer.
        for (Account account : BankData.customer.getAccount()) {

            totalBalance += account.getBalance();

            // Counts savings accounts.
            if (account instanceof SavingsAccount) {
                savingsCount++;
            }

            // Counts investment accounts.
            if (account instanceof InvestmentAccount) {
                investmentCount++;
            }
        }

        // Updates the dashboard labels.
        totalBalanceLabel.setText(
            String.format("BWP %.2f", totalBalance)
        );

        savingsCountLabel.setText(String.valueOf(savingsCount));
        investmentCountLabel.setText(String.valueOf(investmentCount));
    }

    // Refreshes the transaction table using the stored transaction list.
    private void refreshTransactions() {

        transactionTable.setItems(
            FXCollections.observableArrayList(BankData.transactions)
        );
    }

    // Handles deposits when the user selects the deposit option.
    @FXML
    private void handleDeposit() {

        // Allows the user to choose which account to deposit into.
        ChoiceDialog<String> accountDialog = new ChoiceDialog<>(
            "Savings - SA123",
            "Savings - SA123",
            "Investment - IA123",
            "Cheque - CA123"
        );

        accountDialog.setTitle("Make a Deposit");
        accountDialog.setHeaderText("Select an Account");
        accountDialog.setContentText("Choose account:");

        Optional<String> selectedAccount = accountDialog.showAndWait();

        // Stops if the user cancels the dialog.
        if (selectedAccount.isEmpty()) {
            return;
        }

        // Asks the user to enter the deposit amount.
        TextInputDialog amountDialog = new TextInputDialog();

        amountDialog.setTitle("Make a Deposit");
        amountDialog.setHeaderText("Enter Deposit Amount");
        amountDialog.setContentText("Amount (BWP):");

        Optional<String> enteredAmount = amountDialog.showAndWait();

        if (enteredAmount.isEmpty()) {
            return;
        }

        try {

            // Converts the entered amount from String to double.
            double amount = Double.parseDouble(enteredAmount.get());

            // Checks that the amount is a valid positive number.
            if (!Double.isFinite(amount) || amount <= 0) {
                showAlert("Invalid Amount",
                    "Please enter a valid amount greater than zero.");
                return;
            }

            Account account = null;

            // Identifies the account selected by the user.
            switch (selectedAccount.get()) {

                case "Savings - SA123":
                    account = BankData.savings;
                    break;

                case "Investment - IA123":
                    account = BankData.investment;
                    break;

                case "Cheque - CA123":
                    account = BankData.cheque;
                    break;
            }

            if (account != null) {

                // Saves the deposit and transaction to SQL Server.
                AccountDAO accountDAO = new AccountDAO();

                accountDAO.depositAndRecord(
                    account.getAccountNumber(),
                    amount
                );

                // Updates the account balance in memory after database success.
                account.deposit(amount);

                // Reloads transaction history from SQL Server.
                TransactionDAO transactionDAO = new TransactionDAO();

                BankData.transactions = transactionDAO.getTransactions();

                // Updates the dashboard and transaction table.
                refreshDashboard();
                refreshTransactions();

                showAlert("Deposit Successful",
                    String.format(
                        "BWP %.2f deposited successfully into %s.",
                        amount, selectedAccount.get()
                    )
                );
            }

        } catch (NumberFormatException e) {

            // Handles amounts that cannot be converted into numbers.
            showAlert("Invalid Input",
                "Please enter a valid numerical amount.");

        } catch (SQLException e) {

            // Handles database errors.
            e.printStackTrace();

            showAlert("Database Error",
                "The deposit could not be saved. Please try again.");
        }
    }

    // Handles withdrawals from eligible accounts.
    @FXML
    private void handleWithdrawal() {

        ChoiceDialog<String> accountDialog = new ChoiceDialog<>(
            "Investment - IA123",
            "Savings - SA123",
            "Investment - IA123",
            "Cheque - CA123"
        );

        accountDialog.setTitle("Make a Withdrawal");
        accountDialog.setHeaderText("Select an Account");
        accountDialog.setContentText("Choose account:");

        Optional<String> selectedAccount = accountDialog.showAndWait();

        if (selectedAccount.isEmpty()) {
            return;
        }

        // Prevents withdrawals from savings accounts.
        if (selectedAccount.get().equals("Savings - SA123")) {
            showAlert("Withdrawal Not Allowed",
                "Withdrawals are not allowed on savings accounts.");
            return;
        }

        // Requests the withdrawal amount.
        TextInputDialog amountDialog = new TextInputDialog();

        amountDialog.setTitle("Make a Withdrawal");
        amountDialog.setHeaderText("Enter Withdrawal Amount");
        amountDialog.setContentText("Amount (BWP):");

        Optional<String> enteredAmount = amountDialog.showAndWait();

        if (enteredAmount.isEmpty()) {
            return;
        }

        try {

            double amount = Double.parseDouble(enteredAmount.get());

            // Validates the withdrawal amount.
            if (!Double.isFinite(amount) || amount <= 0) {
                showAlert("Invalid Amount",
                    "Please enter a valid amount greater than zero.");
                return;
            }

            Account account = null;

            // Identifies the selected account.
            switch (selectedAccount.get()) {

                case "Investment - IA123":
                    account = BankData.investment;
                    break;

                case "Cheque - CA123":
                    account = BankData.cheque;
                    break;
            }

            if (account == null) {
                return;
            }

            // Checks whether the account has enough money.
            if (amount > account.getBalance()) {
                showAlert("Insufficient Funds",
                    "You do not have enough money in this account.");
                return;
            }

            // Saves the withdrawal and updates the database balance.
            AccountDAO accountDAO = new AccountDAO();
            accountDAO.withdrawAndRecord(
                account.getAccountNumber(), amount
            );

            // Updates the account balance in memory.
            account.withdraw(amount);

            // Reloads transactions from SQL Server.
            TransactionDAO transactionDAO = new TransactionDAO();

            BankData.transactions.clear();
            BankData.transactions.addAll(
                transactionDAO.getTransactions()
            );

            // Refreshes the dashboard.
            refreshDashboard();
            refreshTransactions();

            showAlert("Withdrawal Successful",
                String.format(
                    "BWP %.2f withdrawn successfully from %s.",
                    amount, selectedAccount.get()
                )
            );

        } catch (NumberFormatException e) {

            showAlert("Invalid Input",
                "Please enter a valid numerical amount.");

        } catch (SQLException e) {

            e.printStackTrace();

            showAlert("Database Error",
                "The withdrawal could not be saved. Please try again.");
        }
    }

    // Calculates and adds interest to savings and investment accounts.
    @FXML
    private void handlePayInterest() {

        try {
            AccountDAO accountDAO = new AccountDAO();

            // Calculate savings account interest.
            double savingsInterest = BankData.savings.calculateInterest();

            // Save savings interest to the database.
            if (savingsInterest > 0) {
                accountDAO.payInterestAndRecord(
                    BankData.savings.getAccountNumber(),
                    savingsInterest
                );

                // Update the in-memory savings balance.
                BankData.savings.payInterest();
            }

            // Calculate investment account interest.
            double investmentInterest = BankData.investment.calculateInterest();

            // Save investment interest to the database.
            if (investmentInterest > 0) {
                accountDAO.payInterestAndRecord(
                    BankData.investment.getAccountNumber(),
                    investmentInterest
                );

                // Update the in-memory investment balance.
                BankData.investment.payInterest();
            }

            // Reload transactions from the database.
            BankData.transactions = new TransactionDAO().getTransactions();

            // Refresh dashboard information.
            refreshDashboard();
            refreshTransactions();

            showAlert(
                "Interest Paid",
                String.format(
                    "Savings interest: BWP %.2f\nInvestment interest: BWP %.2f",
                    savingsInterest,
                    investmentInterest
                )
            );

        } catch (SQLException e) {
            showAlert("Database Error", "Could not pay interest: " + e.getMessage());
            e.printStackTrace();
        }
    }

    // Opens the accounts screen.
    @FXML
    private void handleAccounts() {
        navigateTo("Accounts.fxml", "Thobo's Bank - My Accounts");
    }

    // Opens the transactions screen.
    @FXML
    private void handleTransactions() {
        navigateTo("Transactions.fxml", "Thobo's Bank - Transactions");
    }

    // Returns the user to the login screen.
    @FXML
    private void handleLogout() {
        navigateTo("Login.fxml", "Thobo's Bank - Login");
    }

    // Reusable method for switching between application screens.
    private void navigateTo(String fxmlFile, String title) {

        try {

            // Loads the requested FXML screen from the fxml folder.
            Parent root = FXMLLoader.load(
                getClass().getResource("/fxml/" + fxmlFile)
            );

            // Gets the current application window.
            Stage stage = (Stage) transactionTable.getScene().getWindow();

            // Changes the displayed screen and window title.
            stage.setScene(new Scene(root));
            stage.setTitle(title);

        } catch (Exception e) {

            e.printStackTrace();

            showAlert("Navigation Error",
                "Could not open " + fxmlFile);
        }
    }

    // Displays an information dialog to the user.
    private void showAlert(String title, String message) {

        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }
}
