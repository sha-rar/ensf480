import java.awt.BorderLayout;
import java.awt.Button;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.awt.Label;
import java.awt.Panel;
import java.awt.TextArea;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.List;
import java.util.function.Consumer;
import javax.swing.JOptionPane;

final class BookingHistoryPanel extends Panel {
    private final BookingDao bookings;
    private final int customerId;
    private final java.awt.List bookingList = new java.awt.List(6);
    private final TextArea details = new TextArea("", 6, 50, TextArea.SCROLLBARS_VERTICAL_ONLY);
    private final Label status = new Label(" ");
    private final Label historyError = new Label(" ");
    private final Button pay = new Button("Pay");
    private final Button change = new Button("Change Flight");
    private final Button cancel = new Button("Cancel Booking");
    private List<BookingDao.BookingDetails> history = List.of();

    BookingHistoryPanel(BookingDao bookings, int customerId, String title, String message,
            Consumer<BookingDao.BookingDetails> onPay, Consumer<Booking> onChange, Runnable onBack) {
        this.bookings = bookings;
        this.customerId = customerId;
        setLayout(new BorderLayout(10, 12));
        add(new Label(title), BorderLayout.NORTH);

        details.setEditable(false);
        Panel center = new Panel(new GridLayout(2, 1, 0, 8));
        center.add(bookingList);
        center.add(details);
        add(center, BorderLayout.CENTER);

        Button refresh = new Button("Refresh");
        Button back = new Button("Back");
        Panel buttons = new Panel(new FlowLayout(FlowLayout.LEFT));
        buttons.add(pay);
        buttons.add(change);
        buttons.add(cancel);
        buttons.add(refresh);
        buttons.add(back);
        Panel bottom = new Panel(new BorderLayout());
        bottom.add(buttons, BorderLayout.NORTH);
        bottom.add(status, BorderLayout.CENTER);
        bottom.add(historyError, BorderLayout.SOUTH);
        add(bottom, BorderLayout.SOUTH);

        bookingList.addItemListener(event -> showSelectedBooking());
        pay.addActionListener(event -> {
            BookingDao.BookingDetails entry = selectedEntry();
            if (entry != null) {
                onPay.accept(entry);
            }
        });
        change.addActionListener(event -> {
            BookingDao.BookingDetails entry = selectedEntry();
            if (entry != null) {
                onChange.accept(entry.booking());
            }
        });
        cancel.addActionListener(event -> cancelBooking());
        refresh.addActionListener(event -> loadHistory(" "));
        back.addActionListener(event -> onBack.run());
        loadHistory(message);
    }

    private void loadHistory(String message) {
        bookingList.removeAll();
        history = List.of();
        showSelectedBooking();
        status.setText(message);
        historyError.setText(" ");
        try {
            history = bookings.historyWithFlights(customerId);
            for (BookingDao.BookingDetails entry : history) {
                bookingList.add(entry.flight().itinerary() + "  |  " + statusText(entry.booking()));
            }
            if (history.isEmpty() && message.isBlank()) {
                status.setText("You have no bookings yet.");
            }
        } catch (SQLException failure) {
            historyError.setText("Could not load your bookings. Select Refresh to try again.");
        }
    }

    private BookingDao.BookingDetails selectedEntry() {
        int index = bookingList.getSelectedIndex();
        return index < 0 ? null : history.get(index);
    }

    private void showSelectedBooking() {
        BookingDao.BookingDetails entry = selectedEntry();
        if (entry == null) {
            pay.setEnabled(false);
            change.setEnabled(false);
            cancel.setEnabled(false);
            details.setText("");
            return;
        }
        Booking booking = entry.booking();
        boolean upcoming = entry.active() && entry.flight().departure().isAfter(LocalDateTime.now());
        boolean pending = booking.status() == Booking.Status.AWAITING_PAYMENT;
        boolean changeable = pending || (booking.status() == Booking.Status.CONFIRMED && upcoming);
        pay.setEnabled(pending && upcoming);
        change.setEnabled(changeable);
        cancel.setEnabled(changeable);
        details.setText("Booking: " + booking.id()
                + "\n" + entry.flight().itinerary()
                + "\nAirline: " + entry.flight().airline()
                + "\nStatus: " + statusText(booking)
                + "\nBooked fare: CAD " + booking.amountDue().toPlainString());
    }

    private void cancelBooking() {
        BookingDao.BookingDetails entry = selectedEntry();
        if (entry == null || JOptionPane.showConfirmDialog(this,
                "Cancel the booking for " + entry.flight().code() + "?", "Cancel Booking",
                JOptionPane.YES_NO_OPTION) != JOptionPane.YES_OPTION) {
            return;
        }
        try {
            boolean cancelled = bookings.cancel(entry.booking().id(), customerId);
            loadHistory(cancelled ? "Booking cancelled." : "This booking is no longer available.");
        } catch (IllegalStateException failure) {
            loadHistory(failure.getMessage());
        } catch (SQLException failure) {
            status.setText("Could not cancel your booking. Please try again.");
        }
    }

    private static String statusText(Booking booking) {
        return switch (booking.status()) {
            case AWAITING_PAYMENT -> "Awaiting payment";
            case CONFIRMED -> "Confirmed";
            case CANCELLED -> "Cancelled";
        };
    }
}
