
package tests;

import dao.CustomerDAO;
import dao.AccountDAO;
import dao.TransactionDAO;
import database.DBConnection;
import model.*;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import java.util.UUID;

public class TransactionDAOTest {

    public static void main(String[] args) {

        CustomerDAO customerDAO = new CustomerDAO();
        AccountDAO accountDAO = new AccountDAO();
        TransactionDAO transactionDAO = new TransactionDAO();

        String unique = UUID.randomUUID().toString().substring(0, 8);

        String firstName = "Test" + unique;
        String address = "Test Address " + unique;
        String accountNumber = "TA" + unique;

        int customerID = -1;
        int transactionID = -1;

        try {
            System.out.println("=== TRANSACTION DAO TESTS ===");

            // CREATE TEMPORARY CUSTOMER
            Customer customer = new Customer(
                firstName, "TransactionTest", address
            );

            customerDAO.insertCustomer(
                customer, "Employed", "Test Company", "Gaborone"
            );

            customerID = findCustomerID(firstName, address);

            if (customerID == -1) {
                throw new Exception("Test customer could not be created.");
            }

            // CREATE TEMPORARY ACCOUNT
            Account account = new InvestmentAccount(
                accountNumber, 1000.0, "Test Branch"
            );

            accountDAO.insertAccount(account, customerID);

            // TEST 1: INSERT TRANSACTION
            System.out.println("\nTEST 1: INSERT TRANSACTION");

            Transaction transaction = new Transaction(
                0,
                "Deposit",
                200.0,
                accountNumber
            );

            transactionDAO.insertTransaction(transaction);

            transactionID = findTransactionID(accountNumber);

            check(transactionID != -1,
                "Transaction inserted successfully.");

            // TEST 2: DISPLAY TRANSACTIONS
            System.out.println("\nTEST 2: DISPLAY TRANSACTIONS");

            transactionDAO.displayTransactions();

            System.out.println("PASS: Transactions displayed successfully.");

            // TEST 3: RETRIEVE TRANSACTIONS
            System.out.println("\nTEST 3: RETRIEVE TRANSACTIONS");

            List<Transaction> transactions =
                transactionDAO.getTransactions();

            boolean found = transactions.stream().anyMatch(t ->
                t.getAccountNumber().equals(accountNumber)
                && t.getTransactionType().equals("Deposit")
                && t.getAmount() == 200.0
            );

            check(found, "Transaction retrieved successfully.");

            // TEST 4: UPDATE TRANSACTION
            System.out.println("\nTEST 4: UPDATE TRANSACTION");

            transactionDAO.updateTransaction(
                transactionID, "Withdrawal", 150.0
            );

            check(transactionMatches(
                transactionID, "Withdrawal", 150.0
            ), "Transaction updated successfully.");

            // TEST 5: DELETE TRANSACTION
            System.out.println("\nTEST 5: DELETE TRANSACTION");

            transactionDAO.deleteTransaction(transactionID);

            check(!transactionExists(transactionID),
                "Transaction deleted successfully.");

            // TEST 6: VERIFY DELETION
            System.out.println("\nTEST 6: VERIFY DELETION");

            List<Transaction> remainingTransactions =
                transactionDAO.getTransactions();

            boolean stillExists = remainingTransactions.stream().anyMatch(t ->
                t.getAccountNumber().equals(accountNumber)
            );

            check(!stillExists,
                "Deleted transaction no longer appears in retrieved records.");

            System.out.println(
                "\n=== ALL TRANSACTION DAO TESTS PASSED ==="
            );

        } catch (Exception e) {

            System.out.println("\nTEST FAILED: " + e.getMessage());
            e.printStackTrace();

        } finally {

            // CLEANUP TEMPORARY TEST DATA
            try {

                if (transactionID != -1 &&
                    transactionExists(transactionID)) {

                    transactionDAO.deleteTransaction(transactionID);
                }

                deleteTransactions(accountNumber);

                if (accountExists(accountNumber)) {
                    accountDAO.deleteAccount(accountNumber);
                }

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

    // Finds the inserted transaction ID.
    private static int findTransactionID(String accountNumber)
            throws SQLException {

        String sql = """
            SELECT TOP 1 TransactionID
            FROM Transactions
            WHERE AccountNumber = ?
            ORDER BY TransactionID DESC
            """;

        try (Connection connection = DBConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setString(1, accountNumber);

            try (ResultSet result = statement.executeQuery()) {
                if (result.next()) {
                    return result.getInt("TransactionID");
                }
            }
        }

        return -1;
    }

    // Checks whether a transaction exists.
    private static boolean transactionExists(int transactionID)
            throws SQLException {

        String sql =
            "SELECT TransactionID FROM Transactions WHERE TransactionID = ?";

        try (Connection connection = DBConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, transactionID);

            try (ResultSet result = statement.executeQuery()) {
                return result.next();
            }
        }
    }

    // Verifies the updated transaction details.
    private static boolean transactionMatches(
            int transactionID, String type, double amount)
            throws SQLException {

        String sql = """
            SELECT TransactionID FROM Transactions
            WHERE TransactionID = ?
            AND TransactionType = ?
            AND Amount = ?
            """;

        try (Connection connection = DBConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, transactionID);
            statement.setString(2, type);
            statement.setDouble(3, amount);

            try (ResultSet result = statement.executeQuery()) {
                return result.next();
            }
        }
    }

    // Checks whether the test account exists.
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

    // Removes any remaining test transactions.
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

    // Deletes the temporary account's transactions and account.
    private static void check(boolean condition, String message)
            throws Exception {

        if (!condition) {
            throw new Exception("FAIL: " + message);
        }

        System.out.println("PASS: " + message);
    }
}
