import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

// Observer pattern: PromotionManager is the subject. Observers register here and
// are notified when a monthly promotion is active.
public class PromotionManager {

    private final List<PromotionObserver> observers = new ArrayList<>();

    public void addObserver(PromotionObserver observer) {
        if (observer != null && !observers.contains(observer)) {
            observers.add(observer);
        }
    }

    public void removeObserver(PromotionObserver observer) {
        observers.remove(observer);
    }

    public void notifyObservers(String promotionMessage) {
        // Copy so an observer can unregister itself during update()
        for (PromotionObserver observer : new ArrayList<>(observers)) {
            observer.update(promotionMessage);
        }
    }

    // Notifies all observers if a promotion is active on the given date.
    // Returns true if observers were notified.
    public boolean checkAndNotify(LocalDate date) {
        if (!checkMonthlyPromotion(date)) {
            return false;
        }
        notifyObservers(getPromotionBanner(date));
        return true;
    }

    // Short one-line message for banners
    public String getPromotionBanner(LocalDate date) {
        return "Monthly promotion for " + date.getMonth() + " " + date.getYear()
                + " is live! Click \"View Promotions\" for details.";
    }

    public String getCurrentPromotions(LocalDate date) {
        return "Monthly Promotion News"
                + "\n" + date.getMonth() + " " + date.getYear()
                + "\n\nWelcome to this month's travel news!"
                + "\nCheck the flight list for available fares."
                + "\n\nThis is a sample message for the project.";
    }

    // promot if the flight is from 0 to 6am
    public double calculateDiscountedPrice(double originalPrice, LocalTime departureTime) {
        if (departureTime.getHour() < 6) {
            double discountedPrice = originalPrice * 0.9;

            return Math.round(discountedPrice * 100.00) / 100.00;
        }
        return originalPrice;
    }

    public boolean checkMonthlyPromotion(LocalDate date) {
        return date.getDayOfMonth() == 1;
    }
}