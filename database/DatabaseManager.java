import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;

public final class DatabaseManager {
    private static final DatabaseManager INSTANCE = new DatabaseManager();

    private final String url = setting("FLIGHT_DB_URL", "jdbc:mysql://localhost:3306/FLIGHTMANAGER");
    private final String user = setting("FLIGHT_DB_USER", "user");
    private final String password = setting("FLIGHT_DB_PASSWORD", "password");

    private final UserDao users = new UserDao(this);
    private final FlightDao flights = new FlightDao(this);
    private final BookingDao bookings = new BookingDao(this);
    private final PaymentDao payments = new PaymentDao(this);

    private DatabaseManager() {
    }

    public static DatabaseManager getInstance() {
        return INSTANCE;
    }

    public void initializeConnection() throws SQLException {
        try (Connection connection = openConnection();
                var statement = connection.createStatement()) {
            statement.executeQuery("SELECT B.BookingID FROM BOOKINGS B LIMIT 0").close();
        }
    }

    public UserDao users() {
        return users;
    }

    public FlightDao flights() {
        return flights;
    }

    public BookingDao bookings() {
        return bookings;
    }

    public PaymentDao payments() {
        return payments;
    }

    Connection openConnection() throws SQLException {
        return DriverManager.getConnection(url, user, password);
    }

    @FunctionalInterface
    interface Transaction<T> {
        T run(Connection connection) throws SQLException;
    }

    <T> T inTransaction(Transaction<T> operation) throws SQLException {
        try (Connection connection = openConnection()) {
            connection.setTransactionIsolation(Connection.TRANSACTION_READ_COMMITTED);
            connection.setAutoCommit(false);
            try {
                T result = operation.run(connection);
                connection.commit();
                return result;
            } catch (SQLException | RuntimeException failure) {
                try {
                    connection.rollback();
                } catch (SQLException rollbackFailure) {
                    failure.addSuppressed(rollbackFailure);
                }
                throw failure;
            }
        }
    }

    public String validateLogin(String login, String password) {
        try {
            return users.validateLogin(login, password);
        } catch (SQLException failure) {
            failure.printStackTrace();
            return null;
        }
    }

    public void insertNewUser(String userName, String password, String role, String name,
            String email, String phone, String address) throws SQLException {
        users.insert(userName, password, role, name, email, phone, address);
    }

    public void insertNewUser(String email, String password, String role, String name,
            String phone, String address) throws SQLException {
        insertNewUser(email, password, role, name, email, phone, address);
    }

    public ArrayList<String> selectUserInfo() {
        // Keep the legacy column order without including a password in the listing.
        return userInfo("UserName, NULL AS PassWord, Role, Name, Email, Phone, Address");
    }

    public ArrayList<String> selectPublicUserInfo() {
        return userInfo("UserName, Role");
    }

    public ArrayList<String> selectPrivateUserInfo() {
        return userInfo("PassWord, Name, Email, Phone, Address");
    }

    private ArrayList<String> userInfo(String columns) {
        try {
            return users.readColumns(columns);
        } catch (SQLException failure) {
            failure.printStackTrace();
            return new ArrayList<>();
        }
    }

    public Customer searchUser(String email) {
        try {
            return findUserByEmail(email);
        } catch (SQLException failure) {
            failure.printStackTrace();
            return null;
        }
    }

    public String[] loadUserProfile(String email) throws SQLException {
        Customer customer = findUserByEmail(email);
        return customer == null ? null
                : new String[] {customer.getName(), customer.getEmail(), customer.getPhone()};
    }

    public boolean updateUserProfile(String oldEmail, String name, String email, String phone) throws SQLException {
        Customer customer = findUserByEmail(oldEmail);
        return customer != null && users.updateCustomer(customer.getCustomerId(), name, email, phone);
    }

    public boolean deleteUserProfile(String email) throws SQLException {
        Customer customer = findUserByEmail(email);
        return customer != null && users.deleteCustomer(customer.getCustomerId());
    }

