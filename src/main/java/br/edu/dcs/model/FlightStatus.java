package br.edu.dcs.model;

public enum FlightStatus {
    SCHEDULED("Programado"),
    CHECK_IN_OPEN("Check-in Aberto"),
    BOARDING("Embarcando"),
    DEPARTED("Partiu"),
    DELAYED("Atrasado"),
    CANCELLED("Cancelado");

    private final String label;

    FlightStatus(String label) { this.label = label; }

    public String getLabel() { return label; }

    @Override
    public String toString() { return label; }
}
