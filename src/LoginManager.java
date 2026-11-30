import java.sql.SQLException;

public class LoginManager {
    private final UserDao users = DatabaseManager.getInstance().users();

    // Current session (null when nobody is logged in)
    private String currentUserName;
    private String currentRole;
    private int currentUserId;

    // Returns the role if credentials are valid, null if not.
    // On success the user becomes the current session.
    public String validateLogin(String userName, String passWord) {
        if (userName == null || userName.trim().isEmpty()) {return null;}
        if (passWord == null || passWord.trim().isEmpty()) {return null;}

        try {
            UserDao.AuthenticatedUser user = users.authenticate(userName.trim(), passWord);
            if (user != null) {
                currentUserName = userName.trim();
                currentRole = user.role();
                currentUserId = user.id();
                return currentRole;
            }
        } catch (SQLException failure) {
            failure.printStackTrace();
        }
        return null;
    }

    // Clears the current session
    public void logout() {
        currentUserName = null;
        currentRole = null;
        currentUserId = 0;
    }

    public boolean isLoggedIn() {return currentUserName != null;}
    public String getCurrentUserName() {return currentUserName;}
    public String getCurrentRole() {return currentRole;}
    public int getCurrentUserId() {return currentUserId;}

    public boolean isAdministrator(String role) {return "Administrator".equalsIgnoreCase(role);}
    public boolean isMember(String role) {return "Member".equalsIgnoreCase(role);}
    public boolean isFlightAgent(String role) {return "Flight Agent".equalsIgnoreCase(role);}
}
