package br.edu.dcs.model.bsm;

public enum BsmMessageType {
    BSM("Baggage Source Message"),
    BPM("Baggage Pilfer Message"),
    BUM("Baggage Update Message"),
    BNS("Baggage Not Scanned");

    private final String description;
    BsmMessageType(String d) { this.description = d; }
    public String getDescription() { return description; }
}
