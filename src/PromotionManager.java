import java.time.LocalDate;
import java.time.LocalTime;

public class PromotionManager {

    // display this month's promotion.
    public String getCurrentPromotions(LocalDate date) {
        return "Monthly Promotions"
                + "\n" + date.getMonth() + " " + date.getYear()
                + "\n\nEarly Morning Special"
                + "\nGet 10% off flights departing"
                + " between 00:00 and 05:59."
                + "\n\nAll other flights use the regular price.";
    }

    // 10% discount to early morning flights.
    public double calculateDiscountedPrice(
            double originalPrice, LocalTime departureTime) {

        if (departureTime.getHour() < 6) {
            double discountedPrice = originalPrice * 0.9;

            return Math.round(discountedPrice * 100.0) / 100.0;
        }

        return originalPrice;
    }

    // check if today is the first day of month.
    public boolean checkMonthlyPromotion(LocalDate date) {
        return date.getDayOfMonth() == 1;
    }
}