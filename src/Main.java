import java.awt.*;
import java.awt.event.*;
import java.sql.SQLException;
import java.time.LocalDate;
import javax.swing.JOptionPane;

public class Main {

    private static Frame frame;
    private static LoginManager loginManager;
    private static PromotionManager promotionManager;
    private static CustomerManager customerManager;
    private static Customer currentCustomer;

    // The customer dashboard currently registered as a promotion observer
    private static CustomerDashboardPanel customerDashboard;

    public static void main(String[] args) {

        // Initialize DB connection (Singleton)
        DatabaseManager db = DatabaseManager.getInstance();
        try {
            db.initializeConnection();
        } catch (SQLException e) {
            System.err.println("Could not connect to MySQL: " + e.getMessage());
            System.err.println("Start MySQL and apply the database setup instructions in README.md.");
            System.exit(1);
        }

        loginManager = new LoginManager();
        promotionManager = new PromotionManager();
        customerManager = new CustomerManager();

        frame = new Frame("Flight Manager");

        frame.setSize(850, 600);
        frame.setMinimumSize(new Dimension(650, 500));
        frame.setLocationRelativeTo(null);
        frame.setFont(new Font("SansSerif", Font.PLAIN, 14));

        frame.setLayout(new BorderLayout());

        frame.addWindowListener(new WindowAdapter() {
            public void windowClosing(WindowEvent e) {
                frame.dispose();
                System.exit(0);
            }
        });

        showLogin();
        frame.setVisible(true);
    }

    // Replaces whatever is in the frame with the given panel
    private static void showPanel(Component panel) {
        frame.removeAll();
        frame.add(panel, BorderLayout.CENTER);
        frame.revalidate();
        frame.repaint();
    }

    private static void showLogin() {
        showPanel(new LoginPanel(
                loginManager,
                Main::showAdminDashboard,
                Main::showCustomerDashboard,
                Main::showRegistration));
    }

    private static void showRegistration() {
        RegistrationPanel panel = new RegistrationPanel(
                customerManager,
                (name, email, phone, password) -> {

                    CustomerManager.validateFieldLengths(name, email, phone);

                    if (password.length() > 60) {
                        throw new IllegalArgumentException(
                                "Password must be 60 characters or fewer.");
                    }

                    try {
                        DatabaseManager.getInstance().insertNewUser(
                                email,
                                password,
                                "Member",
                                name,
                                email,
                                phone,
                                null);

                    } catch (SQLException exception) {
                        if (exception.getErrorCode() == 1062) {
                            throw new IllegalArgumentException(
                                    "This email is already registered.");
                        }

                        throw exception;
                    }
                },
                Main::showLogin);

        showPanel(panel);
    }

    private static void showAdminDashboard() {
        showPanel(new AdminDashboardPanel(
                loginManager.getCurrentUserName(),
                Main::logout));
    }

    private static void showCustomerDashboard() {
        customerDashboard = new CustomerDashboardPanel(
                loginManager.getCurrentUserName(),
                loginManager.isMember(loginManager.getCurrentRole()),
                () -> showFlightSearch(null),
                () -> showBookings(" "),
                Main::showProfile,
                Main::showPromotions,
                Main::logout);

        // Observer pattern: register the dashboard, then let the manager
        // notify it if today is a promotion day (1st of the month).
        promotionManager.addObserver(customerDashboard);
        promotionManager.checkAndNotify(LocalDate.now());

        showPanel(customerDashboard);
    }

    private static void showProfile() {
        Customer customer;
        try {
            customer = loadCurrentCustomer();
        } catch (SQLException failure) {
            JOptionPane.showMessageDialog(frame, "Could not load your profile. Please try again.");
            return;
        }
        showPanel(new CustomerPanel(
                customerManager,
                customer,
                () -> showPanel(customerDashboard),
                Main::logout));
    }

    private static Customer loadCurrentCustomer() throws SQLException {
        if (currentCustomer == null) {
            currentCustomer = customerManager.getCustomerDetails(loginManager.getCurrentUserId());
        }
        return currentCustomer;
    }

    private static void showFlightSearch(Booking bookingToChange) {
        DatabaseManager database = DatabaseManager.getInstance();
        Runnable back = bookingToChange == null ? () -> showPanel(customerDashboard) : () -> showBookings(" ");
        showPanel(new FlightSearchPanel(database.flights(), bookingToChange, flight -> {
            int customerId = loginManager.getCurrentUserId();
            if (bookingToChange == null) {
                showPayment(database.bookings().createWithFlight(customerId, flight.key()));
            } else {
                database.bookings().changeFlight(bookingToChange.id(), customerId, flight.key());
                showBookings("Flight changed.");
            }
        }, back));
    }

    private static void showBookings(String message) {
        showPanel(new BookingHistoryPanel(DatabaseManager.getInstance().bookings(),
                loginManager.getCurrentUserId(), message,
                Main::showPayment,
                Main::showFlightSearch,
                () -> showPanel(customerDashboard)));
    }

    private static void showPayment(BookingDao.BookingDetails details) {
        try {
            Booking booking = details.booking();
            Customer customer = loadCurrentCustomer();
            if (customer == null) {
                showBookings("Sign in with a customer account to pay for a booking.");
                return;
            }
            BookingPaymentAccess payment = DatabaseManager.getInstance().bookings().paymentAccess(booking);
            showPanel(new PaymentPanel(new PaymentManager(), customer, payment, details.flight(),
                    () -> showBookings("Booking confirmed. Reference: " + booking.id()),
                    () -> showBookings("Your booking is awaiting payment.")));
        } catch (SQLException failure) {
            showBookings("Could not open payment. Select Pay to try again.");
        }
    }

    private static void showPromotions() {
        showPanel(new PromotionPanel(
                promotionManager,
                () -> showPanel(customerDashboard)));
    }

    private static void logout() {
        currentCustomer = null;
        if (customerDashboard != null) {
            promotionManager.removeObserver(customerDashboard);
            customerDashboard = null;
        }
        loginManager.logout();
        showLogin();
    }
}
