package br.edu.dcs.model;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * Regras de negócio de uma companhia aérea para um tipo específico de aeronave.
 *
 * ANAC Res. 400/2016 — direitos do passageiro, franquias de bagagem.
 * IATA AHM 751/752   — regras de embarque, identificação de bagagem.
 *
 * A aeronave pode ter mais assentos físicos do que o permitido por esta regra.
 * Exemplo: Boeing 737 com 189 assentos físicos, mas CIA limita a 79 passageiros.
 */
public class AirlineBusinessRules {

    /** Franquia de bagagem por classe de serviço (Res. 400 Art. 11 / IATA PC/WC). */
    public static class BaggageAllowance {
        private final int freePieces;
        private final double maxWeightKgPerPiece;
        private final double maxLinearCmPerPiece;   // comprimento + largura + altura (ex: 158 cm)
        private final double extraPieceFeeBrl;
        private final double overweightFeePerKgBrl; // cobrança por kg acima do limite

        public BaggageAllowance(int freePieces, double maxWeightKgPerPiece,
                                double maxLinearCmPerPiece, double extraPieceFeeBrl,
                                double overweightFeePerKgBrl) {
            this.freePieces = freePieces;
            this.maxWeightKgPerPiece = maxWeightKgPerPiece;
            this.maxLinearCmPerPiece = maxLinearCmPerPiece;
            this.extraPieceFeeBrl = extraPieceFeeBrl;
            this.overweightFeePerKgBrl = overweightFeePerKgBrl;
        }

        public int    getFreePieces()               { return freePieces; }
        public double getMaxWeightKgPerPiece()       { return maxWeightKgPerPiece; }
        public double getMaxLinearCmPerPiece()       { return maxLinearCmPerPiece; }
        public double getExtraPieceFeeBrl()          { return extraPieceFeeBrl; }
        public double getOverweightFeePerKgBrl()     { return overweightFeePerKgBrl; }

        @Override
        public String toString() {
            return String.format("%d x %.0f kg (máx. %.0f cm) | Extra: R$%.0f/vol | Excesso: R$%.0f/kg",
                    freePieces, maxWeightKgPerPiece, maxLinearCmPerPiece,
                    extraPieceFeeBrl, overweightFeePerKgBrl);
        }
    }

    /** Grupo de embarque — define a ordem de chamada de passageiros no portão. */
    public static class BoardingGroup {
        private final int priority;      // menor = mais cedo (0 = pré-embarque)
        private final String code;       // ex: "PRE", "G1", "G2"
        private final String name;       // ex: "Pré-Embarque"
        private final String description;

        public BoardingGroup(int priority, String code, String name, String description) {
            this.priority = priority;
            this.code = code;
            this.name = name;
            this.description = description;
        }

        public int    getPriority()    { return priority; }
        public String getCode()        { return code; }
        public String getName()        { return name; }
        public String getDescription() { return description; }

        @Override
        public String toString() { return code + " — " + name; }
    }

    // ── Campos ───────────────────────────────────────────────────────────

    private final String airlineCode;        // código IATA 2 letras, ex: "AA", "XX"
    private final String airlineName;        // nome da companhia
    private final String iataNumericPrefix;  // prefixo numérico de 3 dígitos para etiqueta de bagagem
    private final String aircraftType;       // tipo IATA da aeronave, ex: "320", "73H"
    private final int    maxPassengers;      // limite operacional de pax (pode ser < capacidade física)
    private final int    firstClassRows;     // fileiras de 1ª classe (0 se não houver)
    private final int    businessClassRows;  // fileiras de executiva
    private final double handLuggageMaxKg;
    private final int    handLuggageMaxLinearCm;
    private final int    minUmnrAge;
    private final int    maxUmnrAge;
    private final int    checkInDeadlineDomesticMin;  // Res. 400 Art. 11
    private final int    checkInDeadlineIntlMin;
    private final int    boardingDeadlineMin;          // fechar embarque X min antes
    private final Map<SeatClass, BaggageAllowance> baggageAllowances;
    private final List<BoardingGroup> boardingGroups;

    private AirlineBusinessRules(Builder b) {
        this.airlineCode                  = b.airlineCode;
        this.airlineName                  = b.airlineName;
        this.iataNumericPrefix            = b.iataNumericPrefix;
        this.aircraftType                 = b.aircraftType;
        this.maxPassengers                = b.maxPassengers;
        this.firstClassRows               = b.firstClassRows;
        this.businessClassRows            = b.businessClassRows;
        this.handLuggageMaxKg             = b.handLuggageMaxKg;
        this.handLuggageMaxLinearCm       = b.handLuggageMaxLinearCm;
        this.minUmnrAge                   = b.minUmnrAge;
        this.maxUmnrAge                   = b.maxUmnrAge;
        this.checkInDeadlineDomesticMin   = b.checkInDeadlineDomesticMin;
        this.checkInDeadlineIntlMin       = b.checkInDeadlineIntlMin;
        this.boardingDeadlineMin          = b.boardingDeadlineMin;
        this.baggageAllowances            = b.baggageAllowances;
        this.boardingGroups               = b.boardingGroups;
    }

    // ── Getters ──────────────────────────────────────────────────────────

