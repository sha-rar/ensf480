import java.awt.BorderLayout;
import java.awt.Button;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.awt.Label;
import java.awt.Panel;
import java.awt.TextArea;
import java.awt.TextField;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.List;

final class FlightSearchPanel extends Panel {
    @FunctionalInterface
    interface FlightSelection {
        void select(Flight flight) throws SQLException;
    }

    private final FlightDao flights;
    private final TextField origin = new TextField();
    private final TextField destination = new TextField();
    private final TextField date = new TextField();
    private final TextField airline = new TextField();
    private final java.awt.List results = new java.awt.List(6);
    private final TextArea details = new TextArea("", 6, 50, TextArea.SCROLLBARS_VERTICAL_ONLY);
    private final Label status = new Label(" ");
    private final Button selectFlight;
    private final Booking bookingToChange;
    private List<Flight> matches = List.of();

    FlightSearchPanel(FlightDao flights, Booking bookingToChange, FlightSelection onSelect, Runnable onBack) {
        this.flights = flights;
        this.bookingToChange = bookingToChange;
        setLayout(new BorderLayout(10, 12));

        Panel filters = new Panel(new GridLayout(2, 4, 8, 4));
        filters.add(new Label("Origin"));
        filters.add(new Label("Destination"));
        filters.add(new Label("Date (YYYY-MM-DD)"));
        filters.add(new Label("Airline"));
        filters.add(origin);
        filters.add(destination);
        filters.add(date);
        filters.add(airline);

        Panel header = new Panel(new BorderLayout(8, 8));
        header.add(new Label(bookingToChange == null ? "Browse Flights" : "Choose a Replacement Flight"),
                BorderLayout.NORTH);
        header.add(filters, BorderLayout.CENTER);
        Button search = new Button("Search");
        header.add(search, BorderLayout.EAST);
        add(header, BorderLayout.NORTH);

        details.setEditable(false);
        Panel center = new Panel(new GridLayout(2, 1, 0, 8));
        center.add(results);
        center.add(details);
        add(center, BorderLayout.CENTER);

        selectFlight = new Button(bookingToChange == null ? "Book Flight" : "Change Flight");
        Button back = new Button("Back");
        Panel buttons = new Panel(new FlowLayout(FlowLayout.LEFT));
        buttons.add(selectFlight);
        buttons.add(back);
        Panel bottom = new Panel(new BorderLayout());
        bottom.add(buttons, BorderLayout.NORTH);
        bottom.add(status, BorderLayout.SOUTH);
        add(bottom, BorderLayout.SOUTH);

        search.addActionListener(event -> search());
        results.addItemListener(event -> showSelectedFlight());
        selectFlight.addActionListener(event -> {
            Flight flight = selectedFlight();
            if (flight == null || flight.availableSeats() < 1) {
                return;
            }
            try {
                onSelect.select(flight);
            } catch (IllegalArgumentException | IllegalStateException failure) {
                status.setText(failure.getMessage());
            } catch (SQLException failure) {
                status.setText("Could not save your booking. Please try again.");
            }
        });
        back.addActionListener(event -> onBack.run());
        search();
    }

    private void search() {
        results.removeAll();
        matches = List.of();
        showSelectedFlight();
        try {
            String dateText = date.getText().trim();
            LocalDate departure = dateText.isEmpty() ? null : LocalDate.parse(dateText);
            matches = flights.search(origin.getText(), destination.getText(), departure, airline.getText());
            if (bookingToChange != null) {
                matches = matches.stream().filter(flight -> flight.key() != bookingToChange.flightKey()).toList();
            }
            for (Flight flight : matches) {
                results.add(flight + "  |  CAD " + flight.details().price().toPlainString());
            }
            if (matches.isEmpty()) {
                status.setText("No flights match your search.");
            } else if (bookingToChange != null && bookingToChange.status() == Booking.Status.CONFIRMED) {
                status.setText("Choose a flight with the same fare: CAD " + bookingToChange.amountDue().toPlainString() + ".");
            } else {
                status.setText(" ");
            }
        } catch (DateTimeParseException failure) {
            status.setText("Enter the departure date as YYYY-MM-DD.");
        } catch (SQLException failure) {
            status.setText("Could not load flights. Please try again.");
        }
    }

    private Flight selectedFlight() {
        int index = results.getSelectedIndex();
        return index < 0 ? null : matches.get(index);
    }

    private void showSelectedFlight() {
        Flight flight = selectedFlight();
        selectFlight.setEnabled(flight != null && flight.availableSeats() > 0);
        if (flight == null) {
            details.setText("");
            return;
        }
        FlightDetails selected = flight.details();
        String schedule = selected.itinerary() + "\nAirline: " + selected.airline();
        if (selected.arrivalTime() != null) {
            schedule += "\nArrival: " + selected.arrivalTime();
        }
        if (selected.duration() != null) {
            schedule += "\nDuration: " + selected.duration();
        }
        details.setText(schedule + "\nFare: CAD " + selected.price().toPlainString()
                + "\nSeats available: " + flight.availableSeats());
    }
}
