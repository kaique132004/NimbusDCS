package br.edu.dcs.model.anac;

import java.time.LocalDateTime;

/**
 * Assistência a Passageiro com Mobilidade Reduzida.
 * Base: ANAC Resolução nº 280/2013 e IATA PSCRM (Passenger Services Conference Resolution Manual).
 */
public class PrmAssistance {

    /**
     * Códigos IATA SSR (Special Service Request) para PRM conforme Res. 280.
     */
    public enum AssistanceCode {
        WCHR("WCHR", "Cadeira de Rodas — Pode subir/descer escadas, não percorre longas distâncias"),
        WCHS("WCHS", "Cadeira de Rodas — Não pode subir/descer escadas, percorre curtas distâncias"),
        WCHC("WCHC", "Cadeira de Rodas — Completamente imóvel, necessita assistência total"),
        BLIND("BLND", "Passageiro com Deficiência Visual"),
        DEAF("DEAF", "Passageiro com Deficiência Auditiva"),
        DPNA("DPNA", "Deficiência Mental ou Comportamental — requer acompanhante"),
        MAAS("MAAS", "Assistência Diversa — Meet and Assist"),
        UMNR("UMNR", "Menor Desacompanhado");

        private final String code;
        private final String description;
        AssistanceCode(String code, String description) { this.code = code; this.description = description; }
        public String getCode() { return code; }
        public String getDescription() { return description; }
        @Override public String toString() { return code + " — " + description; }
    }

    private Long id;
    private String passengerId;
    private String flightNumber;
    private AssistanceCode assistanceCode;
    private String description;
    private boolean preBoarded;
    private LocalDateTime preBoardedAt;
    private String equipmentUsed;
    private String notes;
    private LocalDateTime createdAt;

    public PrmAssistance(String passengerId, String flightNumber, AssistanceCode code) {
        this.passengerId    = passengerId;
        this.flightNumber   = flightNumber;
        this.assistanceCode = code;
        this.createdAt      = LocalDateTime.now();
    }

    public void registerPreBoarding() {
        this.preBoarded   = true;
        this.preBoardedAt = LocalDateTime.now();
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getPassengerId() { return passengerId; }
    public String getFlightNumber() { return flightNumber; }
    public AssistanceCode getAssistanceCode() { return assistanceCode; }
    public String getDescription() { return description; }
    public void setDescription(String d) { this.description = d; }
    public boolean isPreBoarded() { return preBoarded; }
    public LocalDateTime getPreBoardedAt() { return preBoardedAt; }
    public String getEquipmentUsed() { return equipmentUsed; }
    public void setEquipmentUsed(String e) { this.equipmentUsed = e; }
    public String getNotes() { return notes; }
    public void setNotes(String n) { this.notes = n; }
    public LocalDateTime getCreatedAt() { return createdAt; }
}
