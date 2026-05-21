package br.edu.dcs.model;

public class Baggage {
    public enum Status { CHECKED_IN, LOADED, OFFLOADED, MISSING, DAMAGED, FOUND }

    public enum BaggageType {
        NORMAL("Normal"),
        SPORTS("Equipamento Esportivo"),
        OVERSIZED("Fora de Medida"),
        FRAGILE("Frágil"),
        VALUABLE("Objeto de Valor"),
        LIVE_ANIMAL("Animal Vivo"),
        UNACCOMPANIED("Bagagem Desacompanhada");

        private final String label;
        BaggageType(String label) { this.label = label; }
        public String getLabel() { return label; }
    }

    private String tagNumber;
    private String passengerId;
    private String flightNumber;
    private double weightKg;
    private Status status;
    private BaggageType baggageType;
    private boolean overweight;    // acima do limite da franquia
    private boolean extraPiece;    // além das peças gratuitas
    private double  extraFeeBrl;   // taxa cobrada (0 se gratuito)
    private String  description;

    public Baggage(String tagNumber, String passengerId, String flightNumber, double weightKg) {
        this.tagNumber    = tagNumber;
        this.passengerId  = passengerId;
        this.flightNumber = flightNumber;
        this.weightKg     = weightKg;
        this.status       = Status.CHECKED_IN;
        this.baggageType  = BaggageType.NORMAL;
    }

    public String       getTagNumber()          { return tagNumber; }
    public String       getPassengerId()         { return passengerId; }
    public String       getFlightNumber()        { return flightNumber; }
    public double       getWeightKg()            { return weightKg; }
    public Status       getStatus()              { return status; }
    public void         setStatus(Status s)      { this.status = s; }
    public BaggageType  getBaggageType()         { return baggageType; }
    public void         setBaggageType(BaggageType t) { this.baggageType = t; }
    public boolean      isOverweight()           { return overweight; }
    public void         setOverweight(boolean v) { this.overweight = v; }
    public boolean      isExtraPiece()           { return extraPiece; }
    public void         setExtraPiece(boolean v) { this.extraPiece = v; }
    public double       getExtraFeeBrl()         { return extraFeeBrl; }
    public void         setExtraFeeBrl(double v) { this.extraFeeBrl = v; }
    public String       getDescription()         { return description; }
    public void         setDescription(String d) { this.description = d; }

    public String statusLabel() {
        String base = status.name();
        if (overweight)   base += " [EXCESSO_PESO]";
        if (extraPiece)   base += " [PEÇA_EXTRA]";
        return base;
    }
}
