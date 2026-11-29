import java.awt.BorderLayout;
import java.awt.Button;
import java.awt.Dialog;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.awt.Label;
import java.awt.Panel;
import java.awt.TextField;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.math.BigDecimal;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeParseException;
import javax.swing.SwingUtilities;

final class FlightEditorDialog extends Dialog {
    @FunctionalInterface
    interface SaveFlight {
        void save(FlightDetails details) throws SQLException;
    }

    FlightEditorDialog(Panel parent, String title, FlightDetails existing, SaveFlight save) {
        super(SwingUtilities.getWindowAncestor(parent), title, ModalityType.APPLICATION_MODAL);
        setLayout(new BorderLayout(10, 12));

        Panel fields = new Panel(new GridLayout(0, 2, 10, 6));
        TextField code = field(fields, "Flight code", existing == null ? null : existing.code());
        TextField origin = field(fields, "Origin", existing == null ? null : existing.origin());
        TextField destination = field(fields, "Destination", existing == null ? null : existing.destination());
        TextField date = field(fields, "Departure date (YYYY-MM-DD)", existing == null ? null : existing.departureDate());
        TextField time = field(fields, "Departure time (HH:MM)", existing == null ? null : existing.departureTime());
        TextField duration = field(fields, "Duration (HH:MM:SS, optional)", existing == null ? null : existing.duration());
        TextField arrival = field(fields, "Arrival time (HH:MM, optional)", existing == null ? null : existing.arrivalTime());
        TextField airline = field(fields, "Airline", existing == null ? null : existing.airline());
        TextField price = field(fields, "Price (CAD)", existing == null ? null : existing.price());
        TextField capacity = field(fields, "Seat capacity", existing == null ? null : existing.seatCapacity());
        add(fields, BorderLayout.CENTER);

        Label status = new Label(" ");
        Button saveButton = new Button("Save");
        Button cancel = new Button("Cancel");
        Panel buttons = new Panel(new FlowLayout(FlowLayout.RIGHT));
        buttons.add(cancel);
        buttons.add(saveButton);
        Panel bottom = new Panel(new BorderLayout());
        bottom.add(status, BorderLayout.NORTH);
        bottom.add(buttons, BorderLayout.SOUTH);
        add(bottom, BorderLayout.SOUTH);

        saveButton.addActionListener(event -> {
            try {
                String durationText = duration.getText().trim();
                String arrivalText = arrival.getText().trim();
                FlightDetails details = new FlightDetails(code.getText().trim(), origin.getText().trim(),
                        destination.getText().trim(), LocalDate.parse(date.getText().trim()),
                        LocalTime.parse(time.getText().trim()), durationText.isEmpty() ? null : durationText,
                        arrivalText.isEmpty() ? null : LocalTime.parse(arrivalText), airline.getText().trim(),
                        new BigDecimal(price.getText().trim()), Integer.parseInt(capacity.getText().trim()));
                save.save(details);
                dispose();
            } catch (DateTimeParseException failure) {
                status.setText("Enter the date and times in the formats shown.");
            } catch (NumberFormatException failure) {
                status.setText("Enter a numeric price and a whole-number seat capacity.");
            } catch (IllegalArgumentException | IllegalStateException failure) {
                status.setText(failure.getMessage());
            } catch (SQLException failure) {
                status.setText(failure.getErrorCode() == 1062
                        ? "That flight code is already in use." : "Could not save the flight. Please try again.");
            }
        });
        cancel.addActionListener(event -> dispose());
        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent event) {
                dispose();
            }
        });
        pack();
        setSize(Math.max(getWidth(), 575), getHeight());
        setLocationRelativeTo(parent);
    }

    private static TextField field(Panel parent, String name, Object value) {
        TextField field = new TextField(value == null ? "" : value.toString(), 22);
        parent.add(new Label(name));
        parent.add(field);
        return field;
    }
}
