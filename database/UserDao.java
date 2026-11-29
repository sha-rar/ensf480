import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;

public final class UserDao {
    record AuthenticatedUser(int id, String role) {
    }

    private final DatabaseManager database;

    UserDao(DatabaseManager database) {
        this.database = database;
    }

    public String validateLogin(String login, String password) throws SQLException {
        AuthenticatedUser user = authenticate(login, password);
        return user == null ? null : user.role();
    }

    AuthenticatedUser authenticate(String login, String password) throws SQLException {
        String sql = """
            SELECT UserID, Role FROM USER_INFO
            WHERE (Email = ? OR UserName = ?) AND PassWord = ?
            ORDER BY Email = ? DESC LIMIT 1
            """;
        try (var connection = database.openConnection();
                var statement = connection.prepareStatement(sql)) {
            statement.setString(1, login);
            statement.setString(2, login);
            statement.setString(3, password);
            statement.setString(4, login);
            try (var result = statement.executeQuery()) {
                return result.next() ? new AuthenticatedUser(result.getInt("UserID"), result.getString("Role")) : null;
            }
        }
    }

    public int insert(String userName, String password, String role, String name,
            String email, String phone, String address) throws SQLException {
        String sql = """
            INSERT INTO USER_INFO (UserName, PassWord, Role, Name, Email, Phone, Address)
            VALUES (?, ?, ?, ?, ?, ?, ?)
            """;
        try (var connection = database.openConnection();
                var statement = connection.prepareStatement(sql, PreparedStatement.RETURN_GENERATED_KEYS)) {
            statement.setString(1, userName);
            statement.setString(2, password);
            statement.setString(3, role);
            statement.setString(4, name);
            statement.setString(5, email);
            statement.setString(6, phone);
            statement.setString(7, address);
            statement.executeUpdate();
            try (var keys = statement.getGeneratedKeys()) {
                if (keys.next()) {
                    return keys.getInt(1);
                }
                throw new SQLException("MySQL did not return the new user ID.");
            }
        }
    }

    public Customer findCustomer(int userId) throws SQLException {
        String sql = "SELECT UserID, Name, Email, Phone FROM USER_INFO WHERE UserID = ? AND Role = 'Member'";
        try (var connection = database.openConnection();
                var statement = connection.prepareStatement(sql)) {
            statement.setInt(1, userId);
            try (var result = statement.executeQuery()) {
                return result.next() ? readCustomer(result) : null;
            }
        }
    }

    public boolean emailExists(String email) throws SQLException {
        try (var connection = database.openConnection();
                var statement = connection.prepareStatement("SELECT 1 FROM USER_INFO WHERE Email = ?")) {
            statement.setString(1, email);
            try (var result = statement.executeQuery()) {
                return result.next();
            }
        }
    }

    public boolean updateCustomer(int userId, String name, String email, String phone) throws SQLException {
        String sql = """
            UPDATE USER_INFO
            SET UserName = CASE WHEN UserName = Email THEN ? ELSE UserName END, Name = ?, Email = ?, Phone = ?
            WHERE UserID = ? AND Role = 'Member'
            """;
        try (var connection = database.openConnection();
                var statement = connection.prepareStatement(sql)) {
            statement.setString(1, email);
            statement.setString(2, name);
            statement.setString(3, email);
            statement.setString(4, phone);
            statement.setInt(5, userId);
            return statement.executeUpdate() == 1;
        }
    }

    public boolean deleteCustomer(int userId) throws SQLException {
        try (var connection = database.openConnection();
                var statement = connection.prepareStatement("DELETE FROM USER_INFO WHERE UserID = ? AND Role = 'Member'")) {
            statement.setInt(1, userId);
            return statement.executeUpdate() == 1;
        }
    }

    public ArrayList<Customer> listCustomers() throws SQLException {
        ArrayList<Customer> customers = new ArrayList<>();
        try (var connection = database.openConnection();
                var statement = connection.prepareStatement("""
                    SELECT UserID, Name, Email, Phone FROM USER_INFO WHERE Role = 'Member' ORDER BY UserID
                    """);
                var result = statement.executeQuery()) {
            while (result.next()) {
                customers.add(readCustomer(result));
            }
        }
        return customers;
    }

    void updateByEmail(String oldEmail, String userName, String password, String name,
            String email, String phone, String address) throws SQLException {
        String sql = """
            UPDATE USER_INFO SET UserName = ?, PassWord = ?, Name = ?, Email = ?, Phone = ?, Address = ?
            WHERE Email = ?
            """;
        try (var connection = database.openConnection();
                var statement = connection.prepareStatement(sql)) {
            statement.setString(1, userName);
            statement.setString(2, password);
            statement.setString(3, name);
            statement.setString(4, email);
            statement.setString(5, phone);
            statement.setString(6, address);
            statement.setString(7, oldEmail);
            statement.executeUpdate();
        }
    }

    void deleteByEmail(String email) throws SQLException {
        try (var connection = database.openConnection();
                var statement = connection.prepareStatement("DELETE FROM USER_INFO WHERE Email = ?")) {
            statement.setString(1, email);
            statement.executeUpdate();
        }
    }

    ArrayList<String> readColumns(String columns) throws SQLException {
        ArrayList<String> values = new ArrayList<>();
        try (var connection = database.openConnection();
                var statement = connection.createStatement();
                var result = statement.executeQuery("SELECT " + columns + " FROM USER_INFO")) {
            int count = result.getMetaData().getColumnCount();
            while (result.next()) {
                for (int index = 1; index <= count; index++) {
                    values.add(result.getString(index));
                }
            }
        }
        return values;
    }

    private static Customer readCustomer(ResultSet result) throws SQLException {
        String phone = result.getString("Phone");
        return new Customer(result.getInt("UserID"), result.getString("Name"),
                result.getString("Email"), phone == null ? "" : phone);
    }
}
