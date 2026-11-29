import java.awt.*;
import java.awt.event.*;
import java.sql.SQLException;
import java.time.LocalDate;

public class Main {

    private static Frame frame;
    private static LoginManager loginManager;
    private static PromotionManager promotionManager;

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

        frame = new Frame("Flight Manager");
        frame.setSize(500, 400);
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
                Main::showCustomerDashboard));
    }

    private static void showAdminDashboard() {
        showPanel(new AdminDashboardPanel(
                loginManager.getCurrentUserName(),
                Main::logout));
    }

    private static void showCustomerDashboard() {
        customerDashboard = new CustomerDashboardPanel(
                loginManager.getCurrentUserName(),
                Main::showPromotions,
                Main::logout);

        // Observer pattern: register the dashboard, then let the manager
        // notify it if today is a promotion day (1st of the month).
        promotionManager.addObserver(customerDashboard);
        promotionManager.checkAndNotify(LocalDate.now());

        showPanel(customerDashboard);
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
