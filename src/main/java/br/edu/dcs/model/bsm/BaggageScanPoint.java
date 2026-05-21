package br.edu.dcs.model.bsm;

/**
 * IATA Resolution 753 — 4 mandatory baggage tracking scan points.
 */
public enum BaggageScanPoint {
    CHECK_IN_ACCEPTANCE("Check-in / Aceitação",      "Ponto 1 - Aceitação no balcão de check-in"),
    LOADED_TO_AIRCRAFT ("Carregamento na Aeronave",  "Ponto 2 - Bagagem carregada na aeronave"),
    TRANSFER_DELIVERY  ("Entrega em Transferência",  "Ponto 3 - Entrega ao passageiro em conexão"),
    FINAL_DELIVERY     ("Entrega Final",             "Ponto 4 - Entrega final ao passageiro no destino");

    private final String label;
    private final String description;

    BaggageScanPoint(String label, String description) {
        this.label = label;
        this.description = description;
    }

    public String getLabel() { return label; }
    public String getDescription() { return description; }
}
