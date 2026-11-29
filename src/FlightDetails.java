import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

public record FlightDetails(String code, String origin, String destination, LocalDate departureDate,
        LocalTime departureTime, String duration, LocalTime arrivalTime, String airline,
        BigDecimal price, int seatCapacity) {

    public LocalDateTime departure() {
        return departureDate.atTime(departureTime);
    }

    public String itinerary() {
        return code + "  " + (origin == null ? "Origin unknown" : origin) + " to " + destination
                + "  " + departureDate + " " + departureTime;
    }

    void validate() {
        if (code == null || !code.matches("[A-Za-z0-9-]{1,12}")) {
            throw new IllegalArgumentException("Flight code must have 1 to 12 letters, digits, or hyphens.");
        }
        validateText(origin, "Origin");
        validateText(destination, "Destination");
        validateText(airline, "Airline");
        if (origin.equalsIgnoreCase(destination)) {
            throw new IllegalArgumentException("Origin and destination must be different.");
        }
        if (departureDate == null || departureTime == null) {
            throw new IllegalArgumentException("Enter a departure date and time.");
        }
        if (duration != null && (!duration.matches("[0-9]{2,3}:[0-5][0-9]:[0-5][0-9]")
                || Integer.parseInt(duration.split(":", 2)[0]) > 838 || duration.matches("0{2,3}:00:00"))) {
            throw new IllegalArgumentException("Duration must be a positive time in hours:minutes:seconds.");
        }
        if (price == null || price.signum() < 0 || price.compareTo(new BigDecimal("99999999.99")) > 0
                || price.stripTrailingZeros().scale() > 2) {
            throw new IllegalArgumentException("Enter a nonnegative CAD price with at most two decimal places.");
        }
        if (seatCapacity < 1) {
            throw new IllegalArgumentException("Seat capacity must be at least one.");
        }
    }

    private static void validateText(String value, String field) {
        if (value == null || value.isBlank() || value.length() > 30) {
            throw new IllegalArgumentException(field + " must have 1 to 30 characters.");
        }
    }
}
