package br.edu.dcs.model;

import java.time.LocalDate;
import java.time.Period;

/**
 * Informações de Menor Desacompanhado (UMNR — Unaccompanied Minor).
 *
 * IATA SSR UMNR + ANAC / RBAC 121.
 * Regras aplicadas:
 *  - Faixa etária: 5–14 anos (configurável pela CIA via AirlineBusinessRules)
 *  - Responsável necessário em origem E destino
 *  - Pré-embarque obrigatório (Grupo PRE)
 *  - Proibido em fileira de saída de emergência
 *  - Voos de conexão requerem escolta em aeroporto
 */
public class UmnrInfo {

    private final String    passengerId;
    private final LocalDate dateOfBirth;

    // Responsável na origem
    private final String guardianNameOrigin;
    private final String guardianPhoneOrigin;
    private final String guardianRelationOrigin;

    // Responsável no destino
    private final String guardianNameDestination;
    private final String guardianPhoneDestination;
    private final String guardianRelationDestination;

    private final boolean hasConnectingFlight;
    private final String  notes;

    public UmnrInfo(String passengerId, LocalDate dateOfBirth,
                    String guardianNameOrigin, String guardianPhoneOrigin, String guardianRelationOrigin,
                    String guardianNameDestination, String guardianPhoneDestination, String guardianRelationDestination,
                    boolean hasConnectingFlight, String notes) {
        this.passengerId                  = passengerId;
        this.dateOfBirth                  = dateOfBirth;
        this.guardianNameOrigin           = guardianNameOrigin;
        this.guardianPhoneOrigin          = guardianPhoneOrigin;
        this.guardianRelationOrigin       = guardianRelationOrigin;
        this.guardianNameDestination      = guardianNameDestination;
        this.guardianPhoneDestination     = guardianPhoneDestination;
        this.guardianRelationDestination  = guardianRelationDestination;
        this.hasConnectingFlight          = hasConnectingFlight;
        this.notes                        = notes;
    }

    public int getAge() {
        return Period.between(dateOfBirth, LocalDate.now()).getYears();
    }

    public String getPassengerId()                { return passengerId; }
    public LocalDate getDateOfBirth()             { return dateOfBirth; }
    public String getGuardianNameOrigin()         { return guardianNameOrigin; }
    public String getGuardianPhoneOrigin()        { return guardianPhoneOrigin; }
    public String getGuardianRelationOrigin()     { return guardianRelationOrigin; }
    public String getGuardianNameDestination()    { return guardianNameDestination; }
    public String getGuardianPhoneDestination()   { return guardianPhoneDestination; }
    public String getGuardianRelationDestination(){ return guardianRelationDestination; }
    public boolean isHasConnectingFlight()        { return hasConnectingFlight; }
    public String getNotes()                      { return notes; }

    /** Retorna SSR code conforme faixa etária. */
    public String getSsrCode() {
        int age = getAge();
        if (age < 5)  return "UMNR"; // não autorizado — muito jovem
        if (age <= 11) return "UMNR";
        if (age <= 14) return "MFNM"; // unaccompanied minor — borderline
        return "MFNM";
    }

    @Override
    public String toString() {
        return String.format("UMNR | PAX: %s | %d anos | Resp.Origem: %s (%s) | Resp.Destino: %s (%s)",
                passengerId, getAge(),
                guardianNameOrigin, guardianPhoneOrigin,
                guardianNameDestination, guardianPhoneDestination);
    }
}
