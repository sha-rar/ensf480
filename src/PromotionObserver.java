// Observer pattern: anything that wants to hear about promotions implements this
// and registers with PromotionManager (the subject).
public interface PromotionObserver {
    void update(String promotionMessage);
}
