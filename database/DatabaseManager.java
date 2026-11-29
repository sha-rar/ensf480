import java.sql.*;
import java.util.ArrayList;

//singleton
public final class DatabaseManager {
  public final String DBURL;
  public final String USERNAME;
  public final String PASSWORD;

  private Connection dbConnect;
  private ResultSet results;

  private static DatabaseManager onlyInstance;

  private DatabaseManager() {
    this.DBURL = "jdbc:mysql://localhost:3306/FLIGHTMANAGER";
    this.USERNAME = "root";
    this.PASSWORD = "240670";
  }

  public static DatabaseManager getInstance() {
    if (onlyInstance == null) {
      onlyInstance = new DatabaseManager();
    }
    return onlyInstance;
  }

  public void initializeConnection() throws SQLException {
    dbConnect = DriverManager.getConnection(DBURL, USERNAME, PASSWORD);
    System.out.println("Connection established successfully.");
  }

  String getDburl() {
    return this.DBURL;
  }

  String getUsername() {
    return this.USERNAME;
  }

  public ArrayList<String> selectPublicUserInfo() {
    ArrayList<String> info = new ArrayList<>();

    try {
      Statement myStmt = dbConnect.createStatement();
      results = myStmt.executeQuery("SELECT * FROM USER_INFO");

      while (results.next()) {
        String userName = results.getString("UserName");
        String userRole = results.getString("Role");

        info.add(userName);
        info.add(userRole);
      }

      myStmt.close();
    } catch (SQLException ex) {
      ex.printStackTrace();
    }

    return info;
  }

  public ArrayList<String> selectPrivateUserInfo() {
    ArrayList<String> info = new ArrayList<>();

    try {
      Statement myStmt = dbConnect.createStatement();
      results = myStmt.executeQuery("SELECT * FROM USER_INFO");

      while (results.next()) {
        String passWord = results.getString("PassWord");
        String realName = results.getString("Name");
        String phoneNumber = results.getString("Phone");
        String address = results.getString("Address");

        info.add(passWord);
        info.add(realName);
        info.add(phoneNumber);
        info.add(address);
      }

      myStmt.close();
    } catch (SQLException ex) {
      ex.printStackTrace();
    }

    return info;
  }

  public ArrayList<String> selectFlightInfo() {
    ArrayList<String> info = new ArrayList<>();

    try {
      Statement myStmt = dbConnect.createStatement();
      results = myStmt.executeQuery("SELECT * FROM FLIGHT_LISTINGS");

      while (results.next()) {
        String flightID = results.getString("FlightID");
        String flightDestination = results.getString("Destination");
        String flightDepartureDate = results.getString("DepartureDate");
        String flightDepartureTime = results.getString("DepartureTime");
        String flightDuration = results.getString("Duration");
        String arrivalTime = results.getString("ArrivalTime");
        String airline = results.getString("Airline");
        String flightPrice = results.getString("Price");

        info.add(flightID);
        info.add(flightDestination);
        info.add(flightDepartureDate);
        info.add(flightDepartureTime);
        info.add(flightDuration);
        info.add(arrivalTime);
        info.add(airline);
        info.add(flightPrice);
      }

      myStmt.close();
    } catch (SQLException ex) {
      ex.printStackTrace();
    }

    return info;
  }

  public void insertNewUser(
      String email, String passWord, String userRole,
      String realName, String phoneNumber, String address)
      throws SQLException {

    String query = "INSERT INTO USER_INFO "
        + "(UserName, PassWord, Role, Name, email, Phone, Address) "
        + "VALUES (?, ?, ?, ?, ?, ?, ?)";

    try (PreparedStatement myStmt = dbConnect.prepareStatement(query)) {
      myStmt.setString(1, email); // userName database name, here call email
      myStmt.setString(2, passWord);
      myStmt.setString(3, userRole);
      myStmt.setString(4, realName);
      myStmt.setString(5, email); // email
      myStmt.setString(6, phoneNumber);
      myStmt.setString(7, address);

      myStmt.executeUpdate();
    }
  }

  public void insertNewFlight(
      String flightID, String flightDestination, String flightDepartureDate,
      String flightDepartureTime, String flightDuration, String arrivalTime,
      String airline, String flightPrice) {

    try {
      String query = "INSERT INTO FLIGHT_LISTINGS "
          + "(FlightID, Destination, DepartureDate, DepartureTime, "
          + "Duration, ArrivalTime, Airline, Price) "
          + "VALUES (?, ?, ?, ?, ?, ?, ?, ?)";

      PreparedStatement myStmt = dbConnect.prepareStatement(query);

      myStmt.setString(1, flightID);
      myStmt.setString(2, flightDestination);
      myStmt.setString(3, flightDepartureDate);
      myStmt.setString(4, flightDepartureTime);
      myStmt.setString(5, flightDuration);
      myStmt.setString(6, arrivalTime);
      myStmt.setString(7, airline);
      myStmt.setString(8, flightPrice);

      myStmt.executeUpdate();
      myStmt.close();
    } catch (SQLException ex) {
      ex.printStackTrace();
    }
  }

  // returns the role if valid, or null if invalid.
  public String validateLogin(String email, String passWord) {
    try {
      String query = "SELECT Role FROM USER_INFO "
          + "WHERE email = ? AND PassWord = ?";

      PreparedStatement myStmt = dbConnect.prepareStatement(query);
      myStmt.setString(1, email);
      myStmt.setString(2, passWord);

      ResultSet rs = myStmt.executeQuery();

      if (rs.next()) {
        String role = rs.getString("Role");
        myStmt.close();
        return role;
      }

      myStmt.close();
    } catch (SQLException ex) {
      ex.printStackTrace();
    }

    return null;
  }

  // load this person profile.
  public String[] loadUserProfile(String email) throws SQLException {
    String query = "SELECT Name, Email, Phone FROM USER_INFO WHERE Email = ?";

    try (PreparedStatement stmt = dbConnect.prepareStatement(query)) {
      stmt.setString(1, email);

      try (ResultSet rs = stmt.executeQuery()) {
        if (rs.next()) {
          String phone = rs.getString("Phone");

          return new String[] {
              rs.getString("Name"),
              rs.getString("Email"),
              phone == null ? "" : phone
          };
        }
      }
    }

    return null;
  }

  // update profile but not for the role or password
  public boolean updateUserProfile(
      String oldEmail, String name, String email, String phone)
      throws SQLException {

    String query = "UPDATE USER_INFO "
        + "SET Name = ?, Email = ?, Phone = ? WHERE Email = ?";

    try (PreparedStatement stmt = dbConnect.prepareStatement(query)) {
      stmt.setString(1, name);
      stmt.setString(2, email);
      stmt.setString(3, phone);
      stmt.setString(4, oldEmail);

      return stmt.executeUpdate() == 1;
    }
  }

  public boolean deleteUserProfile(String email) throws SQLException {
    String query = "DELETE FROM USER_INFO WHERE Email = ?";

    try (PreparedStatement stmt = dbConnect.prepareStatement(query)) {
      stmt.setString(1, email);
      return stmt.executeUpdate() == 1;
    }
  }
}