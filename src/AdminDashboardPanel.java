import java.awt.BorderLayout;
import java.awt.Button;
import java.awt.FlowLayout;
import java.awt.Label;
import java.awt.Panel;
import java.sql.SQLException;
import java.util.List;
import javax.swing.JOptionPane;

public class AdminDashboardPanel extends Panel {
    private final FlightDao flights = DatabaseManager.getInstance().flights();
    private final java.awt.List flightList = new java.awt.List();
    private final Label status = new Label(" ");
    private List<Flight> listedFlights = List.of();

    public AdminDashboardPanel(String userName, Runnable onLogout) {
        setLayout(new BorderLayout(10, 12));
        add(new Label("Flight Management | " + userName), BorderLayout.NORTH);
        add(flightList, BorderLayout.CENTER);

        Button addFlight = new Button("Add Flight");
        Button updateFlight = new Button("Update Flight");
        Button removeFlight = new Button("Remove Flight");
        Button refresh = new Button("Refresh");
        Button logout = new Button("Logout");

        Panel buttons = new Panel(new FlowLayout(FlowLayout.LEFT));
        buttons.add(addFlight);
        buttons.add(updateFlight);
        buttons.add(removeFlight);
        buttons.add(refresh);
        buttons.add(logout);

        Panel bottom = new Panel(new BorderLayout());
        bottom.add(buttons, BorderLayout.NORTH);
        bottom.add(status, BorderLayout.SOUTH);
        add(bottom, BorderLayout.SOUTH);

        addFlight.addActionListener(event -> addFlight());
        updateFlight.addActionListener(event -> updateFlight());
        removeFlight.addActionListener(event -> removeFlight());
        refresh.addActionListener(event -> refreshFlights(" "));
        logout.addActionListener(event -> onLogout.run());
        refreshFlights(" ");
    }

    private void addFlight() {
        new FlightEditorDialog(this, "Add Flight", null, details -> flights.insert(details)).setVisible(true);
        refreshFlights(" ");
    }

    private void updateFlight() {
        Flight flight = selectedFlight();
        if (flight == null) {
            return;
        }

        new FlightEditorDialog(this, "Update Flight", flight.details(), details -> {
            if (!flights.update(flight.key(), details)) {
                throw new IllegalStateException("This flight is no longer active.");
            }
        }).setVisible(true);
        refreshFlights(" ");
    }

    private void removeFlight() {
        Flight flight = selectedFlight();
        if (flight == null) {
            return;
        }
        int choice = JOptionPane.showConfirmDialog(this,
                "Remove " + flight.details().code() + " from flight search?",
                "Remove Flight", JOptionPane.OK_CANCEL_OPTION);
        if (choice != JOptionPane.OK_OPTION) {
            return;
        }

        try {
            boolean removed = flights.archive(flight.key());
            refreshFlights(removed ? "Flight removed from search." : "This flight is no longer active.");
        } catch (IllegalStateException failure) {
            status.setText(failure.getMessage());
        } catch (SQLException failure) {
            status.setText("Could not remove the flight. Please try again.");
        }
    }

    private Flight selectedFlight() {
        int index = flightList.getSelectedIndex();
        if (index < 0) {
            status.setText("Select a flight first.");
            return null;
        }
        return listedFlights.get(index);
    }

    private void refreshFlights(String message) {
        try {
            listedFlights = flights.listActive();
            flightList.removeAll();
            for (Flight flight : listedFlights) {
                flightList.add(flight.toString());
            }
            status.setText(listedFlights.isEmpty() && message.isBlank() ? "No active flights." : message);
        } catch (SQLException failure) {
            status.setText("Could not load flights. Please try again.");
        }
    }
}
