package br.edu.dcs.model.anac;

import java.time.LocalDateTime;

/**
 * Resultado de verificação de conformidade com regulamentação ANAC.
 */
public class ComplianceResult {
    public enum Status { PASS, FAIL, WARNING }

    private String ruleCode;        // ex: "RBAC121.307", "RES400.ART11"
    private String ruleReference;   // descrição completa da norma
    private String entityType;      // FLIGHT | PASSENGER | BAGGAGE
    private String entityId;
    private String flightNumber;
    private Status status;
    private String detail;
    private LocalDateTime checkedAt;

    public ComplianceResult(String ruleCode, String ruleReference, String entityType,
                            String entityId, String flightNumber, Status status, String detail) {
        this.ruleCode      = ruleCode;
        this.ruleReference = ruleReference;
        this.entityType    = entityType;
        this.entityId      = entityId;
        this.flightNumber  = flightNumber;
        this.status        = status;
        this.detail        = detail;
        this.checkedAt     = LocalDateTime.now();
    }

    public boolean isPassed()  { return status == Status.PASS; }
    public boolean isFailed()  { return status == Status.FAIL; }
    public boolean isWarning() { return status == Status.WARNING; }

    public String getRuleCode()       { return ruleCode; }
    public String getRuleReference()  { return ruleReference; }
    public String getEntityType()     { return entityType; }
    public String getEntityId()       { return entityId; }
    public String getFlightNumber()   { return flightNumber; }
    public Status getStatus()         { return status; }
    public String getDetail()         { return detail; }
    public LocalDateTime getCheckedAt() { return checkedAt; }
}
