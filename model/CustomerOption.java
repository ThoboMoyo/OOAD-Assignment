
package model;

public class CustomerOption {

    private int customerID;
    private String firstName;
    private String surname;
    private String employmentStatus;

    public CustomerOption(int customerID, String firstName,
                          String surname, String employmentStatus) {

        this.customerID = customerID;
        this.firstName = firstName;
        this.surname = surname;
        this.employmentStatus = employmentStatus;
    }

    public int getCustomerID() {
        return customerID;
    }

    public String getEmploymentStatus() {
        return employmentStatus;
    }

    // Controls how the customer appears in the selection box.
    @Override
    public String toString() {
        return firstName + " " + surname + " (ID: " + customerID + ")";
    }
}