    private Customer findUserByEmail(String email) throws SQLException {
        String sql = "SELECT UserID, Name, Email, Phone FROM USER_INFO WHERE Email = ?";
        try (var connection = openConnection();
                var statement = connection.prepareStatement(sql)) {
            statement.setString(1, email);
            try (var result = statement.executeQuery()) {
                if (!result.next()) {
                    return null;
                }
                String phone = result.getString("Phone");
                return new Customer(result.getInt("UserID"), result.getString("Name"),
                        result.getString("Email"), phone == null ? "" : phone);
            }
        }
    }

    public void editUser(String oldEmail, String userName, String password, String name,
            String email, String phone, String address) {
        try {
            users.updateByEmail(oldEmail, userName, password, name, email, phone, address);
        } catch (SQLException failure) {
            failure.printStackTrace();
        }
    }

    public void deleteUser(String email) {
        try {
            users.deleteByEmail(email);
        } catch (SQLException failure) {
            failure.printStackTrace();
        }
    }

    // Compatibility for callers of the original flat flight listing.
    public ArrayList<String> selectFlightInfo() {
        try {
            return flatFlightInfo(flights.listActive());
        } catch (SQLException failure) {
            failure.printStackTrace();
            return new ArrayList<>();
        }
    }

    public ArrayList<String> searchFlight(String destinationKey, String date) {
        try {
            String keyword = destinationKey == null ? "" : destinationKey.trim().toLowerCase(Locale.ROOT);
            LocalDate departureDate = date == null || date.isBlank() ? null : LocalDate.parse(date.trim());
            LocalDateTime now = LocalDateTime.now();
            List<Flight> matches = flights.listActive().stream()
                    .filter(flight -> flight.details().departure().isAfter(now))
                    .filter(flight -> flight.details().destination().toLowerCase(Locale.ROOT).contains(keyword))
                    .filter(flight -> departureDate == null || flight.details().departureDate().equals(departureDate))
                    .toList();
            return flatFlightInfo(matches);
        } catch (DateTimeParseException failure) {
            return new ArrayList<>();
        } catch (SQLException failure) {
            failure.printStackTrace();
            return new ArrayList<>();
        }
    }

    private static ArrayList<String> flatFlightInfo(List<Flight> flights) {
        ArrayList<String> result = new ArrayList<>();
        for (Flight flight : flights) {
            FlightDetails details = flight.details();
            result.addAll(Arrays.asList(details.code(), details.destination(), details.departureDate().toString(),
                    sqlTime(details.departureTime()), details.duration(), sqlTime(details.arrivalTime()),
                    details.airline(), details.price().toPlainString()));
        }
        return result;
    }

    public void insertNewFlight(String code, String destination, String date, String time,
            String duration, String arrival, String airline, String price) {
        try {
            flights.insertLegacy(new FlightDetails(code, null, destination, LocalDate.parse(date),
                    parseTime(time), duration, parseTime(arrival), airline, new BigDecimal(price), 0));
        } catch (SQLException failure) {
            failure.printStackTrace();
        }
    }

    public void editFlight(String code, String destination, String date, String time,
            String duration, String arrival, String airline, String price) {
        try {
            Flight flight = flights.findByCode(code);
            if (flight != null) {
                FlightDetails old = flight.details();
                flights.updateLegacy(flight.key(), new FlightDetails(code, old.origin(), destination,
                        LocalDate.parse(date), parseTime(time), duration, parseTime(arrival),
                        airline, new BigDecimal(price), old.seatCapacity()));
            }
        } catch (SQLException failure) {
            failure.printStackTrace();
        }
    }

    public void deleteFlight(String code) {
        try {
            Flight flight = flights.findByCode(code);
            if (flight != null) {
                flights.archive(flight.key());
            }
        } catch (SQLException failure) {
            failure.printStackTrace();
        }
    }

    private static LocalTime parseTime(String value) {
        return value == null ? null : LocalTime.parse(value);
    }

    private static String sqlTime(LocalTime value) {
        return value == null ? null : java.sql.Time.valueOf(value).toString();
    }

    private static String setting(String name, String fallback) {
        return System.getenv().getOrDefault(name, fallback);
    }
}
