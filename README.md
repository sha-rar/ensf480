# ENSF 480 — Term Project (Group 23)
## How to Run the project
### compile:
- javac -d bin -cp lib/mysql-connector-j-26.10.0.jar src/*.java database/*.java
### run:
- java -cp "bin;lib/mysql-connector-j-26.10.0.jar" Main
- ### Run the compiled JAR

Keep `FlightManager.jar` and the `lib/` folder in the project root. Start MySQL, then run:

```bat
java -cp "FlightManager.jar;lib/*" Main
```

## Group Members
* Paolo Abad (30243706 | paolo.abad@ucalgary.ca)
* Sarvesh Vettrivelan (30242015 | sarvesh.vettrivelan@ucalgary.ca)
* Sharar Masud (30205753 | sharar.masud@ucalgary.ca)
* Steven Wu (30250197 | steven.wu@ucalgary.ca)


 ## Project Overview

The Flight Reservation Application is a standalone, single-user Java desktop application. It simulates flight booking and administration while applying object-oriented design and domain-driven design concepts. The application opens with a login screen and displays the dashboard according to the user's role.

| Role | Implemented capabilities |
| --- | --- |
| Customer | Register, manage their own profile, search flights, create bookings, view booking history, change or cancel eligible bookings, make simulated payments, and view promotions. |
| Flight Agent | View customer information, assist with booking changes, cancellations and payments, and view flight schedules. |
| System Administrator | Add, update, and remove flights. |

### Customer bookings

Sign in as a customer and open **Browse Flights** to search, view flight details, and book a seat. **My Bookings** shows your booking history and lets you pay for a pending booking, change its flight, or cancel it. Leaving checkout keeps the booking pending so you can pay later.

## Requirements

- Search by origin, destination, date, and airline. Display seat availability, flight times, and prices.
- Create, modify, and cancel reservations. Generate booking confirmations and retain booking history.
- Add, view, update, and remove customer profiles.
- Simulate payments and store payment records locally.
- Show customers a promotion on the first day of each month. The implementation rubric allows an in-app message.
- Persist application data locally using SQLite or MySQL.

## Architecture
| Layer | Responsibility |
| --- | --- |
| Presentation | Java GUI, role selection, and user input. |
| Business logic | Domain entities and operations for flights, customers, reservations, and payments. |
| Data | Local database access and persistence. |

## Deliverables

### Design document

- [Administrator flight scenarios](docs/design/admin-flight-scenarios.html)
- State transition diagrams for the [system](docs/diagrams/state/images/ST1_System.png), [payment](docs/diagrams/state/images/ST2_Payment.png), [reservation](docs/diagrams/state/images/ST3_Reservation.png), and [flight](docs/diagrams/state/images/ST4_Flight.png)
- [Package diagram](docs/diagrams/package/images/PKG1_SystemPackages.png) and [class table](docs/diagrams/package/PackageClasses.md)

## Setup

Requires Java 25 to run the included JAR and MySQL 8.0 or later.

Run these scripts in MySQL Workbench as an administrator:

1. `database/FlightManager.sql`
2. `database/DemoData.sql`

For an older database without `UserID` and `FlightKey`, run `database/UpgradeSharedSchema.sql` once first.

Default database connection:
- URL: `jdbc:mysql://localhost:3306/FLIGHTMANAGER`
- Username: `user`
- Password: `password`

Keep MySQL running, then use the compile and run commands above.

### Demo Accounts

| Role | Email | Password |
| --- | --- | --- |
| Customer | jd32@gmail.com | VerryBerry@32 |
| Administrator | malcolm.t@gmail.com | YouOweMe24 |
| Flight Agent | agatha.agent@gmail.com | AgentPass@7 |
## Course References

- Course project instructions and rubrics are included in `docs/term-project-guidelines/`.
