import java.awt.*;
import java.awt.event.*;
import java.sql.SQLException;
import java.time.LocalDate;

public class Main {

    private static Frame frame;
    private static LoginManager loginManager;
    private static PromotionManager promotionManager;
    private static CustomerManager customerManager;

    // The customer dashboard currently registered as a promotion observer
    private static CustomerDashboardPanel customerDashboard;

    public static void main(String[] args) {

        // Initialize DB connection (Singleton)
        DatabaseManager db = DatabaseManager.getInstance();
        try {
            db.initializeConnection();
        } catch (SQLException e) {
            System.err.println("Could not connect to MySQL: " + e.getMessage());
            System.err.println("Make sure MySQL is running and database/FlightManager.sql has been run as root.");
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

                    // Match the current database column sizes.
                    if (name.length() > 30 || email.length() > 30) {
                        throw new IllegalArgumentException(
                                "Name and email must be 30 characters or fewer.");
                    }

                    if (phone.length() > 12) {
                        throw new IllegalArgumentException(
                                "Phone must be 12 characters or fewer.");
                    }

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
        // Replace null with the loaded customer when database loading is ready.
        showPanel(new CustomerPanel(
                customerManager,
                null,
                () -> showPanel(customerDashboard),
                Main::logout));
    }

    private static void showPromotions() {
        showPanel(new PromotionPanel(
                promotionManager,
                () -> showPanel(customerDashboard)));
    }

    private static void logout() {
        if (customerDashboard != null) {
            promotionManager.removeObserver(customerDashboard);
            customerDashboard = null;
        }
        loginManager.logout();
        showLogin();
    }
}
