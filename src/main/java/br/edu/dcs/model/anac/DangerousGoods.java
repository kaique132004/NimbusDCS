package br.edu.dcs.model.anac;

import java.time.LocalDateTime;

/**
 * Declaração de Artigos Perigosos.
 * Base: ANAC IS-175.00 / IATA Dangerous Goods Regulations (DGR).
 */
public class DangerousGoods {
    /** Classes IATA DGR (IS-175) */
    public enum IataClass {
        CLASS_1("1", "Explosivos"),
        CLASS_2("2", "Gases"),
        CLASS_3("3", "Líquidos Inflamáveis"),
        CLASS_4("4", "Sólidos Inflamáveis"),
        CLASS_5("5", "Substâncias Oxidantes e Peróxidos Orgânicos"),
        CLASS_6("6", "Substâncias Tóxicas e Infecciosas"),
        CLASS_7("7", "Material Radioativo"),
        CLASS_8("8", "Corrosivos"),
        CLASS_9("9", "Substâncias e Artigos Perigosos Diversos");

        private final String code;
        private final String description;
        IataClass(String c, String d) { this.code = c; this.description = d; }
        public String getCode() { return code; }
        public String getDescription() { return description; }
        @Override public String toString() { return code + " - " + description; }
    }

    private Long id;
    private String passengerId;
    private String flightNumber;
    private boolean declared;
    private IataClass iataClass;
    private String unNumber;        // Número ONU
    private String properName;      // Nome apropriado de embarque
    private String quantity;
    private String packagingGroup;  // I, II, III
    private boolean approved;
    private String approvedBy;
    private LocalDateTime declaredAt;

    public DangerousGoods(String passengerId, String flightNumber, boolean declared) {
        this.passengerId = passengerId;
        this.flightNumber = flightNumber;
        this.declared = declared;
        this.declaredAt = LocalDateTime.now();
    }

    // Getters & Setters
    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getPassengerId() { return passengerId; }
    public String getFlightNumber() { return flightNumber; }
    public boolean isDeclared() { return declared; }
    public IataClass getIataClass() { return iataClass; }
    public void setIataClass(IataClass c) { this.iataClass = c; }
    public String getUnNumber() { return unNumber; }
    public void setUnNumber(String n) { this.unNumber = n; }
    public String getProperName() { return properName; }
    public void setProperName(String n) { this.properName = n; }
    public String getQuantity() { return quantity; }
    public void setQuantity(String q) { this.quantity = q; }
    public String getPackagingGroup() { return packagingGroup; }
    public void setPackagingGroup(String g) { this.packagingGroup = g; }
    public boolean isApproved() { return approved; }
    public void setApproved(boolean approved) { this.approved = approved; }
    public String getApprovedBy() { return approvedBy; }
    public void setApprovedBy(String approvedBy) { this.approvedBy = approvedBy; }
    public LocalDateTime getDeclaredAt() { return declaredAt; }
}
