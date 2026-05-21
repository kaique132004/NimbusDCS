package br.edu.dcs.model;

import java.time.LocalDateTime;

public class BoardingPass {
    private String passengerId;
    private String passengerName;
    private String flightNumber;
    private String origin;
    private String destination;
    private LocalDateTime departure;
    private String gate;
    private String seat;
    private SeatClass seatClass;
    private String sequenceNumber;
    private String pnr;
    private boolean boarded;
    private LocalDateTime boardedAt;

    public BoardingPass(String passengerId, String passengerName, String flightNumber,
                        String origin, String destination, LocalDateTime departure,
                        String gate, String seat, SeatClass seatClass,
                        String sequenceNumber, String pnr) {
        this.passengerId = passengerId;
        this.passengerName = passengerName;
        this.flightNumber = flightNumber;
        this.origin = origin;
        this.destination = destination;
        this.departure = departure;
        this.gate = gate;
        this.seat = seat;
        this.seatClass = seatClass;
        this.sequenceNumber = sequenceNumber;
        this.pnr = pnr;
    }

    public String getPassengerId() { return passengerId; }
    public String getPassengerName() { return passengerName; }
    public String getFlightNumber() { return flightNumber; }
    public String getOrigin() { return origin; }
    public String getDestination() { return destination; }
    public LocalDateTime getDeparture() { return departure; }
    public String getGate() { return gate; }
    public String getSeat() { return seat; }
    public SeatClass getSeatClass() { return seatClass; }
    public String getSequenceNumber() { return sequenceNumber; }
    public String getPnr() { return pnr; }
    public boolean isBoarded() { return boarded; }
    public void setBoarded(boolean boarded) { this.boarded = boarded; }
    public LocalDateTime getBoardedAt() { return boardedAt; }
    public void setBoardedAt(LocalDateTime t) { this.boardedAt = t; }
}
