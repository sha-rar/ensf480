// Strategy pattern: each payment method is an interchangeable strategy.
// PaymentManager (the context) uses whichever one the user picks.
public interface PaymentStrategy {
    // Returns true if the payment went through, false if it was declined.
    boolean pay(double amount);

    // Name stored on the Payment record, e.g. "Credit Card"
    String getMethodName();
}
