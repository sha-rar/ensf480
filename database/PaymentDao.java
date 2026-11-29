import java.math.BigDecimal;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public final class PaymentDao {
    private final DatabaseManager database;

    PaymentDao(DatabaseManager database) {
        this.database = database;
    }

    int savePaymentAndConfirmBooking(Payment payment, int expectedFlightKey) throws SQLException {
        return database.inTransaction(connection -> {
            Booking snapshot = BookingDao.find(connection, payment.getBookingId(), false);
            if (snapshot == null || snapshot.customerId() != payment.getCustomerId()) {
                throw new IllegalArgumentException("Booking was not found for this customer.");
            }
            if (snapshot.flightKey() != expectedFlightKey) {
                throw new IllegalStateException("The booking changed. Reload it and try again.");
            }
            Flight flight = FlightDao.lockFlight(connection, snapshot.flightKey());
            Booking booking = BookingDao.lockUnchangedBooking(connection, snapshot);
            if (booking.status() != Booking.Status.AWAITING_PAYMENT) {
                throw new IllegalStateException("The booking is no longer awaiting payment.");
            }
            BigDecimal amount = BigDecimal.valueOf(payment.getAmount());
            if (amount.compareTo(booking.amountDue()) != 0) {
                throw new IllegalArgumentException("Payment amount does not match the booked fare.");
            }
            FlightDao.requireBookable(connection, flight);

            String sql = "INSERT INTO PAYMENTS (BookingID, Amount, Method, PaidAt) VALUES (?, ?, ?, ?)";
            try (var statement = connection.prepareStatement(sql, PreparedStatement.RETURN_GENERATED_KEYS)) {
                statement.setString(1, booking.id());
                statement.setBigDecimal(2, amount);
                statement.setString(3, payment.getMethod());
                statement.setObject(4, payment.getPaymentTime());
                statement.executeUpdate();
                try (var keys = statement.getGeneratedKeys()) {
                    if (!keys.next()) {
                        throw new SQLException("MySQL did not return the new payment ID.");
                    }
                    int paymentId = keys.getInt(1);
                    BookingDao.setStatus(connection, booking.id(), Booking.Status.CONFIRMED);
                    return paymentId;
                }
            }
        });
    }

    public List<Payment> history(int customerId) throws SQLException {
        List<Payment> payments = new ArrayList<>();
        String sql = """
            SELECT p.PaymentID, p.BookingID, p.Amount, p.Method, p.PaidAt FROM PAYMENTS p
            JOIN BOOKINGS b ON b.BookingID = p.BookingID WHERE b.CustomerID = ?
            ORDER BY p.PaidAt DESC, p.PaymentID DESC
            """;
        try (var connection = database.openConnection();
                var statement = connection.prepareStatement(sql)) {
            statement.setInt(1, customerId);
            try (var result = statement.executeQuery()) {
                while (result.next()) {
                    payments.add(new Payment(result.getInt("PaymentID"), result.getString("BookingID"),
                            customerId, result.getBigDecimal("Amount").doubleValue(), result.getString("Method"),
                            result.getObject("PaidAt", LocalDateTime.class)));
                }
            }
        }
        return payments;
    }
}
