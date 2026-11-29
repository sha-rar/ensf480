-- One-time upgrade from the previous Database/main or Steven schema with Email.
-- Run before FlightManager.sql. Existing rows are preserved.
USE FLIGHTMANAGER;

ALTER TABLE USER_INFO
    DROP PRIMARY KEY,
    ADD COLUMN UserID INT NOT NULL AUTO_INCREMENT PRIMARY KEY FIRST,
    MODIFY COLUMN UserName VARCHAR(255) NOT NULL,
    MODIFY COLUMN Phone VARCHAR(12),
    ADD UNIQUE KEY user_info_username (UserName);

ALTER TABLE FLIGHT_LISTINGS
    DROP PRIMARY KEY,
    ADD COLUMN FlightKey INT NOT NULL AUTO_INCREMENT PRIMARY KEY FIRST,
    ADD UNIQUE KEY flight_listing_code (FlightID),
    ADD COLUMN Origin VARCHAR(30) AFTER FlightID,
    ADD COLUMN SeatCapacity INT NOT NULL DEFAULT 0 CHECK (SeatCapacity >= 0),
    ADD COLUMN Active BOOLEAN NOT NULL DEFAULT TRUE;
