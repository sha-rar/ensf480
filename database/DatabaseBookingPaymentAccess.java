import java.sql.SQLException;

final class DatabaseBookingPaymentAccess implements BookingPaymentAccess {
    private final Booking booking;
    private final PaymentDao payments;

    DatabaseBookingPaymentAccess(Booking booking, PaymentDao payments) {
        this.booking = booking;
        this.payments = payments;
    }

    @Override
    public String getBookingId() {
        return booking.id();
    }

    @Override
    public int getCustomerId() {
        return booking.customerId();
    }

    @Override
    public double getAmountDue() {
        return booking.amountDue().doubleValue();
    }

    @Override
    public boolean isAwaitingPayment() {
        return booking.status() == Booking.Status.AWAITING_PAYMENT;
    }

    @Override
    public int savePaymentAndConfirmBooking(Payment payment) throws SQLException {
        if (!booking.id().equals(payment.getBookingId())) {
            throw new IllegalArgumentException("Payment is for a different booking.");
        }
        return payments.savePaymentAndConfirmBooking(payment, booking.flightKey());
    }
}
