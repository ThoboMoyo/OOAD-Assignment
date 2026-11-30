import model.Account;
import model.Customer;
import model.Transaction;
import model.SavingsAccount;
import model.InvestmentAccount;
import model.ChequeAccount;
import model.InterestBearing;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class BankData {

    // Stores the main customer.
    public static Customer customer;

    // Stores the customer's different account types
    public static InvestmentAccount investment;
    public static ChequeAccount cheque;
    public static SavingsAccount savings;

    // Stores all transactions.
    public static List<Transaction> transactions = new ArrayList<>();

    // Keeps track of the next transaction ID.
    public static int nextTransactionID = 1;

    // Initialises the application with sample data.
    public static void initialise() {

        customer = new Customer(
            "John", "Doe", "123 Main St"
        );

        investment = new InvestmentAccount(
            "IA123", 1365.0, "Main Branch"
        );

        cheque = new ChequeAccount(
            "CA123", 2200.0, "Main Branch",
            "ABC Company", "Gaborone", "Employed"
        );

        savings = new SavingsAccount(
            "SA123", 1000.0, "Main Branch"
        );

        // Adds the accounts to the customer's account list.
        customer.openAccount(investment);
        customer.openAccount(cheque);
        customer.openAccount(savings);

        transactions.clear();
        nextTransactionID = 1;
    }

    // Loads customers, accounts and transactions from SQL Server.
    public static void initialiseFromDatabase() throws SQLException {

    CustomerDAO customerDAO = new CustomerDAO();
    AccountDAO accountDAO = new AccountDAO();
    TransactionDAO transactionDAO = new TransactionDAO();

    // Load customers from the database
    List<Customer> customers = customerDAO.getCustomers();

    // Stops initialisation if no customers exist.
    if (customers.isEmpty()) {
        throw new SQLException("No customers found in database.");
    }

    customer = customers.get(0);

    // Load accounts and add them to the customer
    List<Account> accounts = accountDAO.getAccounts();

    for (Account account : accounts) {
        customer.openAccount(account);

        // Identifies the account type and stores its reference.
        if (account instanceof SavingsAccount) {
            savings = (SavingsAccount) account;
        } else if (account instanceof InvestmentAccount) {
            investment = (InvestmentAccount) account;
        } else if (account instanceof ChequeAccount) {
            cheque = (ChequeAccount) account;
        }
    }

    // Load transactions history from database
    transactions = transactionDAO.getTransactions();

    // Finds the highest transaction ID and calculates the next ID.
    nextTransactionID = transactions.stream()
        .mapToInt(Transaction::getTransactionID)
        .max()
        .orElse(0) + 1;
}
}
