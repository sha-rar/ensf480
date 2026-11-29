public record Flight(int key, FlightDetails details, int availableSeats, boolean active) {
    @Override
    public String toString() {
        String origin = details.origin() == null ? "Origin unknown" : details.origin();
        return details.code() + "  " + origin + " to " + details.destination()
                + "  " + details.departureDate() + " " + details.departureTime()
                + "  (" + availableSeats + "/" + details.seatCapacity() + " seats open)";
    }
}
