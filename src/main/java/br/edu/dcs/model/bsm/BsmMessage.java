package br.edu.dcs.model.bsm;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * BSM — Baggage Source Message (IATA Resolution 740 / Res. 753).
 * Formato Type-B telegram conforme IATA AHM (Airport Handling Manual).
 */
public class BsmMessage {
    private Long id;
    private String tagNumber;
    private BsmMessageType messageType;
    private int version;

    // Flight info block
    private String airline;
    private String flightNumber;
    private LocalDate departureDate;
    private String origin;
    private String destination;

    // Passenger info block
    private String passengerName;
    private String pnr;
    private String seat;
    private char seatClass;     // Y=Economy, C=Business, F=First
    private String sequenceNumber;

    // BPM-specific
    private String bpmReason;   // THEFT, DAMAGE, MISSING, FOUND
    private String bpmLocation;

    // Raw message content (IATA Type-B format)
    private String rawMessage;
    private LocalDateTime createdAt;

    public BsmMessage() {}

    // Builder pattern para construção fluente
    public static Builder builder() { return new Builder(); }

    public static class Builder {
        private final BsmMessage m = new BsmMessage();

        public Builder tagNumber(String v)       { m.tagNumber = v; return this; }
        public Builder type(BsmMessageType v)    { m.messageType = v; return this; }
        public Builder version(int v)            { m.version = v; return this; }
        public Builder airline(String v)         { m.airline = v; return this; }
        public Builder flightNumber(String v)    { m.flightNumber = v; return this; }
        public Builder departureDate(LocalDate v){ m.departureDate = v; return this; }
        public Builder origin(String v)          { m.origin = v; return this; }
        public Builder destination(String v)     { m.destination = v; return this; }
        public Builder passengerName(String v)   { m.passengerName = v; return this; }
        public Builder pnr(String v)             { m.pnr = v; return this; }
        public Builder seat(String v)            { m.seat = v; return this; }
        public Builder seatClass(char v)         { m.seatClass = v; return this; }
        public Builder sequenceNumber(String v)  { m.sequenceNumber = v; return this; }
        public Builder bpmReason(String v)       { m.bpmReason = v; return this; }
        public Builder bpmLocation(String v)     { m.bpmLocation = v; return this; }
        public Builder rawMessage(String v)      { m.rawMessage = v; return this; }

        public BsmMessage build() {
            m.createdAt = LocalDateTime.now();
            return m;
        }
    }

    // Getters
    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getTagNumber() { return tagNumber; }
    public BsmMessageType getMessageType() { return messageType; }
    public int getVersion() { return version; }
    public String getAirline() { return airline; }
    public String getFlightNumber() { return flightNumber; }
    public LocalDate getDepartureDate() { return departureDate; }
    public String getOrigin() { return origin; }
    public String getDestination() { return destination; }
    public String getPassengerName() { return passengerName; }
    public String getPnr() { return pnr; }
    public String getSeat() { return seat; }
    public char getSeatClass() { return seatClass; }
    public String getSequenceNumber() { return sequenceNumber; }
    public String getBpmReason() { return bpmReason; }
    public String getBpmLocation() { return bpmLocation; }
    public String getRawMessage() { return rawMessage; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime t) { this.createdAt = t; }
}
