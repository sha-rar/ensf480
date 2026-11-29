import java.awt.*;

// Concrete observer: shows a promotion banner when PromotionManager notifies it.
public class CustomerDashboardPanel extends Panel implements PromotionObserver {

    private Label promoBanner = new Label(" ");

    public CustomerDashboardPanel(String userName,
            boolean canBook,
            Runnable onBrowseFlights,
            Runnable onViewBookings,
            Runnable onViewProfile,
            Runnable onViewPromotions,
            Runnable onLogout) {

        setLayout(new BorderLayout(10, 12));

        // Banner stays hidden until a promotion is announced
        promoBanner.setBackground(new Color(255, 230, 150));
        promoBanner.setVisible(false);

        Panel top = new Panel(new BorderLayout(0, 6));
        top.add(new Label("Customer Dashboard"), BorderLayout.NORTH);
        top.add(promoBanner, BorderLayout.SOUTH);
        add(top, BorderLayout.NORTH);

        add(new Label("Welcome, " + userName + "!"), BorderLayout.CENTER);

        Button profileButton = new Button("My Profile");
        Button promotionsButton = new Button("View Promotions");
        Button logoutButton = new Button("Logout");

        Panel buttons = new Panel(new FlowLayout(FlowLayout.LEFT));
        if (canBook) {
            Button browseFlights = new Button("Browse Flights");
            Button viewBookings = new Button("My Bookings");
            browseFlights.addActionListener(event -> onBrowseFlights.run());
            viewBookings.addActionListener(event -> onViewBookings.run());
            buttons.add(browseFlights);
            buttons.add(viewBookings);
        }
        buttons.add(profileButton);
        buttons.add(promotionsButton);
        buttons.add(logoutButton);
        add(buttons, BorderLayout.SOUTH);

        profileButton.addActionListener(event -> onViewProfile.run());
        promotionsButton.addActionListener(event -> onViewPromotions.run());
        logoutButton.addActionListener(event -> onLogout.run());
    }

    @Override
    public void update(String promotionMessage) {
        promoBanner.setText(promotionMessage);
        promoBanner.setVisible(true);
        revalidate();
        repaint();
    }
}
