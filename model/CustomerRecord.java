
package model;

public class CustomerRecord {

    private int customerID;
    private String firstName;
    private String surname;
    private String address;
    private String employmentStatus;
    private String companyName;
    private String companyAddress;

    public CustomerRecord(int customerID, String firstName,
            String surname, String address, String employmentStatus,
            String companyName, String companyAddress) {

        this.customerID = customerID;
        this.firstName = firstName;
        this.surname = surname;
        this.address = address;
        this.employmentStatus = employmentStatus;
        this.companyName = companyName;
        this.companyAddress = companyAddress;
    }

    public int getCustomerID() {
        return customerID;
    }

    public String getFirstName() {
        return firstName;
    }

    public String getSurname() {
        return surname;
    }

    public String getAddress() {
        return address;
    }

    public String getEmploymentStatus() {
        return employmentStatus;
    }

    public String getCompanyName() {
        return companyName;
    }

    public String getCompanyAddress() {
        return companyAddress;
    }
}
