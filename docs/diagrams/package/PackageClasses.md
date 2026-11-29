# D8 Package Classes

The [package diagram](PKG1_SystemPackages.puml) groups runtime types by layer. The Java source currently uses the unnamed package. Tests and development utilities are outside the runtime grouping.

| Layer | Public classes and interfaces | Package-private classes and interfaces |
| --- | --- | --- |
| Presentation | `Main`, `LoginPanel`, `RegistrationPanel`, `RegistrationPanel.AccountCreator`, `AdminDashboardPanel`, `CustomerDashboardPanel`, `CustomerPanel`, `PaymentPanel`, `PromotionPanel` | `FlightEditorDialog`, `FlightEditorDialog.SaveFlight`, `FlightSearchPanel`, `FlightSearchPanel.FlightSelection`, `BookingHistoryPanel` |
| Business logic | `LoginManager`, `CustomerManager`, `Customer`, `Flight`, `FlightDetails`, `Booking`, `Booking.Status`, `BookingPaymentAccess`, `Payment`, `PaymentManager`, `PaymentStrategy`, `CashPayment`, `CreditCardPayment`, `DebitCardPayment`, `PromotionManager`, `PromotionObserver` | |
| Data | `DatabaseManager`, `UserDao`, `FlightDao`, `BookingDao`, `BookingDao.BookingDetails`, `PaymentDao` | `DatabaseManager.Transaction`, `UserDao.AuthenticatedUser`, `DatabaseBookingPaymentAccess` |
