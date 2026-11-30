
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

public class DBConnection {

     // Database connection URL.
    private static final String URL =
        "jdbc:sqlserver://localhost:1433;databaseName=BankingSystem;encrypt=true;trustServerCertificate=true;";

    // SQL Server login credentials.
    private static final String USERNAME = "BankingApp";

    private static final String PASSWORD = "BankApp@2026Secure!";

    // Establishes and returns a connection to the database.
    public static Connection getConnection() throws SQLException {
        return DriverManager.getConnection(URL, USERNAME, PASSWORD);
    }
}
