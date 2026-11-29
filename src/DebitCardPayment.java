public class DebitCardPayment implements PaymentStrategy {

    @Override
    public boolean pay(double amount) {
        // Simulate a 20% chance of insufficient funds
        if (Math.random() < 0.2) {
            System.out.println("Debit card declined (insufficient funds) for CAD " + String.format("%.2f", amount));
            return false;
        }
        System.out.println("Withdrew CAD " + String.format("%.2f", amount) + " from debit account.");
        return true;
    }

    @Override
    public String getMethodName() {
        return "Debit Card";
    }
}
