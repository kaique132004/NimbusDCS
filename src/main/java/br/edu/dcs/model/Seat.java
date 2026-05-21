package br.edu.dcs.model;

public class Seat {
    private String number;
    private SeatClass seatClass;
    private String passengerId;
    private boolean boarded;

    public Seat(String number, SeatClass seatClass) {
        this.number = number;
        this.seatClass = seatClass;
    }

    public boolean isAvailable() { return passengerId == null; }

    public String getNumber() { return number; }
    public SeatClass getSeatClass() { return seatClass; }
    public String getPassengerId() { return passengerId; }
    public void setPassengerId(String passengerId) { this.passengerId = passengerId; }
    public boolean isBoarded() { return boarded; }
    public void setBoarded(boolean boarded) { this.boarded = boarded; }
}
