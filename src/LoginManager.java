public class LoginManager {
    private DatabaseManager db;

    // Current session (null when nobody is logged in)
    private String currentUserName;
    private String currentRole;

    public LoginManager() {this.db = DatabaseManager.getInstance();}

    // Returns the role if credentials are valid, null if not.
    // On success the user becomes the current session.
    public String validateLogin(String userName, String passWord) {
        if (userName == null || userName.trim().isEmpty()) {return null;}
        if (passWord == null || passWord.trim().isEmpty()) {return null;}

        String role = db.validateLogin(userName.trim(), passWord);
        if (role != null) {
            currentUserName = userName.trim();
            currentRole = role;
        }
        return role;
    }

    // Clears the current session
    public void logout() {
        currentUserName = null;
        currentRole = null;
    }

    public boolean isLoggedIn() {return currentUserName != null;}
    public String getCurrentUserName() {return currentUserName;}
    public String getCurrentRole() {return currentRole;}

    public boolean isAdministrator(String role) {return "Administrator".equalsIgnoreCase(role);}
    public boolean isMember(String role) {return "Member".equalsIgnoreCase(role);}
}
