import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public final class BookingDao {
    public record BookingDetails(Booking booking, FlightDetails flight, boolean active) {
    }

    private final DatabaseManager database;

    BookingDao(DatabaseManager database) {
        this.database = database;
    }

    public Booking create(int customerId, int flightKey) throws SQLException {
        return createWithFlight(customerId, flightKey).booking();
    }

    public BookingDetails createWithFlight(int customerId, int flightKey) throws SQLException {
        return database.inTransaction(connection -> {
            Flight flight = FlightDao.lockFlight(connection, flightKey);
            FlightDao.requireBookable(connection, flight);
            String id = UUID.randomUUID().toString();
            String sql = """
                INSERT INTO BOOKINGS (BookingID, CustomerID, FlightKey, AmountDue)
                SELECT ?, UserID, ?, ? FROM USER_INFO WHERE UserID = ? AND Role = 'Member'
                """;
            try (var statement = connection.prepareStatement(sql)) {
                statement.setString(1, id);
                statement.setInt(2, flightKey);
                statement.setBigDecimal(3, flight.details().price());
                statement.setInt(4, customerId);
                if (statement.executeUpdate() != 1) {
                    throw new IllegalArgumentException("Customer was not found.");
                }
            }
            return new BookingDetails(find(connection, id, false), flight.details(), flight.active());
        });
    }

    public Booking find(String bookingId) throws SQLException {
        try (var connection = database.openConnection()) {
            return find(connection, bookingId, false);
        }
    }

    public List<Booking> history(int customerId) throws SQLException {
        List<Booking> bookings = new ArrayList<>();
        String sql = "SELECT * FROM BOOKINGS WHERE CustomerID = ? ORDER BY CreatedAt DESC, BookingID";
        try (var connection = database.openConnection();
                var statement = connection.prepareStatement(sql)) {
            statement.setInt(1, customerId);
            try (var result = statement.executeQuery()) {
                while (result.next()) {
                    bookings.add(readBooking(result));
                }
            }
        }
        return bookings;
    }

    public List<BookingDetails> historyWithFlights(int customerId) throws SQLException {
        String sql = """
            SELECT b.BookingID, b.CustomerID, b.AmountDue, b.Status, b.CreatedAt, f.*
            FROM BOOKINGS b JOIN FLIGHT_LISTINGS f ON f.FlightKey = b.FlightKey
            WHERE b.CustomerID = ? ORDER BY b.CreatedAt DESC, b.BookingID
            """;
        List<BookingDetails> entries = new ArrayList<>();
        try (var connection = database.openConnection();
                var statement = connection.prepareStatement(sql)) {
            statement.setInt(1, customerId);
            try (var result = statement.executeQuery()) {
                while (result.next()) {
                    entries.add(new BookingDetails(readBooking(result), FlightDao.readDetails(result),
                            result.getBoolean("Active")));
                }
            }
        }
        return entries;
    }

    public boolean cancel(String id, int customerId) throws SQLException {
        return database.inTransaction(connection -> {
            Booking snapshot = find(connection, id, false);
            if (snapshot == null || snapshot.customerId() != customerId) {
                return false;
            }
            Flight flight = FlightDao.lockFlight(connection, snapshot.flightKey());
            Booking booking = lockUnchangedBooking(connection, snapshot);
            if (booking.status() == Booking.Status.CANCELLED) {
                return false;
            }
            requireChangeable(booking, flight);
            setStatus(connection, id, Booking.Status.CANCELLED);
            return true;
        });
    }

    public Booking changeFlight(String id, int customerId, int newFlightKey) throws SQLException {
        return database.inTransaction(connection -> {
            Booking snapshot = find(connection, id, false);
            if (snapshot == null || snapshot.customerId() != customerId) {
                throw new IllegalArgumentException("Booking was not found.");
            }
            int oldFlightKey = snapshot.flightKey();
            // Lock both flights by key order before locking the booking.
            Flight first = FlightDao.lockFlight(connection, Math.min(oldFlightKey, newFlightKey));
            Flight second = oldFlightKey == newFlightKey ? first
                    : FlightDao.lockFlight(connection, Math.max(oldFlightKey, newFlightKey));
            Flight newFlight = newFlightKey <= oldFlightKey ? first : second;
            Flight oldFlight = oldFlightKey <= newFlightKey ? first : second;
            Booking booking = lockUnchangedBooking(connection, snapshot);
            if (booking.status() == Booking.Status.CANCELLED) {
                throw new IllegalStateException("A cancelled booking cannot be changed.");
            }
            if (newFlightKey == oldFlightKey) {
                return booking;
            }
            requireChangeable(booking, oldFlight);
            FlightDao.requireBookable(connection, newFlight);
            BigDecimal fare = newFlight.details().price();
            if (booking.status() == Booking.Status.CONFIRMED && fare.compareTo(booking.amountDue()) != 0) {
                throw new IllegalStateException("A confirmed booking can only move to a flight with the same fare.");
            }
            String sql = "UPDATE BOOKINGS SET FlightKey = ?, AmountDue = ? WHERE BookingID = ?";
            try (var statement = connection.prepareStatement(sql)) {
                statement.setInt(1, newFlightKey);
                statement.setBigDecimal(2, fare);
                statement.setString(3, id);
                statement.executeUpdate();
            }
            return find(connection, id, false);
        });
    }

    public BookingPaymentAccess paymentAccess(Booking booking) {
        return new DatabaseBookingPaymentAccess(booking, database.payments());
    }

    private static void requireChangeable(Booking booking, Flight flight) {
        if (booking.status() == Booking.Status.CONFIRMED
                && (!flight.active() || !flight.details().departure().isAfter(LocalDateTime.now()))) {
            throw new IllegalStateException("A confirmed booking can only be changed before departure.");
        }
    }

    static Booking find(Connection connection, String id, boolean lock) throws SQLException {
        String sql = "SELECT * FROM BOOKINGS WHERE BookingID = ?" + (lock ? " FOR UPDATE" : "");
        try (var statement = connection.prepareStatement(sql)) {
            statement.setString(1, id);
            try (var result = statement.executeQuery()) {
                return result.next() ? readBooking(result) : null;
            }
        }
    }

    static Booking lockUnchangedBooking(Connection connection, Booking snapshot) throws SQLException {
        Booking booking = find(connection, snapshot.id(), true);
        if (booking == null || booking.flightKey() != snapshot.flightKey()) {
            throw new IllegalStateException("The booking changed. Reload it and try again.");
        }
        return booking;
    }

    static void setStatus(Connection connection, String id, Booking.Status status) throws SQLException {
        try (var statement = connection.prepareStatement("UPDATE BOOKINGS SET Status = ? WHERE BookingID = ?")) {
            statement.setString(1, status.name());
            statement.setString(2, id);
            statement.executeUpdate();
        }
    }

    static void cancelPendingForFlight(Connection connection, int key) throws SQLException {
        String sql = "UPDATE BOOKINGS SET Status = 'CANCELLED' WHERE FlightKey = ? AND Status = 'AWAITING_PAYMENT'";
        try (var statement = connection.prepareStatement(sql)) {
            statement.setInt(1, key);
            statement.executeUpdate();
        }
    }

    private static Booking readBooking(ResultSet result) throws SQLException {
        return new Booking(result.getString("BookingID"), result.getInt("CustomerID"),
                result.getInt("FlightKey"), result.getBigDecimal("AmountDue"),
                Booking.Status.valueOf(result.getString("Status")), result.getObject("CreatedAt", LocalDateTime.class));
    }
}
