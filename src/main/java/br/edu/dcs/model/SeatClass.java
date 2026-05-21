package br.edu.dcs.model;

public enum SeatClass {
    FIRST("Primeira Classe"),
    BUSINESS("Executiva"),
    ECONOMY("Econômica");

    private final String label;
    SeatClass(String label) { this.label = label; }
    public String getLabel() { return label; }
    @Override public String toString() { return label; }
}
