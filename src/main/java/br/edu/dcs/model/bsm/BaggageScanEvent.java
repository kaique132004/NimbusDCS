package br.edu.dcs.model.bsm;

import java.time.LocalDateTime;

/** IATA Resolution 753 scan event. */
public class BaggageScanEvent {
    private Long id;
    private String tagNumber;
    private BaggageScanPoint eventType;
    private String location;
    private String flightNumber;
    private String operatorId;
    private String operatorName;
    private String deviceId;
    private Double latitude;
    private Double longitude;
    private LocalDateTime scannedAt;

    public BaggageScanEvent() {}

    public BaggageScanEvent(String tagNumber, BaggageScanPoint eventType, String location,
                             String flightNumber, String operatorName) {
        this.tagNumber    = tagNumber;
        this.eventType    = eventType;
        this.location     = location;
        this.flightNumber = flightNumber;
        this.operatorName = operatorName;
        this.scannedAt    = LocalDateTime.now();
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getTagNumber() { return tagNumber; }
    public BaggageScanPoint getEventType() { return eventType; }
    public String getLocation() { return location; }
    public String getFlightNumber() { return flightNumber; }
    public String getOperatorId() { return operatorId; }
    public void setOperatorId(String v) { this.operatorId = v; }
    public String getOperatorName() { return operatorName; }
    public String getDeviceId() { return deviceId; }
    public void setDeviceId(String v) { this.deviceId = v; }
    public Double getLatitude() { return latitude; }
    public void setLatitude(Double v) { this.latitude = v; }
    public Double getLongitude() { return longitude; }
    public void setLongitude(Double v) { this.longitude = v; }
    public LocalDateTime getScannedAt() { return scannedAt; }
    public void setScannedAt(LocalDateTime t) { this.scannedAt = t; }
}
