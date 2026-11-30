-- Optional fixtures for a fresh development database.
USE FLIGHTMANAGER;

INSERT INTO USER_INFO (UserName, PassWord, Role, Name, Email, Phone, Address)
VALUES
    ('John316', 'VerryBerry@32', 'Member', 'John Doe', 'jd32@gmail.com', '909-293-4486', '28 Grove St. LA'),
    ('ironMaiden', 'fearoftheDARK99', 'Member', 'Bruce Dickinson', 'bruce.dickinson@gmail.com', '388-486-9200', '486 Rolling Gr. LN'),
    ('MalcolmToddHobert', 'YouOweMe24', 'Administrator', 'Malcolm Todd', 'malcolm.t@gmail.com', '212-800-1856', '800 Lones Way LA'),
    ('AgathaAgent', 'AgentPass@7', 'Flight Agent', 'Agatha Reyes', 'agatha.agent@gmail.com', '403-555-0107', '7 Airport Rd. Calgary')
ON DUPLICATE KEY UPDATE UserID = USER_INFO.UserID;

INSERT INTO FLIGHT_LISTINGS
    (FlightID, Origin, Destination, DepartureDate, DepartureTime, Duration, ArrivalTime, Airline, Price, SeatCapacity)
VALUES
    ('BC2611232355', 'Calgary AB', 'Vancouver BC', '2026-11-23', '23:55:00', '01:35:00', '00:30:00', 'WestJet', 203.00, 120),
    ('ON2612071110', 'Calgary AB', 'Toronto ON', '2026-12-07', '11:10:00', '03:35:00', '14:45:00', 'Flair Airlines', 181.00, 120),
    ('NY2701130745', 'Calgary AB', 'New York NY', '2027-01-13', '07:45:00', '04:41:00', '13:26:00', 'Air Canada', 448.00, 120)
ON DUPLICATE KEY UPDATE FlightKey = FLIGHT_LISTINGS.FlightKey;
