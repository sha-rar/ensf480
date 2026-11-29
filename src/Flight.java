public record Flight(int key, FlightDetails details, int availableSeats, boolean active) {
    @Override
    public String toString() {
        return details.itinerary() + "  (" + availableSeats + "/" + details.seatCapacity() + " seats open)";
    }
}
