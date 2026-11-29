import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

public final class FlightDao {
    private static final String FIELDS = """
        FlightID, Origin, Destination, DepartureDate, DepartureTime, Duration,
        ArrivalTime, Airline, Price, SeatCapacity
        """;
    private static final String WITH_AVAILABILITY = """
        SELECT f.*, GREATEST(0, f.SeatCapacity - (
            SELECT COUNT(*) FROM BOOKINGS b WHERE b.FlightKey = f.FlightKey AND b.Status = 'CONFIRMED'
        )) AS AvailableSeats FROM FLIGHT_LISTINGS f
        """;

    private final DatabaseManager database;

    FlightDao(DatabaseManager database) {
        this.database = database;
    }

    public List<Flight> listActive() throws SQLException {
        String sql = WITH_AVAILABILITY + " WHERE f.Active ORDER BY f.DepartureDate, f.DepartureTime, f.FlightKey";
        try (var connection = database.openConnection();
                var statement = connection.prepareStatement(sql)) {
            return readFlights(statement);
        }
    }

    public List<Flight> search(String origin, String destination, LocalDate date, String airline) throws SQLException {
        String sql = WITH_AVAILABILITY + """
             WHERE f.Active AND f.Origin IS NOT NULL AND f.SeatCapacity > 0
             AND TIMESTAMP(f.DepartureDate, f.DepartureTime) > ?
             AND (? IS NULL OR f.Origin = ?) AND (? IS NULL OR f.Destination = ?)
             AND (? IS NULL OR f.DepartureDate = ?) AND (? IS NULL OR f.Airline = ?)
             ORDER BY f.DepartureDate, f.DepartureTime, f.FlightKey
            """;
        try (var connection = database.openConnection();
                var statement = connection.prepareStatement(sql)) {
            statement.setObject(1, LocalDateTime.now());
            setOptionalText(statement, 2, origin);
            setOptionalText(statement, 4, destination);
            statement.setObject(6, date);
            statement.setObject(7, date);
            setOptionalText(statement, 8, airline);
            return readFlights(statement);
        }
    }

    public Flight find(int key) throws SQLException {
        try (var connection = database.openConnection();
                var statement = connection.prepareStatement(WITH_AVAILABILITY + " WHERE f.FlightKey = ?")) {
            statement.setInt(1, key);
            try (var result = statement.executeQuery()) {
                return result.next() ? readFlight(result) : null;
            }
        }
    }

    Flight findByCode(String code) throws SQLException {
        try (var connection = database.openConnection();
                var statement = connection.prepareStatement(WITH_AVAILABILITY + " WHERE f.FlightID = ?")) {
            statement.setString(1, code);
            try (var result = statement.executeQuery()) {
                return result.next() ? readFlight(result) : null;
            }
        }
    }

    public int insert(FlightDetails details) throws SQLException {
        details.validate();
        return insertLegacy(details);
    }

    int insertLegacy(FlightDetails details) throws SQLException {
        String sql = "INSERT INTO FLIGHT_LISTINGS (" + FIELDS + ") VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
        try (var connection = database.openConnection();
                var statement = connection.prepareStatement(sql, PreparedStatement.RETURN_GENERATED_KEYS)) {
            bindDetails(statement, details);
            statement.executeUpdate();
            try (var keys = statement.getGeneratedKeys()) {
                if (keys.next()) {
                    return keys.getInt(1);
                }
                throw new SQLException("MySQL did not return the new flight key.");
            }
        }
    }

    public boolean update(int key, FlightDetails details) throws SQLException {
        details.validate();
        return updateLegacy(key, details);
    }

    boolean updateLegacy(int key, FlightDetails details) throws SQLException {
        String sql = """
            UPDATE FLIGHT_LISTINGS SET FlightID = ?, Origin = ?, Destination = ?, DepartureDate = ?,
                DepartureTime = ?, Duration = ?, ArrivalTime = ?, Airline = ?, Price = ?, SeatCapacity = ?
            WHERE FlightKey = ?
            """;
        return database.inTransaction(connection -> {
            Flight flight = lockFlight(connection, key);
            if (flight == null || !flight.active()) {
                return false;
            }
            if (details.seatCapacity() < confirmedCount(connection, key)) {
                throw new IllegalStateException("Seat capacity cannot be lower than the number of confirmed bookings.");
            }
            try (var statement = connection.prepareStatement(sql)) {
                bindDetails(statement, details);
                statement.setInt(11, key);
                statement.executeUpdate();
                return true;
            }
        });
    }

