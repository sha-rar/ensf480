import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

//observer pattern: PromotionManager notifies registered observers.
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
        // Copy so an observer can unregister itself during update().
        for (PromotionObserver observer : new ArrayList<>(observers)) {
            observer.update(promotionMessage);
        }
    }

    public boolean checkAndNotify(LocalDate date) {
        if (!checkMonthlyPromotion(date)) {
            return false;
        }

        notifyObservers(getPromotionBanner(date));
        return true;
    }

    public String getPromotionBanner(LocalDate date) {
        return "Monthly promotion for "
                + date.getMonth() + " " + date.getYear()
                + " is live! Click \"View Promotions\" for details.";
    }

    // Display this month's promotion.
    public String getCurrentPromotions(LocalDate date) {
        return "Monthly Promotions"
                + "\n" + date.getMonth() + " " + date.getYear()
                + "\n\nEarly Morning Special"
                + "\nGet 10% off flights departing"
                + " between 00:00 and 05:59."
                + "\n\nAll other flights use the regular price.";
    }

    // Check whether today is the first day of the month.
    public boolean checkMonthlyPromotion(LocalDate date) {
        return date.getDayOfMonth() == 1;
    }
}