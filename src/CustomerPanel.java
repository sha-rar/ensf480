import java.awt.*;
import java.awt.event.*;
import java.sql.SQLException;

public class CustomerPanel extends Panel {

    private TextField nameField = new TextField(25);
    private TextField emailField = new TextField(25);
    private TextField phoneField = new TextField(25);

    private Label status = new Label(" ");

    public CustomerPanel(String currentEmail,
            Runnable back,
            Runnable onDeleted,
            Runnable onEmailChanged) {

        setLayout(new BorderLayout(10, 12));

        add(new Label("My Profile"), BorderLayout.NORTH);

        Panel fields = new Panel(new GridLayout(3, 2, 8, 8));
        fields.add(new Label("Full name"));
        fields.add(nameField);
        fields.add(new Label("Email"));
        fields.add(emailField);
        fields.add(new Label("Phone (optional)"));
        fields.add(phoneField);

        Panel center = new Panel(new GridBagLayout());
        center.add(fields);
        add(center, BorderLayout.CENTER);

        Button saveButton = new Button("Save Changes");
        Button deleteButton = new Button("Delete Account");
        Button backButton = new Button("Back");

        Panel buttons = new Panel(new FlowLayout());
        buttons.add(saveButton);
        buttons.add(deleteButton);
        buttons.add(backButton);

        Panel bottom = new Panel(new BorderLayout());
        bottom.add(buttons, BorderLayout.NORTH);
        bottom.add(status, BorderLayout.SOUTH);
        add(bottom, BorderLayout.SOUTH);

        DatabaseManager db = DatabaseManager.getInstance();
        CustomerManager validator = new CustomerManager();

        // Load this account from the database.
        boolean loaded = false;

        try {
            String[] profile = db.loadUserProfile(currentEmail);

            if (profile == null) {
                status.setText("We couldn't find your profile.");
            } else {
                nameField.setText(profile[0]);
                emailField.setText(profile[1]);
                phoneField.setText(profile[2]);
                loaded = true;
            }
        } catch (SQLException exception) {
            exception.printStackTrace();
            status.setText("Couldn't load your profile.");
        }

        nameField.setEditable(loaded);
        emailField.setEditable(loaded);
        phoneField.setEditable(loaded);
        saveButton.setEnabled(loaded);
        deleteButton.setEnabled(loaded);

        saveButton.addActionListener(event -> {
            String name = nameField.getText().trim();
            String email = emailField.getText().trim();
            String phone = phoneField.getText().trim();

            if (!validator.validateCustomerDetails(name, email, phone)) {
                status.setText("Please enter your name and a valid email.");
                return;
            }

            if (name.length() > 30
                    || email.length() > 255
                    || phone.length() > 12) {
                status.setText("Maximum lengths: name 30, email 255, phone 12.");
                return;
            }

            try {
                boolean updated = db.updateUserProfile(
                        currentEmail, name, email, phone);

                if (!updated) {
                    status.setText("We couldn't find your profile.");
                    return;
                }

                if (!email.equals(currentEmail)) {
                    onEmailChanged.run();
                    return;
                }

                status.setText("Your profile has been saved.");

            } catch (SQLException exception) {
                exception.printStackTrace();

                if (exception.getErrorCode() == 1062) {
                    status.setText("This email is already registered.");
                } else {
                    status.setText("Couldn't save your changes.");
                }
            }
        });

        deleteButton.addActionListener(event -> {
            // Find the window containing this panel.
            Container parent = getParent();

            while (parent != null && !(parent instanceof Frame)) {
                parent = parent.getParent();
            }

            Frame owner = (Frame) parent;
            Dialog confirm = new Dialog(owner, "Delete Account", true);
            confirm.setLayout(new BorderLayout());

            confirm.add(
                    new Label("Permanently delete your account?"),
                    BorderLayout.CENTER);

            Button delete = new Button("Delete");
            Button cancel = new Button("Cancel");

            Panel choices = new Panel(new FlowLayout());
            choices.add(delete);
            choices.add(cancel);
            confirm.add(choices, BorderLayout.SOUTH);

            cancel.addActionListener(action -> confirm.dispose());

            delete.addActionListener(action -> {
                try {
                    boolean deleted = db.deleteUserProfile(currentEmail);
                    confirm.dispose();

                    if (deleted) {
                        onDeleted.run();
                    } else {
                        status.setText("We couldn't find your profile.");
                    }
                } catch (SQLException exception) {
                    exception.printStackTrace();
                    confirm.dispose();
                    status.setText("Couldn't delete your account.");
                }
            });

            confirm.addWindowListener(new WindowAdapter() {
                public void windowClosing(WindowEvent event) {
                    confirm.dispose();
                }
            });

            confirm.setSize(350, 150);
            confirm.setLocationRelativeTo(owner);
            confirm.setVisible(true);
        });

        backButton.addActionListener(event -> back.run());
    }
}