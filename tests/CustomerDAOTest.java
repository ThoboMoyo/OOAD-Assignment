
package tests;

import dao.CustomerDAO;
import database.DBConnection;
import model.Customer;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import java.util.UUID;

public class CustomerDAOTest {

    public static void main(String[] args) {

        CustomerDAO customerDAO = new CustomerDAO();

        // Unique details prevent interference with existing customers.
        String unique = UUID.randomUUID().toString().substring(0, 8);
        String firstName = "Test" + unique;
        String surname = "Customer";
        String address = "Gaborone Test Address " + unique;

        int customerID = -1;

        try {
            System.out.println("=== CUSTOMER DAO TESTS ===");

            // TEST 1: CREATE
            System.out.println("\nTEST 1: INSERT CUSTOMER");

            Customer customer = new Customer(
                firstName, surname, address
            );

            customerDAO.insertCustomer(
                customer, "Employed", "Test Company", "Gaborone"
            );

            customerID = findCustomerID(firstName, address);

            if (customerID != -1) {
                System.out.println("PASS: Customer inserted successfully.");
            } else {
                throw new Exception("Customer insertion failed.");
            }

            // TEST 2: READ
            System.out.println("\nTEST 2: RETRIEVE CUSTOMERS");

            List<Customer> customers = customerDAO.getCustomers();

            boolean found = customers.stream().anyMatch(c ->
                c.getFirstname().equals(firstName)
                && c.getSurname().equals(surname)
            );

            if (found) {
                System.out.println("PASS: Customer retrieved successfully.");
            } else {
                throw new Exception("Customer was not found.");
            }

            // TEST 3: UPDATE
            System.out.println("\nTEST 3: UPDATE CUSTOMER");

            Customer updatedCustomer = new Customer(
                firstName, "UpdatedSurname", "Updated Gaborone Address"
            );

            customerDAO.updateCustomer(
                customerID,
                updatedCustomer,
                "Employed",
                "Updated Company",
                "Updated Company Address"
            );

            List<Customer> updatedCustomers = customerDAO.getCustomers();

            boolean updated = updatedCustomers.stream().anyMatch(c ->
                c.getFirstname().equals(firstName)
                && c.getSurname().equals("UpdatedSurname")
                && c.getAddress().equals("Updated Gaborone Address")
            );

            if (updated) {
                System.out.println("PASS: Customer updated successfully.");
            } else {
                throw new Exception("Customer update failed.");
            }

            // TEST 4: DELETE
            System.out.println("\nTEST 4: DELETE CUSTOMER");

            customerDAO.deleteCustomer(customerID);

            if (findCustomerID(firstName, address) == -1) {
                System.out.println("PASS: Customer deleted successfully.");
            } else {
                throw new Exception("Customer deletion failed.");
            }

            // TEST 5: VERIFY DELETION
            System.out.println("\nTEST 5: VERIFY DELETION");

            boolean stillExists = customerExists(customerID);

            if (!stillExists) {
                System.out.println("PASS: Deleted customer no longer exists.");
            } else {
                throw new Exception("Deleted customer still exists.");
            }

            System.out.println("\n=== ALL CUSTOMER DAO TESTS PASSED ===");

        } catch (Exception e) {
            System.out.println("\nTEST FAILED: " + e.getMessage());
            e.printStackTrace();

        } finally {

            // Cleanup in case a test fails before deletion.
            if (customerID != -1) {
                try {
                    if (customerExists(customerID)) {
                        customerDAO.deleteCustomer(customerID);
                        System.out.println("\nTest customer cleaned up.");
                    }
                } catch (SQLException e) {
                    System.out.println("Cleanup failed: " + e.getMessage());
                }
            }
        }
    }

    // Finds the test customer's database ID.
    private static int findCustomerID(String firstName, String address)
            throws SQLException {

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

    // Checks whether a customer still exists.
    private static boolean customerExists(int customerID)
            throws SQLException {

        String sql = "SELECT CustomerID FROM Customers WHERE CustomerID = ?";

        try (Connection connection = DBConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, customerID);

            try (ResultSet result = statement.executeQuery()) {
                return result.next();
            }
        }
    }
}
