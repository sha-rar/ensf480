-- Run as a MySQL administrator. For an existing pre-shared-schema database,
-- run UpgradeSharedSchema.sql before applying this file.
CREATE DATABASE IF NOT EXISTS FLIGHTMANAGER;
CREATE USER IF NOT EXISTS 'user'@'localhost' IDENTIFIED BY 'password';
GRANT SELECT, INSERT, UPDATE, DELETE ON FLIGHTMANAGER.* TO 'user'@'localhost';
USE FLIGHTMANAGER;

CREATE TABLE IF NOT EXISTS USER_ROLES (
    RName VARCHAR(30) PRIMARY KEY
) ENGINE=InnoDB;

INSERT INTO USER_ROLES (RName)
VALUES ('Member'), ('Administrator'), ('Guest'), ('Flight Agent')
ON DUPLICATE KEY UPDATE RName = USER_ROLES.RName;

CREATE TABLE IF NOT EXISTS USER_INFO (
    UserID INT AUTO_INCREMENT PRIMARY KEY,
    UserName VARCHAR(255) NOT NULL UNIQUE,
    PassWord VARCHAR(60) NOT NULL,
    Role VARCHAR(30) NOT NULL,
    Name VARCHAR(30) NOT NULL,
    Email VARCHAR(255) NOT NULL UNIQUE,
    Phone VARCHAR(12),
    Address VARCHAR(25),
    FOREIGN KEY (Role) REFERENCES USER_ROLES (RName)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS FLIGHT_LISTINGS (
    FlightKey INT AUTO_INCREMENT PRIMARY KEY,
    FlightID VARCHAR(12) NOT NULL UNIQUE,
    Origin VARCHAR(30),
    Destination VARCHAR(30) NOT NULL,
    DepartureDate DATE NOT NULL,
    DepartureTime TIME NOT NULL,
    Duration TIME,
    ArrivalTime TIME,
    Airline VARCHAR(30) NOT NULL,
    Price DECIMAL(10, 2) NOT NULL CHECK (Price >= 0),
    SeatCapacity INT NOT NULL DEFAULT 0 CHECK (SeatCapacity >= 0),
    Active BOOLEAN NOT NULL DEFAULT TRUE
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS BOOKINGS (
    BookingID VARCHAR(36) PRIMARY KEY,
    CustomerID INT NOT NULL,
    FlightKey INT NOT NULL,
    AmountDue DECIMAL(10, 2) NOT NULL CHECK (AmountDue >= 0),
    Status ENUM('AWAITING_PAYMENT', 'CONFIRMED', 'CANCELLED')
        NOT NULL DEFAULT 'AWAITING_PAYMENT',
    CreatedAt DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (CustomerID) REFERENCES USER_INFO (UserID),
    FOREIGN KEY (FlightKey) REFERENCES FLIGHT_LISTINGS (FlightKey),
    INDEX booking_customer_history (CustomerID, CreatedAt),
    INDEX booking_flight_status (FlightKey, Status)
) ENGINE=InnoDB;

-- The upgrade retains legacy seat labels in BOOKING_INFO. Import reservations
-- with no payment record as awaiting payment, and preserve existing shared bookings.
SET @import_legacy_bookings = IF(
    EXISTS (
        SELECT 1 FROM INFORMATION_SCHEMA.TABLES
        WHERE TABLE_SCHEMA = DATABASE() AND UPPER(TABLE_NAME) = 'BOOKING_INFO'
    ),
    'INSERT INTO BOOKINGS (BookingID, CustomerID, FlightKey, AmountDue)
     SELECT legacy.BookingID, u.UserID, f.FlightKey, f.Price
     FROM BOOKING_INFO legacy
     JOIN USER_INFO u ON u.Email = legacy.CustomerEmail
     JOIN FLIGHT_LISTINGS f ON f.FlightID = legacy.FlightID
     WHERE NOT EXISTS (
         SELECT 1 FROM BOOKINGS b WHERE b.BookingID = legacy.BookingID
     )',
    'DO 0'
);
PREPARE import_legacy_bookings FROM @import_legacy_bookings;
EXECUTE import_legacy_bookings;
DEALLOCATE PREPARE import_legacy_bookings;

CREATE TABLE IF NOT EXISTS PAYMENTS (
    PaymentID INT AUTO_INCREMENT PRIMARY KEY,
    BookingID VARCHAR(36) NOT NULL,
    Amount DECIMAL(10, 2) NOT NULL CHECK (Amount >= 0),
    Method VARCHAR(30) NOT NULL,
    PaidAt DATETIME NOT NULL,
    Status ENUM('SUCCESSFUL') NOT NULL DEFAULT 'SUCCESSFUL',
    FOREIGN KEY (BookingID) REFERENCES BOOKINGS (BookingID),
    INDEX payment_booking_history (BookingID, PaidAt)
) ENGINE=InnoDB;
