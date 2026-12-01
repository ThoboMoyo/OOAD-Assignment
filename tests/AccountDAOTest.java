
package tests;

import dao.AccountDAO;
import dao.CustomerDAO;
import database.DBConnection;
import model.*;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import java.util.UUID;

public class AccountDAOTest {

    public static void main(String[] args) {

        AccountDAO accountDAO = new AccountDAO();
        CustomerDAO customerDAO = new CustomerDAO();

        String unique = UUID.randomUUID().toString().substring(0, 8);

        String firstName = "Test" + unique;
        String customerAddress = "Test Address " + unique;

        String savingsNumber = "SA" + unique;
        String investmentNumber = "IA" + unique;
        String chequeNumber = "CA" + unique;

        int customerID = -1;

        try {
            System.out.println("=== ACCOUNT DAO TESTS ===");

            // CREATE TEST CUSTOMER
            Customer customer = new Customer(
                firstName, "AccountTest", customerAddress
            );

            customerDAO.insertCustomer(
                customer, "Employed", "Test Company", "Gaborone"
            );

            customerID = findCustomerID(firstName, customerAddress);

            if (customerID == -1) {
                throw new Exception("Could not create test customer.");
            }

            // TEST 1: INSERT ACCOUNTS
            System.out.println("\nTEST 1: INSERT ACCOUNTS");

            SavingsAccount savings = new SavingsAccount(
                savingsNumber, 1000.0, "Test Branch"
            );

            InvestmentAccount investment = new InvestmentAccount(
                investmentNumber, 500.0, "Test Branch"
            );

            ChequeAccount cheque = new ChequeAccount(
                chequeNumber, 2000.0, "Test Branch",
                "Test Company", "Gaborone", "Employed"
            );

            accountDAO.insertAccount(savings, customerID);
            accountDAO.insertAccount(investment, customerID);
            accountDAO.insertAccount(cheque, customerID);

            check(accountExists(savingsNumber),
                "Savings account inserted.");

            check(accountExists(investmentNumber),
                "Investment account inserted.");

            check(accountExists(chequeNumber),
                "Cheque account inserted.");

            // TEST 2: RETRIEVE ACCOUNTS
            System.out.println("\nTEST 2: RETRIEVE ACCOUNTS");

            List<Account> accounts = accountDAO.getAccounts();

            check(containsAccount(accounts, savingsNumber),
                "Savings account retrieved.");

            check(containsAccount(accounts, investmentNumber),
                "Investment account retrieved.");

            check(containsAccount(accounts, chequeNumber),
                "Cheque account retrieved.");

            // TEST 3: DEPOSIT
            System.out.println("\nTEST 3: DEPOSIT");

            accountDAO.depositAndRecord(investmentNumber, 100.0);

            check(getBalance(investmentNumber) == 600.0,
                "Deposit updated account balance.");

            check(transactionExists(investmentNumber, "Deposit", 100.0),
                "Deposit transaction recorded.");

            // TEST 4: WITHDRAWAL
            System.out.println("\nTEST 4: WITHDRAWAL");

            accountDAO.withdrawAndRecord(investmentNumber, 50.0);

            check(getBalance(investmentNumber) == 550.0,
                "Withdrawal updated account balance.");

            check(transactionExists(investmentNumber, "Withdrawal", 50.0),
                "Withdrawal transaction recorded.");

            // TEST 5: INSUFFICIENT FUNDS
            System.out.println("\nTEST 5: INSUFFICIENT FUNDS");

            try {
                accountDAO.withdrawAndRecord(investmentNumber, 1000.0);

                throw new Exception(
                    "Insufficient funds test failed."
                );

            } catch (SQLException e) {
                check(getBalance(investmentNumber) == 550.0,
                    "Insufficient funds withdrawal rejected.");
            }

            // TEST 6: PAY INTEREST
            System.out.println("\nTEST 6: PAY INTEREST");

            accountDAO.payInterestAndRecord(investmentNumber, 25.0);

            check(getBalance(investmentNumber) == 575.0,
                "Interest added to account balance.");

            check(transactionExists(investmentNumber, "Interest", 25.0),
                "Interest transaction recorded.");

            // TEST 7: DELETE ACCOUNTS
            System.out.println("\nTEST 7: DELETE ACCOUNTS");

            accountDAO.deleteAccount(savingsNumber);
            check(!accountExists(savingsNumber),
                "Savings account deleted.");

            // Remove transactions before deleting the remaining account.
            // The Transactions table has a foreign key to Accounts.
            deleteTransactions(investmentNumber);
            deleteTransactions(chequeNumber);

            accountDAO.deleteAccount(investmentNumber);
            check(!accountExists(investmentNumber),
                "Investment account deleted.");

            accountDAO.deleteAccount(chequeNumber);
            check(!accountExists(chequeNumber),
                "Cheque account deleted.");

            System.out.println(
                "\n=== ALL ACCOUNT DAO TESTS PASSED ==="
            );

        } catch (Exception e) {

            System.out.println("\nTEST FAILED: " + e.getMessage());
            e.printStackTrace();

        } finally {

            // Clean up any remaining test records.
            try {
                deleteTransactions(savingsNumber);
                deleteTransactions(investmentNumber);
                deleteTransactions(chequeNumber);

                deleteAccountIfExists(savingsNumber);
                deleteAccountIfExists(investmentNumber);
                deleteAccountIfExists(chequeNumber);

                if (customerID != -1) {
                    deleteCustomer(customerID);
                }

                System.out.println("\nTest data cleanup completed.");

            } catch (SQLException e) {
                System.out.println(
                    "Cleanup error: " + e.getMessage()
                );
            }
        }
    }

