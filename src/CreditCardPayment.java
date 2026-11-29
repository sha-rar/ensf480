public class CreditCardPayment implements PaymentStrategy {

    @Override
    public boolean pay(double amount) {
        // Simulate a 20% chance the card is declined
        if (Math.random() < 0.2) {
            System.out.println("Credit card declined for CAD " + String.format("%.2f", amount));
            return false;
        }
        System.out.println("Charged CAD " + String.format("%.2f", amount) + " to credit card.");
        return true;
    }

    @Override
    public String getMethodName() {
        return "Credit Card";
    }
}
