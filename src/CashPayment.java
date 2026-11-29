public class CashPayment implements PaymentStrategy {

    @Override
    public boolean pay(double amount) {
        // Cash is paid at the counter, so it always succeeds
        System.out.println("Received CAD " + String.format("%.2f", amount) + " in cash.");
        return true;
    }

    @Override
    public String getMethodName() {
        return "Cash";
    }
}