    public boolean archive(int key) throws SQLException {
        return database.inTransaction(connection -> {
            Flight flight = lockFlight(connection, key);
            if (flight == null || !flight.active()) {
                return false;
            }
            if (flight.details().departure().isAfter(LocalDateTime.now()) && confirmedCount(connection, key) > 0) {
                throw new IllegalStateException("An upcoming flight with confirmed bookings cannot be removed.");
            }
            BookingDao.cancelPendingForFlight(connection, key);
            try (var statement = connection.prepareStatement(
                    "UPDATE FLIGHT_LISTINGS SET Active = FALSE WHERE FlightKey = ?")) {
                statement.setInt(1, key);
                statement.executeUpdate();
                return true;
            }
        });
    }

    static Flight lockFlight(Connection connection, int key) throws SQLException {
        String sql = "SELECT f.*, 0 AS AvailableSeats FROM FLIGHT_LISTINGS f WHERE FlightKey = ? FOR UPDATE";
        try (var statement = connection.prepareStatement(sql)) {
            statement.setInt(1, key);
            try (var result = statement.executeQuery()) {
                return result.next() ? readFlight(result) : null;
            }
        }
    }

    static void requireBookable(Connection connection, Flight flight) throws SQLException {
        if (flight == null || !flight.active() || flight.details().origin() == null
                || !flight.details().departure().isAfter(LocalDateTime.now())) {
            throw new IllegalStateException("That flight is no longer open for booking.");
        }
        if (confirmedCount(connection, flight.key()) >= flight.details().seatCapacity()) {
            throw new IllegalStateException("That flight has no seats available.");
        }
    }

    private static int confirmedCount(Connection connection, int key) throws SQLException {
        String sql = "SELECT COUNT(*) FROM BOOKINGS WHERE FlightKey = ? AND Status = 'CONFIRMED'";
        try (var statement = connection.prepareStatement(sql)) {
            statement.setInt(1, key);
            try (var result = statement.executeQuery()) {
                result.next();
                return result.getInt(1);
            }
        }
    }

    private static List<Flight> readFlights(PreparedStatement statement) throws SQLException {
        List<Flight> flights = new ArrayList<>();
        try (var result = statement.executeQuery()) {
            while (result.next()) {
                flights.add(readFlight(result));
            }
        }
        return flights;
    }

    private static Flight readFlight(ResultSet result) throws SQLException {
        return new Flight(result.getInt("FlightKey"), readDetails(result),
                result.getInt("AvailableSeats"), result.getBoolean("Active"));
    }

    static FlightDetails readDetails(ResultSet result) throws SQLException {
        return new FlightDetails(result.getString("FlightID"), result.getString("Origin"),
                result.getString("Destination"), result.getObject("DepartureDate", LocalDate.class),
                result.getObject("DepartureTime", LocalTime.class), result.getString("Duration"),
                result.getObject("ArrivalTime", LocalTime.class), result.getString("Airline"),
                result.getBigDecimal("Price"), result.getInt("SeatCapacity"));
    }

    private static void bindDetails(PreparedStatement statement, FlightDetails details) throws SQLException {
        statement.setString(1, details.code());
        statement.setString(2, details.origin());
        statement.setString(3, details.destination());
        statement.setObject(4, details.departureDate());
        statement.setObject(5, details.departureTime());
        statement.setString(6, details.duration());
        statement.setObject(7, details.arrivalTime());
        statement.setString(8, details.airline());
        statement.setBigDecimal(9, details.price());
        statement.setInt(10, details.seatCapacity());
    }

    private static void setOptionalText(PreparedStatement statement, int index, String value) throws SQLException {
        String filter = value == null || value.isBlank() ? null : value.trim();
        statement.setString(index, filter);
        statement.setString(index + 1, filter);
    }
}
