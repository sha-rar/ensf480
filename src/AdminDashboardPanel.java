import java.awt.*;

public class AdminDashboardPanel extends Panel {

    public AdminDashboardPanel(String userName, Runnable onLogout) {
        setLayout(new BorderLayout(10, 12));

        add(new Label("Administrator Dashboard"), BorderLayout.NORTH);
        add(new Label("Welcome, " + userName + "!"), BorderLayout.CENTER);

        Button logoutButton = new Button("Logout");

        Panel buttons = new Panel(new FlowLayout(FlowLayout.LEFT));
        buttons.add(logoutButton);
        add(buttons, BorderLayout.SOUTH);

        logoutButton.addActionListener(event -> onLogout.run());
    }
}
