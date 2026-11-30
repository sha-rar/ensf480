import java.awt.*;

public class LoginPanel extends Panel {

    private TextField userNameField = new TextField(20);
    private TextField passwordField = new TextField(20);
    private Label status = new Label(" ");

    public LoginPanel(LoginManager loginManager, Runnable onAdminLogin, Runnable onAgentLogin,
            Runnable onMemberLogin, Runnable onRegister) {

        setLayout(new BorderLayout(10, 12));

        add(new Label("Flight Manager — Login"), BorderLayout.NORTH);

        Panel labels = new Panel(new GridLayout(2, 1, 0, 8));
        labels.add(new Label("Email"));
        labels.add(new Label("Password"));

        Panel inputs = new Panel(new GridLayout(2, 1, 0, 8));
        inputs.add(userNameField);
        inputs.add(passwordField);

        Panel fields = new Panel(new BorderLayout(12, 0));
        fields.add(labels, BorderLayout.WEST);
        fields.add(inputs, BorderLayout.CENTER);
        passwordField.setEchoChar('*');

        // Wrap in GridBagLayout so the fields keep their normal size and stay centered
        Panel fieldsWrapper = new Panel(new GridBagLayout());
        fieldsWrapper.add(fields);
        add(fieldsWrapper, BorderLayout.CENTER);

        Button loginButton = new Button("Login");
        Button registerButton = new Button("Create Account");

        Panel buttons = new Panel(new FlowLayout());
        buttons.add(loginButton);
        buttons.add(registerButton);

        Panel bottom = new Panel(new BorderLayout());
        bottom.add(buttons, BorderLayout.NORTH);
        bottom.add(status, BorderLayout.SOUTH);

        Panel form = new Panel(new BorderLayout(0, 20));
        form.add(fields, BorderLayout.CENTER);
        form.add(bottom, BorderLayout.SOUTH);

        fieldsWrapper.add(form);

        loginButton.addActionListener(event -> {
            String userName = userNameField.getText().trim();
            String passWord = passwordField.getText();

            String role = loginManager.validateLogin(userName, passWord);

            if (role == null) {
                status.setText("Invalid email or password.");
                passwordField.setText("");
                return;
            }

            passwordField.setText("");
            status.setText(" ");

            if (loginManager.isAdministrator(role)) {
                onAdminLogin.run();
            } else if (loginManager.isFlightAgent(role)) {
                onAgentLogin.run();
            } else {
                onMemberLogin.run();
            }
        });

        registerButton.addActionListener(event -> {
            passwordField.setText("");
            onRegister.run();
        });
    }
}