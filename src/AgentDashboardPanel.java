import java.awt.BorderLayout;
import java.awt.Button;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.awt.Label;
import java.awt.Panel;
import java.awt.TextArea;
import java.sql.SQLException;
import java.util.List;
import java.util.function.Consumer;

// Flight Agent screen: view customer info, open a customer's bookings
// (to modify them on the customer's behalf) and view the flight schedule.
public class AgentDashboardPanel extends Panel {
    private final CustomerManager customerManager;
    private final FlightDao flights;
    private final java.awt.List customerList = new java.awt.List(6);
    private final TextArea details = new TextArea("", 8, 60, TextArea.SCROLLBARS_VERTICAL_ONLY);
    private final Label status = new Label(" ");
    private final Button viewBookings = new Button("Customer Bookings");
    private List<Customer> listedCustomers = List.of();

    public AgentDashboardPanel(String userName, CustomerManager customerManager, FlightDao flights,
            Consumer<Customer> onViewBookings, Runnable onLogout) {
        this.customerManager = customerManager;
        this.flights = flights;
        setLayout(new BorderLayout(10, 12));
        add(new Label("Flight Agent | " + userName), BorderLayout.NORTH);

        details.setEditable(false);
        Panel center = new Panel(new GridLayout(2, 1, 0, 8));
        center.add(customerList);
        center.add(details);
        add(center, BorderLayout.CENTER);

        Button viewSchedule = new Button("View Schedule");
        Button refresh = new Button("Refresh");
        Button logout = new Button("Logout");

        Panel buttons = new Panel(new FlowLayout(FlowLayout.LEFT));
        buttons.add(viewBookings);
        buttons.add(viewSchedule);
        buttons.add(refresh);
        buttons.add(logout);

        Panel bottom = new Panel(new BorderLayout());
        bottom.add(buttons, BorderLayout.NORTH);
        bottom.add(status, BorderLayout.SOUTH);
        add(bottom, BorderLayout.SOUTH);

        customerList.addItemListener(event -> showCustomerInfo());
        viewBookings.addActionListener(event -> {
            Customer customer = selectedCustomer();
            if (customer != null) {
                onViewBookings.accept(customer);
            }
        });
        viewSchedule.addActionListener(event -> showSchedule());
        refresh.addActionListener(event -> refreshCustomers());
        logout.addActionListener(event -> onLogout.run());

        viewBookings.setEnabled(false);
        refreshCustomers();
    }

    // UC13 Manage Customer Profiles: list every customer
    private void refreshCustomers() {
        customerList.removeAll();
        details.setText("");
        viewBookings.setEnabled(false);
        try {
            listedCustomers = customerManager.listCustomers();
            for (Customer customer : listedCustomers) {
                customerList.add(customer.toString());
            }
            status.setText(listedCustomers.isEmpty() ? "No customers found." : "Select a customer.");
        } catch (SQLException failure) {
            listedCustomers = List.of();
            status.setText("Could not load customers. Select Refresh to try again.");
        }
    }

    private Customer selectedCustomer() {
        int index = customerList.getSelectedIndex();
        return index < 0 ? null : listedCustomers.get(index);
    }

    // UC13: load the selected customer's details from the database
    private void showCustomerInfo() {
        Customer selected = selectedCustomer();
        viewBookings.setEnabled(selected != null);
        if (selected == null) {
            details.setText("");
            return;
        }
        try {
            Customer customer = customerManager.getCustomerDetails(selected.getCustomerId());
            if (customer == null) {
                status.setText("Customer not found.");
                details.setText("");
                viewBookings.setEnabled(false);
                return;
            }
            details.setText("Customer ID: " + customer.getCustomerId()
                    + "\nName: " + customer.getName()
                    + "\nEmail: " + customer.getEmail()
                    + "\nPhone: " + customer.getPhone());
            status.setText(" ");
        } catch (SQLException failure) {
            status.setText("Could not load the customer. Please try again.");
        }
    }

    // UC15 View Flight Details and Schedule: every active flight
    private void showSchedule() {
        int selected = customerList.getSelectedIndex();
        if (selected >= 0) {
            customerList.deselect(selected);
        }
        viewBookings.setEnabled(false);
        try {
            List<Flight> schedule = flights.listActive();
            StringBuilder text = new StringBuilder("Flight Schedule\n");
            for (Flight flight : schedule) {
                text.append('\n').append(flight)
                        .append("  |  ").append(flight.details().airline())
                        .append("  |  CAD ").append(flight.details().price().toPlainString());
            }
            details.setText(schedule.isEmpty() ? "No active flights." : text.toString());
            status.setText(" ");
        } catch (SQLException failure) {
            status.setText("Could not load the schedule. Please try again.");
        }
    }
}
