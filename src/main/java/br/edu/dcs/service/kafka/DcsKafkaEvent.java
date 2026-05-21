package br.edu.dcs.service.kafka;

import java.time.Instant;

/**
 * Evento Kafka publicado pelo DCS para outros serviços.
 * Serializado como JSON via Jackson.
 *
 * Tópicos:
 *  - dcs.bsm.events     : BSM/BPM/BUM — IATA Res. 753 (bagagem)
 *  - dcs.checkin.events : Check-in e cancelamento de check-in
 *  - dcs.boarding.events: Embarque de passageiro e fechamento de embarque
 *  - dcs.flight.events  : Mudanças de status de voo
 */
public class DcsKafkaEvent {

    public enum EventType {
        // BSM — IATA Res. 753
        BSM_CHECKIN_ACCEPTANCE,
        BSM_LOADED_TO_AIRCRAFT,
        BSM_TRANSFER_DELIVERY,
        BSM_FINAL_DELIVERY,
        BSM_PROBLEM_REPORT,
        BSM_UPDATE,
        // Check-in
        CHECKIN_COMPLETED,
        CHECKIN_CANCELLED,
        // Boarding
        PASSENGER_BOARDED,
        BOARDING_CLOSED,
        // Flight
        FLIGHT_STATUS_CHANGED,
        FLIGHT_DEPARTED
    }

    private final String    eventId;
    private final EventType eventType;
    private final String    flightNumber;
    private final String    passengerId;
    private final String    tagNumber;      // bag tag (BSM events)
    private final String    seatNumber;
    private final String    payload;        // JSON adicional
    private final Instant   timestamp;
    private final String    station;        // código IATA do aeroporto/estação

    private DcsKafkaEvent(Builder b) {
        this.eventId      = b.eventId;
        this.eventType    = b.eventType;
        this.flightNumber = b.flightNumber;
        this.passengerId  = b.passengerId;
        this.tagNumber    = b.tagNumber;
        this.seatNumber   = b.seatNumber;
        this.payload      = b.payload;
        this.timestamp    = b.timestamp;
        this.station      = b.station;
    }

    public String    getEventId()      { return eventId; }
    public EventType getEventType()    { return eventType; }
    public String    getFlightNumber() { return flightNumber; }
    public String    getPassengerId()  { return passengerId; }
    public String    getTagNumber()    { return tagNumber; }
    public String    getSeatNumber()   { return seatNumber; }
    public String    getPayload()      { return payload; }
    public Instant   getTimestamp()    { return timestamp; }
    public String    getStation()      { return station; }

    public static class Builder {
        private String    eventId   = java.util.UUID.randomUUID().toString();
        private EventType eventType;
        private String    flightNumber;
        private String    passengerId;
        private String    tagNumber;
        private String    seatNumber;
        private String    payload;
        private Instant   timestamp = Instant.now();
        private String    station   = "GRU";

        public Builder(EventType eventType) { this.eventType = eventType; }
        public Builder flightNumber(String f) { this.flightNumber = f; return this; }
        public Builder passengerId(String p)  { this.passengerId = p; return this; }
        public Builder tagNumber(String t)    { this.tagNumber = t; return this; }
        public Builder seatNumber(String s)   { this.seatNumber = s; return this; }
        public Builder payload(String p)      { this.payload = p; return this; }
        public Builder station(String s)      { this.station = s; return this; }
        public DcsKafkaEvent build()          { return new DcsKafkaEvent(this); }
    }
}
