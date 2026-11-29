import java.math.BigDecimal;
import java.time.LocalDateTime;

public record Booking(String id, int customerId, int flightKey, BigDecimal amountDue,
        Status status, LocalDateTime createdAt) {
    public enum Status {
        AWAITING_PAYMENT, CONFIRMED, CANCELLED
    }
}
