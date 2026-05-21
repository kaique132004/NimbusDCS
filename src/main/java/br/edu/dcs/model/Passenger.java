package br.edu.dcs.model;

import java.time.LocalDate;
import java.time.Period;

public class Passenger {
    private String id;
    private String lastName;
    private String firstName;
    private String documentNumber;
    private String documentType;
    private String nationality;
    private String pnr;
    private String ticketNumber;
    private String frequentFlyerNumber;
    private boolean infantLap;
    private boolean prm;
    private String prmType;       // SSR code: WCHR, WCHS, WCHC, BLND, DEAF, etc.
    private String email;
    private String phone;
    private LocalDate dateOfBirth;
    private boolean umnr;
    private UmnrInfo umnrInfo;

    public Passenger(String id, String lastName, String firstName, String documentNumber,
                     String documentType, String nationality, String pnr, String ticketNumber) {
        this.id = id;
        this.lastName = lastName;
        this.firstName = firstName;
        this.documentNumber = documentNumber;
        this.documentType = documentType;
        this.nationality = nationality;
        this.pnr = pnr;
        this.ticketNumber = ticketNumber;
    }

    /** Retorna a idade em anos. Null-safe se dateOfBirth não foi definido. */
    public int getAge() {
        if (dateOfBirth == null) return -1;
        return Period.between(dateOfBirth, LocalDate.now()).getYears();
    }

    public String getFullName() { return lastName + "/" + firstName.toUpperCase(); }

    // ── Standard getters / setters ───────────────────────────────────────
    public String getId()                 { return id; }
    public String getLastName()           { return lastName; }
    public String getFirstName()          { return firstName; }
    public String getDocumentNumber()     { return documentNumber; }
    public String getDocumentType()       { return documentType; }
    public String getNationality()        { return nationality; }
    public String getPnr()                { return pnr; }
    public String getTicketNumber()       { return ticketNumber; }
    public String getFrequentFlyerNumber(){ return frequentFlyerNumber; }
    public void   setFrequentFlyerNumber(String n) { this.frequentFlyerNumber = n; }
    public boolean isInfantLap()          { return infantLap; }
    public void   setInfantLap(boolean v) { this.infantLap = v; }
    public boolean isPrm()                { return prm; }
    public void   setPrm(boolean prm)     { this.prm = prm; }
    public String getPrmType()            { return prmType; }
    public void   setPrmType(String t)    { this.prmType = t; }
    public String getEmail()              { return email; }
    public void   setEmail(String e)      { this.email = e; }
    public String getPhone()              { return phone; }
    public void   setPhone(String p)      { this.phone = p; }
    public LocalDate getDateOfBirth()     { return dateOfBirth; }
    public void setDateOfBirth(LocalDate d){ this.dateOfBirth = d; }
    public boolean isUmnr()               { return umnr; }
    public void   setUmnr(boolean umnr)   { this.umnr = umnr; }
    public UmnrInfo getUmnrInfo()         { return umnrInfo; }
    public void   setUmnrInfo(UmnrInfo u) { this.umnrInfo = u; this.umnr = u != null; }

    /** Pré-embarque obrigatório se PRM, UMNR ou bebê de colo. */
    public boolean requiresPreBoarding() {
        return prm || umnr || infantLap;
    }
}
