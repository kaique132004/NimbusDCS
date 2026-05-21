package br.edu.dcs.model;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class Flight {
    private String flightNumber;
    private String airline;        // código IATA de 2 letras
    private String airlineName;    // nome legível
    private String origin;
    private String destination;
    private LocalDateTime scheduledDeparture;
    private LocalDateTime actualDeparture;
    private String gate;
    private String aircraft;       // tipo IATA, ex: "320", "73H"
    private int totalSeats;        // máximo operacional (pode ser < capacidade física)
    private FlightStatus status;
    private List<Seat> seats;
    private AircraftConfig aircraftConfig;
    private AirlineBusinessRules businessRules;
    private boolean international;

    public Flight(String flightNumber, String airline, String origin, String destination,
                  LocalDateTime scheduledDeparture, String aircraft, int totalSeats) {
        this.flightNumber       = flightNumber;
        this.airline            = airline;
        this.airlineName        = airline; // sobrescrito pelo serviço quando disponível
        this.origin             = origin;
        this.destination        = destination;
        this.scheduledDeparture = scheduledDeparture;
        this.aircraft           = aircraft;
        this.totalSeats         = totalSeats;
        this.status             = FlightStatus.SCHEDULED;
        this.seats              = new ArrayList<>();
        initializeSeats(aircraft, totalSeats);
    }

    /**
     * Inicializa assentos usando AircraftConfig e AirlineBusinessRules quando disponíveis.
     * Caso contrário usa layout padrão baseado no nome do tipo de aeronave.
     *
     * Regra crítica: se a CIA limita a N passageiros, apenas N assentos são ativos;
     * os demais são gerados mas marcados como bloqueados pela CIA.
     */
    private void initializeSeats(String aircraftType, int maxOpSeats) {
        seats.clear();

        if (aircraftConfig != null) {
            initFromAircraftConfig(maxOpSeats);
        } else {
            initLegacy(aircraftType, maxOpSeats);
        }
    }

    private void initFromAircraftConfig(int maxOpSeats) {
        int[] colLayout   = aircraftConfig.getColumnLayout();
        String[] colLabels = aircraftConfig.columnLabels();
        int physRows      = aircraftConfig.getPhysicalRows();
        int colsPerRow    = aircraftConfig.totalColumnsPerRow();

        // Limita assentos ao máximo operacional (regra de negócio da CIA)
        int opRows = (int) Math.ceil((double) maxOpSeats / colsPerRow);
        if (opRows > physRows) opRows = physRows;

        int count = 0;
        for (int r = 1; r <= opRows && count < maxOpSeats; r++) {
            SeatClass cls = (businessRules != null)
                    ? businessRules.classForRow(r)
                    : defaultClassForRow(r, opRows);
            for (int c = 0; c < colsPerRow && count < maxOpSeats; c++) {
                seats.add(new Seat(r + colLabels[c], cls));
                count++;
            }
        }
        this.totalSeats = count;
    }

    private void initLegacy(String aircraftType, int maxSeats) {
        int[] colLayout   = inferColumnLayout(aircraftType);
        String[] labels   = buildColLabels(colLayout.length);
        int colsPerRow    = colLayout.length;
        int rows          = (int) Math.ceil((double) maxSeats / colsPerRow);

        int count = 0;
        for (int r = 1; r <= rows && count < maxSeats; r++) {
            for (int c = 0; c < colsPerRow && count < maxSeats; c++) {
                SeatClass cls = defaultClassForRow(r, rows);
                seats.add(new Seat(r + labels[c], cls));
                count++;
            }
        }
    }

    private SeatClass defaultClassForRow(int row, int totalRows) {
        if (row <= 2)                         return SeatClass.FIRST;
        if (row <= Math.max(3, totalRows / 6)) return SeatClass.BUSINESS;
        return SeatClass.ECONOMY;
    }

    private int[] inferColumnLayout(String type) {
        if (type == null) return new int[]{3, 3};
        String t = type.toUpperCase();
        if (t.contains("E19") || t.contains("E17") || t.contains("E175") || t.contains("E190") || t.contains("E195"))
            return new int[]{2, 2};
        if (t.contains("A380") || t.contains("388"))
            return new int[]{3, 4, 3};
        if (t.contains("B777") || t.contains("77"))
            return new int[]{3, 3, 3};
        return new int[]{3, 3};
    }

    private String[] buildColLabels(int count) {
        String[] all = {"A","B","C","D","E","F","G","H","J","K"};
        String[] r = new String[count];
        for (int i = 0; i < count; i++) r[i] = all[i];
        return r;
    }

    /** Reinicializa assentos após configurar aircraftConfig e/ou businessRules. */
    public void rebuildSeats() {
        int maxOp = (businessRules != null)
                ? Math.min(businessRules.getMaxPassengers(),
                    aircraftConfig != null ? aircraftConfig.getPhysicalCapacity() : totalSeats)
                : totalSeats;
        initializeSeats(aircraft, maxOp);
        this.totalSeats = seats.size();
    }

    public Seat findSeat(String seatNumber) {
        return seats.stream().filter(s -> s.getNumber().equalsIgnoreCase(seatNumber)).findFirst().orElse(null);
    }

    public long countCheckedIn() {
        return seats.stream().filter(s -> s.getPassengerId() != null).count();
    }

    public long countBoarded() {
        return seats.stream().filter(Seat::isBoarded).count();
    }

    public boolean isExitRow(int row) {
        if (aircraftConfig != null) return aircraftConfig.isExitRow(row);
        int totalRows = totalSeats / (aircraft != null && aircraft.toUpperCase().contains("E1") ? 4 : 6);
        return row == 1 || row == totalRows || row == totalRows / 3 || row == (totalRows * 2) / 3;
    }

    // ── Getters / Setters ─────────────────────────────────────────────────

    public String          getFlightNumber()        { return flightNumber; }
    public String          getAirline()              { return airline; }
    public void            setAirline(String a)      { this.airline = a; }
    public String          getAirlineName()          { return airlineName; }
    public void            setAirlineName(String n)  { this.airlineName = n; }
    public String          getOrigin()               { return origin; }
    public String          getDestination()          { return destination; }
    public LocalDateTime   getScheduledDeparture()   { return scheduledDeparture; }
    public LocalDateTime   getActualDeparture()      { return actualDeparture; }
    public void            setActualDeparture(LocalDateTime t) { this.actualDeparture = t; }
    public String          getGate()                 { return gate; }
    public void            setGate(String gate)      { this.gate = gate; }
    public String          getAircraft()             { return aircraft; }
    public int             getTotalSeats()            { return totalSeats; }
    public FlightStatus    getStatus()               { return status; }
    public void            setStatus(FlightStatus s) { this.status = s; }
    public List<Seat>      getSeats()                { return seats; }
    public boolean         isInternational()          { return international; }
    public void            setInternational(boolean i){ this.international = i; }

    public AircraftConfig getAircraftConfig()        { return aircraftConfig; }
    public void setAircraftConfig(AircraftConfig cfg) {
        this.aircraftConfig = cfg;
        rebuildSeats();
    }

    public AirlineBusinessRules getBusinessRules()    { return businessRules; }
    public void setBusinessRules(AirlineBusinessRules rules) {
        this.businessRules = rules;
        rebuildSeats();
    }
}
