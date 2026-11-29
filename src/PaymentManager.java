import java.sql.SQLException;

// Strategy pattern: PaymentManager is the context. It doesn't know how each
// payment method works; it just calls pay() on whichever strategy is set.
public class PaymentManager {

    private PaymentStrategy paymentStrategy;

    // The user's chosen payment method
    public void setPaymentStrategy(PaymentStrategy paymentStrategy) {
        this.paymentStrategy = paymentStrategy;
    }

    public PaymentStrategy getPaymentStrategy() {
        return paymentStrategy;
    }

    // some checking
    public boolean processPayment(Customer customer,
            BookingPaymentAccess booking) throws Exception {

        if (customer == null) {
            throw new IllegalArgumentException(
                    "Please log-in before making a payment.");
        }

        if (booking == null) {
            throw new IllegalArgumentException(
                    "Sorry! we can't find your booking.");
        }

        if (booking.getCustomerId() != customer.getCustomerId()) {
            throw new IllegalArgumentException(
                    "You can only pay for your own booking.");
        }

        if (!booking.isAwaitingPayment()) {
            throw new IllegalArgumentException(
                    "This booking can't be paid right now.");
        }

        if (paymentStrategy == null) {
            throw new IllegalArgumentException(
                    "Please choose a payment method.");
        }

        double amount = booking.getAmountDue();

        if (amount < 0) {
            throw new IllegalArgumentException(
                    "The payment amount is invalid.");
        }
        // Delegate to the selected strategy (cards may be declined, cash always succeeds)
        if (!paymentStrategy.pay(amount)) {
            return false;
        }

        Payment payment = new Payment(
                0,
                booking.getBookingId(),
                customer.getCustomerId(),
                amount,
                paymentStrategy.getMethodName());

        // Save payment and confirm the booking.
        booking.savePaymentAndConfirmBooking(payment);

        return true;
    }

    public Payment[] getPaymentsForCustomer(int customerId) throws SQLException {
        return DatabaseManager.getInstance().payments().history(customerId).toArray(Payment[]::new);
    }
}
