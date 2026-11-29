import java.sql.*;
import java.util.ArrayList;

// singleton
public final class DatabaseManager {
  public final String DBURL;
  public final String USERNAME;
  public final String PASSWORD;

  private Connection dbConnect;

  private static DatabaseManager onlyInstance;

  private DatabaseManager() {
    this.DBURL = "jdbc:mysql://localhost:3306/FLIGHTMANAGER";
    this.USERNAME = "root";
    this.PASSWORD = "填你本机原来的MySQL密码";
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

  public ArrayList<String> selectUserInfo() {
    ArrayList<String> info = new ArrayList<>();

    try {
      Statement myStmt = dbConnect.createStatement();
      ResultSet results = myStmt.executeQuery("SELECT * FROM USER_INFO");

      while (results.next()) {
        String userName = results.getString("UserName");
        String passWord = results.getString("PassWord");
        String userRole = results.getString("Role");
        String realName = results.getString("Name");
        String email = results.getString("Email");
        String phoneNumber = results.getString("Phone");
        String address = results.getString("Address");

        info.add(userName);
        info.add(passWord);
        info.add(userRole);
        info.add(realName);
        info.add(email);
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
      ResultSet results = myStmt.executeQuery("SELECT * FROM FLIGHT_LISTINGS");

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

  // Six parameters: registration uses email as the username.
  public void insertNewUser(
      String email, String passWord, String userRole,
      String realName, String phoneNumber, String address)
      throws SQLException {

    insertNewUser(
        email, passWord, userRole,
        realName, email, phoneNumber, address);
  }

  // Seven parameters: keeps the existing team interface.
  public void insertNewUser(
      String userName, String passWord, String userRole,
      String realName, String email, String phoneNumber,
      String address) throws SQLException {

    String query = "INSERT INTO USER_INFO "
        + "(UserName, PassWord, Role, Name, Email, Phone, Address) "
        + "VALUES (?, ?, ?, ?, ?, ?, ?)";

    try (PreparedStatement myStmt = dbConnect.prepareStatement(query)) {
      myStmt.setString(1, userName);
      myStmt.setString(2, passWord);
      myStmt.setString(3, userRole);
      myStmt.setString(4, realName);
      myStmt.setString(5, email);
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

  // Identifies the account by oldEmail.
  public void editUser(
      String oldEmail, String newUserName, String newPassWord,
      String newRealName, String newEmail, String newPhoneNumber,
      String newAddress) {

    try {
      String query = "UPDATE USER_INFO "
          + "SET UserName = ?, PassWord = ?, Name = ?, "
          + "Email = ?, Phone = ?, Address = ? WHERE Email = ?";

      PreparedStatement myStmt = dbConnect.prepareStatement(query);

      myStmt.setString(1, newUserName);
      myStmt.setString(2, newPassWord);
      myStmt.setString(3, newRealName);
      myStmt.setString(4, newEmail);
      myStmt.setString(5, newPhoneNumber);
      myStmt.setString(6, newAddress);
      myStmt.setString(7, oldEmail);

      myStmt.executeUpdate();
      myStmt.close();
    } catch (SQLException ex) {
      ex.printStackTrace();
    }
  }

  // Changes flight details without changing FlightID.
  public void editFlight(
      String flightId, String newDestination, String newDepartureDate,
      String newDepartureTime, String newDuration, String newArrivalTime,
      String newAirline, String newPrice) {

    try {
      String query = "UPDATE FLIGHT_LISTINGS "
          + "SET Destination = ?, DepartureDate = ?, DepartureTime = ?, "
          + "Duration = ?, ArrivalTime = ?, Airline = ?, Price = ? "
          + "WHERE FlightID = ?";

      PreparedStatement myStmt = dbConnect.prepareStatement(query);

      myStmt.setString(1, newDestination);
      myStmt.setString(2, newDepartureDate);
      myStmt.setString(3, newDepartureTime);
      myStmt.setString(4, newDuration);
      myStmt.setString(5, newArrivalTime);
      myStmt.setString(6, newAirline);
      myStmt.setString(7, newPrice);
      myStmt.setString(8, flightId);

      myStmt.executeUpdate();
      myStmt.close();
    } catch (SQLException ex) {
      ex.printStackTrace();
    }
  }

  public void deleteUser(String email) {
    try {
      String query = "DELETE FROM USER_INFO WHERE Email = ?";
      PreparedStatement myStmt = dbConnect.prepareStatement(query);

      myStmt.setString(1, email);
      myStmt.execute();
      myStmt.close();
    } catch (SQLException ex) {
      ex.printStackTrace();
    }
  }

  public void deleteFlight(String flightId) {
    try {
      String query = "DELETE FROM FLIGHT_LISTINGS WHERE FlightID = ?";
      PreparedStatement myStmt = dbConnect.prepareStatement(query);

      myStmt.setString(1, flightId);
      myStmt.execute();
      myStmt.close();
    } catch (SQLException ex) {
      ex.printStackTrace();
    }
  }

  // for retrieving personal user info by email, returns new Customer object
  // returns null if exception caught or no user
  public Customer searchUser(String email) {
    String query = "SELECT CustomerID, Name, Email, Phone "
        + "FROM USER_INFO WHERE Email = ?";

    try (PreparedStatement myStmt = dbConnect.prepareStatement(query)) {
      myStmt.setString(1, email);

      try (ResultSet results = myStmt.executeQuery()) {
        if (results.next()) {
          return new Customer(
              results.getInt("CustomerID"),
              results.getString("Name"),
              results.getString("Email"),
              results.getString("Phone"));
        }
      }
    } catch (SQLException ex) {
      ex.printStackTrace();
    }

    return null;
  }

  public ArrayList<String> searchFlight(String destinationKey, String date) {
    ArrayList<String> flights = new ArrayList<>();
    try {
      String query = "SELECT * FROM FLIGHT_LISTINGS WHERE Destination LIKE ? "
                    + "AND (? IS NULL OR DepartureDate = ?) "
                    + "AND TIMESTAMP(DepartureDate, DepartureTime) > NOW() "
                    + "ORDER BY DepartureDate, DepartureTime";
      
      PreparedStatement myStmt = dbConnect.prepareStatement(query);
      myStmt.setString(1, "%" + destinationKey + "%");
      myStmt.setString(2, date);
      myStmt.setString(3, date);
      ResultSet results = myStmt.executeQuery();

      while (results.next()) {
        String flightId = results.getString("FlightID");
        String destination = results.getString("Destination");
        String departureDate = results.getString("DepartureDate");
        String departureTime = results.getString("DepartureTime");
        String duration = results.getString("Duration");
        String arrivalTime = results.getString("ArrivalTime");
        String airline = results.getString("Airline");
        String price = results.getString("Price");

        flights.add(flightId);
        flights.add(destination);
        flights.add(departureDate);
        flights.add(departureTime);
        flights.add(duration);
        flights.add(arrivalTime);
        flights.add(airline);
        flights.add(price);
      }
      myStmt.close();
    } catch (SQLException ex) {
      ex.printStackTrace();
    }
    return flights;
  }

  // Returns the role if valid, or null if invalid.
  public String validateLogin(String email, String passWord) {
    try {
      String query = "SELECT Role FROM USER_INFO "
          + "WHERE Email = ? AND PassWord = ?";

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

  // Load this person's profile.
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

  // Update profile without changing role or password.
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