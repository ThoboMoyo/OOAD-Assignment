package dao;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import model.Customer;
import database.DBConnection;
import model.CustomerOption;
import model.CustomerRecord;

// Handles database operations for customers.
public class CustomerDAO {

    // CREATE: Inserts a new customer into the database.
    public void insertCustomer(Customer customer, String employmentStatus,
                               String companyName, String companyAddress)
                               throws SQLException {

        String sql = """
            INSERT INTO Customers
            (FirstName, Surname, Address, EmploymentStatus,
             CompanyName, CompanyAddress)
            VALUES (?, ?, ?, ?, ?, ?)
            """;

        // Opens a database connection and prepares the SQL statement.
        try (Connection connection = DBConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setString(1, customer.getFirstname());
            statement.setString(2, customer.getSurname());
            statement.setString(3, customer.getAddress());
            statement.setString(4, employmentStatus);
            statement.setString(5, companyName);
            statement.setString(6, companyAddress);

            statement.executeUpdate();

            System.out.println("Customer saved successfully!");
        }
    }

    // READ: Retrieves and displays all customers in the console.
    public void displayCustomers() throws SQLException {

        String sql = "SELECT * FROM Customers";

        try (Connection connection = DBConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet result = statement.executeQuery()) {

            while (result.next()) {

                System.out.println(
                    "Customer ID: " + result.getInt("CustomerID")
                );

                System.out.println(
                    "Name: " + result.getString("FirstName") + " " +
                    result.getString("Surname")
                );

                System.out.println(
                    "Address: " + result.getString("Address")
                );

                System.out.println("-------------------------");
            }
        }
    }

    // READ: Retrieves customers and returns them as a Java list.
    public List<Customer> getCustomers() throws SQLException {
    List<Customer> customers = new ArrayList<>();

    String sql = "SELECT FirstName, Surname, Address FROM Customers";

    try (Connection connection = DBConnection.getConnection();
         PreparedStatement statement = connection.prepareStatement(sql);
         ResultSet result = statement.executeQuery()) {

        while (result.next()) {
            Customer customer = new Customer(
                result.getString("FirstName"),
                result.getString("Surname"),
                result.getString("Address")
            );

            customers.add(customer);
        }
    }

    return customers;
}

    // UPDATE: Changes an existing customer's details using their ID.
    public void updateCustomer(int customerID, Customer customer,
                            String employmentStatus,
                            String companyName,
                            String companyAddress) throws SQLException {

        String sql = """
            UPDATE Customers
            SET FirstName = ?, Surname = ?, Address = ?,
                EmploymentStatus = ?, CompanyName = ?, CompanyAddress = ?
            WHERE CustomerID = ?
            """;

        try (Connection connection = DBConnection.getConnection();
            PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setString(1, customer.getFirstname());
            statement.setString(2, customer.getSurname());
            statement.setString(3, customer.getAddress());
            statement.setString(4, employmentStatus);
            statement.setString(5, companyName);
            statement.setString(6, companyAddress);
            statement.setInt(7, customerID);

            int rowsUpdated = statement.executeUpdate();

            if (rowsUpdated == 0) {
                throw new SQLException("Customer not found.");
            }

            System.out.println("Customer updated successfully!");
        }
    }


    public List<CustomerOption> getCustomerOptions() throws SQLException {

        List<CustomerOption> customers = new ArrayList<>();

        String sql = "SELECT CustomerID, FirstName, Surname, EmploymentStatus FROM Customers";

        try (Connection connection = DBConnection.getConnection();
            PreparedStatement statement = connection.prepareStatement(sql);
            ResultSet result = statement.executeQuery()) {

            while (result.next()) {

                CustomerOption customer = new CustomerOption(
                    result.getInt("CustomerID"),
                    result.getString("FirstName"),
                    result.getString("Surname"),
                    result.getString("EmploymentStatus")
                );

                customers.add(customer);
            }
        }

        return customers;
}


    // Retrieves complete customer records for the management screen.
    public List<CustomerRecord> getAllCustomerRecords() throws SQLException {

        List<CustomerRecord> customers = new ArrayList<>();

        String sql = """
            SELECT CustomerID, FirstName, Surname, Address,
                EmploymentStatus, CompanyName, CompanyAddress
            FROM Customers
            ORDER BY CustomerID
            """;

        try (Connection connection = DBConnection.getConnection();
            PreparedStatement statement = connection.prepareStatement(sql);
            ResultSet result = statement.executeQuery()) {

            while (result.next()) {

                CustomerRecord customer = new CustomerRecord(
                    result.getInt("CustomerID"),
                    result.getString("FirstName"),
                    result.getString("Surname"),
                    result.getString("Address"),
                    result.getString("EmploymentStatus"),
                    result.getString("CompanyName"),
                    result.getString("CompanyAddress")
                );

                customers.add(customer);
            }
        }

        return customers;
    }


    // DELETE: Removes a customer from the database using their ID.
    public void deleteCustomer(int customerID) throws SQLException {

        String sql = "DELETE FROM Customers WHERE CustomerID = ?";

        try (Connection connection = DBConnection.getConnection();
            PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, customerID);

            int rowsDeleted = statement.executeUpdate();

            if (rowsDeleted == 0) {
                throw new SQLException("Customer not found.");
            }

            System.out.println("Customer deleted successfully!");
        }
    }


    // Deletes a customer only if they have no linked bank accounts.
    public void deleteCustomerSafely(int customerID) throws SQLException {

        String sql = """
            DELETE FROM Customers
            WHERE CustomerID = ?
            AND NOT EXISTS (
                SELECT 1 FROM Accounts
                WHERE Accounts.CustomerID = Customers.CustomerID
            )
            """;

        try (Connection connection = DBConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, customerID);

            int rowsDeleted = statement.executeUpdate();

            if (rowsDeleted == 0) {
                throw new SQLException(
                    "Customer not found or still has bank accounts."
                );
            }
        }
    }

}