    // Checks whether an account exists.
    private static boolean accountExists(String accountNumber)
            throws SQLException {

        String sql =
            "SELECT AccountNumber FROM Accounts WHERE AccountNumber = ?";

        try (Connection connection = DBConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setString(1, accountNumber);

            try (ResultSet result = statement.executeQuery()) {
                return result.next();
            }
        }
    }

    // Checks whether the retrieved account list contains an account.
    private static boolean containsAccount(
            List<Account> accounts, String accountNumber) {

        return accounts.stream().anyMatch(account ->
            account.getAccountNumber().equals(accountNumber)
        );
    }

    // Retrieves the current account balance.
    private static double getBalance(String accountNumber)
            throws SQLException {

        String sql =
            "SELECT Balance FROM Accounts WHERE AccountNumber = ?";

        try (Connection connection = DBConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setString(1, accountNumber);

            try (ResultSet result = statement.executeQuery()) {
                if (result.next()) {
                    return result.getDouble("Balance");
                }
            }
        }

        throw new SQLException("Account not found.");
    }

    // Checks whether a transaction was recorded.
    private static boolean transactionExists(
            String accountNumber, String type, double amount)
            throws SQLException {

        String sql = """
            SELECT TransactionID FROM Transactions
            WHERE AccountNumber = ?
            AND TransactionType = ?
            AND Amount = ?
            """;

        try (Connection connection = DBConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setString(1, accountNumber);
            statement.setString(2, type);
            statement.setDouble(3, amount);

            try (ResultSet result = statement.executeQuery()) {
                return result.next();
            }
        }
    }

    // Finds the temporary customer's ID.
    private static int findCustomerID(
            String firstName, String address) throws SQLException {

        String sql = """
            SELECT CustomerID FROM Customers
            WHERE FirstName = ? AND Address = ?
            """;

        try (Connection connection = DBConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setString(1, firstName);
            statement.setString(2, address);

            try (ResultSet result = statement.executeQuery()) {
                if (result.next()) {
                    return result.getInt("CustomerID");
                }
            }
        }

        return -1;
    }

    // Deletes transactions belonging to a test account.
    private static void deleteTransactions(String accountNumber)
            throws SQLException {

        String sql =
            "DELETE FROM Transactions WHERE AccountNumber = ?";

        try (Connection connection = DBConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setString(1, accountNumber);
            statement.executeUpdate();
        }
    }

    // Deletes an account if it still exists.
    private static void deleteAccountIfExists(String accountNumber)
            throws SQLException {

        if (accountExists(accountNumber)) {
            new AccountDAO().deleteAccount(accountNumber);
        }
    }

    // Deletes the temporary customer.
    private static void deleteCustomer(int customerID)
            throws SQLException {

        String sql = "DELETE FROM Customers WHERE CustomerID = ?";

        try (Connection connection = DBConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, customerID);
            statement.executeUpdate();
        }
    }

    // Displays PASS and stops the test if a condition fails.
    private static void check(boolean condition, String message)
            throws Exception {

        if (!condition) {
            throw new Exception("FAIL: " + message);
        }

        System.out.println("PASS: " + message);
    }
}