    public String getAirlineCode()               { return airlineCode; }
    public String getAirlineName()               { return airlineName; }
    public String getIataNumericPrefix()         { return iataNumericPrefix; }
    public String getAircraftType()              { return aircraftType; }
    public int    getMaxPassengers()             { return maxPassengers; }
    public int    getFirstClassRows()            { return firstClassRows; }
    public int    getBusinessClassRows()         { return businessClassRows; }
    public double getHandLuggageMaxKg()          { return handLuggageMaxKg; }
    public int    getHandLuggageMaxLinearCm()    { return handLuggageMaxLinearCm; }
    public int    getMinUmnrAge()                { return minUmnrAge; }
    public int    getMaxUmnrAge()                { return maxUmnrAge; }
    public int    getCheckInDeadlineDomesticMin(){ return checkInDeadlineDomesticMin; }
    public int    getCheckInDeadlineIntlMin()    { return checkInDeadlineIntlMin; }
    public int    getBoardingDeadlineMin()       { return boardingDeadlineMin; }
    public List<BoardingGroup> getBoardingGroups() { return boardingGroups; }

    public Map<SeatClass, BaggageAllowance> getBaggageAllowances() { return baggageAllowances; }

    public BaggageAllowance getBaggageAllowance(SeatClass cls) {
        return baggageAllowances.getOrDefault(cls, baggageAllowances.get(SeatClass.ECONOMY));
    }

    public int getTotalFirstClassSeats(int totalColumnsPerRow) {
        return firstClassRows * totalColumnsPerRow;
    }

    public int getTotalBusinessSeats(int totalColumnsPerRow) {
        return businessClassRows * totalColumnsPerRow;
    }

    /** Determina a classe de um assento baseada na fileira. */
    public SeatClass classForRow(int row) {
        if (firstClassRows > 0 && row <= firstClassRows) return SeatClass.FIRST;
        if (row <= firstClassRows + businessClassRows)   return SeatClass.BUSINESS;
        return SeatClass.ECONOMY;
    }

    // ── Builder ──────────────────────────────────────────────────────────

    public static class Builder {
        private final String airlineCode;
        private final String airlineName;
        private final String aircraftType;
        private final int    maxPassengers;
        private String iataNumericPrefix         = "000";
        private int    firstClassRows            = 0;
        private int    businessClassRows         = 3;
        private double handLuggageMaxKg          = 10.0;
        private int    handLuggageMaxLinearCm    = 115;  // 55+40+20 cm
        private int    minUmnrAge                = 5;
        private int    maxUmnrAge                = 14;
        private int    checkInDeadlineDomesticMin = 30;  // Res. 400 Art. 11
        private int    checkInDeadlineIntlMin     = 60;
        private int    boardingDeadlineMin        = 15;
        private Map<SeatClass, BaggageAllowance> baggageAllowances = defaultAllowances();
        private List<BoardingGroup> boardingGroups = defaultGroups();

        public Builder(String airlineCode, String airlineName, String aircraftType, int maxPassengers) {
            this.airlineCode   = airlineCode;
            this.airlineName   = airlineName;
            this.aircraftType  = aircraftType;
            this.maxPassengers = maxPassengers;
        }

        public Builder iataNumericPrefix(String p)          { this.iataNumericPrefix = p; return this; }
        public Builder firstClassRows(int r)                { this.firstClassRows = r; return this; }
        public Builder businessClassRows(int r)             { this.businessClassRows = r; return this; }
        public Builder handLuggageMaxKg(double kg)          { this.handLuggageMaxKg = kg; return this; }
        public Builder handLuggageMaxLinearCm(int cm)       { this.handLuggageMaxLinearCm = cm; return this; }
        public Builder minUmnrAge(int age)                  { this.minUmnrAge = age; return this; }
        public Builder maxUmnrAge(int age)                  { this.maxUmnrAge = age; return this; }
        public Builder checkInDeadlineDomesticMin(int m)    { this.checkInDeadlineDomesticMin = m; return this; }
        public Builder checkInDeadlineIntlMin(int m)        { this.checkInDeadlineIntlMin = m; return this; }
        public Builder boardingDeadlineMin(int m)           { this.boardingDeadlineMin = m; return this; }
        public Builder baggageAllowances(Map<SeatClass, BaggageAllowance> a) { this.baggageAllowances = a; return this; }
        public Builder boardingGroups(List<BoardingGroup> g)                  { this.boardingGroups = g; return this; }

        public AirlineBusinessRules build() { return new AirlineBusinessRules(this); }

        private static Map<SeatClass, BaggageAllowance> defaultAllowances() {
            Map<SeatClass, BaggageAllowance> m = new EnumMap<>(SeatClass.class);
            // Franquias padrão ANAC Res.400 / IATA — doméstico Brasil
            m.put(SeatClass.FIRST,    new BaggageAllowance(3, 32.0, 158.0, 350.0, 55.0));
            m.put(SeatClass.BUSINESS, new BaggageAllowance(2, 32.0, 158.0, 250.0, 45.0));
            m.put(SeatClass.ECONOMY,  new BaggageAllowance(1, 23.0, 158.0, 150.0, 35.0));
            return m;
        }

        private static List<BoardingGroup> defaultGroups() {
            List<BoardingGroup> g = new ArrayList<>();
            g.add(new BoardingGroup(0, "PRE", "Pré-Embarque",
                    "PRM (WCHR/WCHS/WCHC), UMNR, bebê de colo, gestantes"));
            g.add(new BoardingGroup(1, "G1", "Grupo 1 — 1ª Classe",
                    "Passageiros de Primeira Classe"));
            g.add(new BoardingGroup(2, "G2", "Grupo 2 — Executiva",
                    "Passageiros de Classe Executiva"));
            g.add(new BoardingGroup(3, "G3", "Grupo 3 — Eco A",
                    "Econômica, fileiras 1–10 (janela primeiro)"));
            g.add(new BoardingGroup(4, "G4", "Grupo 4 — Eco B",
                    "Econômica, fileiras 11–20 (janela primeiro)"));
            g.add(new BoardingGroup(5, "G5", "Grupo 5 — Eco C",
                    "Econômica, fileiras 21+ (todos os assentos restantes)"));
            return g;
        }
    }
}
