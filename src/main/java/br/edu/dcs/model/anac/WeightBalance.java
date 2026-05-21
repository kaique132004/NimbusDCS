package br.edu.dcs.model.anac;

import java.time.LocalDateTime;

/**
 * Peso e Balanceamento da Aeronave.
 * Base: RBAC 121 Subparte J — §121.693 a §121.707 / RBAC 91.
 * Pesos padrão IATA (Circular de Informação Aeronáutica AIC 21/10).
 */
public class WeightBalance {
    // Pesos padrão IATA/ANAC (kg) — usados quando peso real não disponível
    public static final double STD_ADULT_MALE   = 88.0;
    public static final double STD_ADULT_FEMALE = 70.0;
    public static final double STD_ADULT_AVG    = 84.0;
    public static final double STD_CHILD        = 35.0;
    public static final double STD_INFANT       = 10.0;
    public static final double STD_CARRY_ON     = 6.0;

    private String flightNumber;
    private int paxCount;
    private int childCount;
    private int infantCount;
    private double totalPaxWeight;
    private double totalBagWeight;
    private double cargoWeight;
    private double fuelWeight;

    // Limites MTOW/MZFW da aeronave (kg)
    private double maxTakeoffWeight;
    private double maxZeroFuelWeight;
    private double operatingEmptyWeight;

    // CG (Centro de Gravidade) — % MAC (Mean Aerodynamic Chord)
    private double cgPercentMac;
    private double cgForwardLimit;
    private double cgAftLimit;

    private boolean approved;
    private LocalDateTime calculatedAt;

    // Resultados calculados
    private double zeroFuelWeight;
    private double takeoffWeight;
    private double loadFactor;  // %

    public WeightBalance(String flightNumber) {
        this.flightNumber  = flightNumber;
        this.calculatedAt  = LocalDateTime.now();
    }

    public void calculate() {
        totalPaxWeight = (paxCount * STD_ADULT_AVG) + (childCount * STD_CHILD) + (infantCount * STD_INFANT);
        zeroFuelWeight = operatingEmptyWeight + totalPaxWeight + totalBagWeight + cargoWeight;
        takeoffWeight  = zeroFuelWeight + fuelWeight;
        if (maxTakeoffWeight > 0)
            loadFactor = (takeoffWeight / maxTakeoffWeight) * 100.0;
    }

    public boolean isWithinLimits() {
        return zeroFuelWeight <= maxZeroFuelWeight
                && takeoffWeight <= maxTakeoffWeight
                && cgPercentMac >= cgForwardLimit
                && cgPercentMac <= cgAftLimit;
    }

    public String getFlightNumber() { return flightNumber; }
    public int getPaxCount() { return paxCount; }
    public void setPaxCount(int v) { this.paxCount = v; }
    public int getChildCount() { return childCount; }
    public void setChildCount(int v) { this.childCount = v; }
    public int getInfantCount() { return infantCount; }
    public void setInfantCount(int v) { this.infantCount = v; }
    public double getTotalPaxWeight() { return totalPaxWeight; }
    public void setTotalPaxWeight(double v) { this.totalPaxWeight = v; }
    public double getTotalBagWeight() { return totalBagWeight; }
    public void setTotalBagWeight(double v) { this.totalBagWeight = v; }
    public double getCargoWeight() { return cargoWeight; }
    public void setCargoWeight(double v) { this.cargoWeight = v; }
    public double getFuelWeight() { return fuelWeight; }
    public void setFuelWeight(double v) { this.fuelWeight = v; }
    public double getMaxTakeoffWeight() { return maxTakeoffWeight; }
    public void setMaxTakeoffWeight(double v) { this.maxTakeoffWeight = v; }
    public double getMaxZeroFuelWeight() { return maxZeroFuelWeight; }
    public void setMaxZeroFuelWeight(double v) { this.maxZeroFuelWeight = v; }
    public double getOperatingEmptyWeight() { return operatingEmptyWeight; }
    public void setOperatingEmptyWeight(double v) { this.operatingEmptyWeight = v; }
    public double getCgPercentMac() { return cgPercentMac; }
    public void setCgPercentMac(double v) { this.cgPercentMac = v; }
    public double getCgForwardLimit() { return cgForwardLimit; }
    public void setCgForwardLimit(double v) { this.cgForwardLimit = v; }
    public double getCgAftLimit() { return cgAftLimit; }
    public void setCgAftLimit(double v) { this.cgAftLimit = v; }
    public boolean isApproved() { return approved; }
    public void setApproved(boolean approved) { this.approved = approved; }
    public LocalDateTime getCalculatedAt() { return calculatedAt; }
    public double getZeroFuelWeight() { return zeroFuelWeight; }
    public double getTakeoffWeight() { return takeoffWeight; }
    public double getLoadFactor() { return loadFactor; }
}
