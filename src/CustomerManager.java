import java.sql.SQLException;
import java.util.List;

public class CustomerManager {
    private final UserDao users = DatabaseManager.getInstance().users();

    public boolean validateCustomerDetails(String name, String email, String phone) {
        if (name == null || name.isBlank() || email == null || phone == null) {
            return false;
        }
        String address = email.trim();
        int at = address.indexOf('@');
        int dot = address.lastIndexOf('.');
        return !address.contains(" ") && at > 0 && at == address.lastIndexOf('@')
                && dot > at + 1 && dot < address.length() - 1;
    }

    public boolean emailExists(String email) throws SQLException {
        return email != null && users.emailExists(email.trim());
    }

    public Customer getCustomerDetails(int customerId) throws SQLException {
        return users.findCustomer(customerId);
    }

    public List<Customer> listCustomers() throws SQLException {
        return users.listCustomers();
    }

    public boolean updateCustomer(int customerId, String name, String email, String phone) throws SQLException {
        if (!validateCustomerDetails(name, email, phone)) {
            throw new IllegalArgumentException("Please enter your name and a valid email.");
        }
        validateFieldLengths(name, email, phone);
        try {
            return users.updateCustomer(customerId, name.trim(), email.trim(), phone.trim());
        } catch (SQLException failure) {
            if (failure.getErrorCode() == 1062) {
                throw new IllegalArgumentException("This email is already registered.", failure);
            }
            throw failure;
        }
    }

    public boolean removeCustomer(int customerId) throws SQLException {
        try {
            return users.deleteCustomer(customerId);
        } catch (SQLException failure) {
            if (failure.getErrorCode() == 1451) {
                throw new IllegalStateException("This profile has booking history and cannot be deleted.", failure);
            }
            throw failure;
        }
    }

    static void validateFieldLengths(String name, String email, String phone) {
        if (name.length() > 30 || email.length() > 255 || phone.length() > 12) {
            throw new IllegalArgumentException("Use up to 30 characters for name, 255 for email, and 12 for phone.");
        }
    }
}
