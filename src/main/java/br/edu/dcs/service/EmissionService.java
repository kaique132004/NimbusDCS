package br.edu.dcs.service;

import br.edu.dcs.model.Baggage;
import br.edu.dcs.model.BoardingPass;
import br.edu.dcs.model.SeatClass;
import br.edu.dcs.repository.BaggageRepository;
import br.edu.dcs.repository.BoardingPassRepository;
import br.edu.dcs.repository.PassengerRepository;

import java.time.temporal.ChronoField;
import java.util.List;

/**
 * Gera dados de emissão de Boarding Pass (BCBP IATA Res. 792 v7)
 * e Etiqueta de Bagagem (IATA Resolution 740 / AHM 751).
 */
public class EmissionService {

    /**
     * Prefixos numéricos IATA para etiqueta de bagagem (Res. 740).
     * Registrado via AirlineBusinessRules.iataNumericPrefix para cada CIA.
     * Fallback: "000" para CIAs não cadastradas.
     */
    private static final String DEFAULT_AIRLINE_PREFIX = "000";

    private final BoardingPassRepository bpRepo;
    private final BaggageRepository bagRepo;
    private final PassengerRepository paxRepo;

    public EmissionService(BoardingPassRepository bpRepo, BaggageRepository bagRepo,
                           PassengerRepository paxRepo) {
        this.bpRepo  = bpRepo;
        this.bagRepo = bagRepo;
        this.paxRepo = paxRepo;
    }

    // ── BCBP — Bar Coded Boarding Pass (IATA Res. 792 v7) ─────────────

    /**
     * Gera a string BCBP conforme IATA Resolution 792 v7.
     *
     * Estrutura do campo obrigatório (Item M):
     *  [1]  Format code          1  "M"
     *  [2]  # of legs            1  "1"
     *  [3]  Passenger name      20  "SILVA/JOAO          "
     *  [4]  E-ticket indicator   1  "E"
     *  [5]  Origin IATA          3  "GRU"
     *  [6]  Destination IATA     3  "GIG"
     *  [7]  Operating carrier    3  "LA "
     *  [8]  Flight number        5  "3456 "
     *  [9]  Date of flight       3  Julian day 3-digit
     *  [10] Compartment code     1  "Y"/"C"/"F"
     *  [11] Seat number          4  "014A"
     *  [12] Check-in seq. no.    5  "00001"
     *  [13] Passenger status     1  "0" (checked-in)
     *  [14] Variable field size  2  "00" (sem campos condicionais)
     */
    public String generateBcbpString(BoardingPass bp) {
        String name  = padRight(bp.getPassengerName().replace("/", "/"), 20);
        String pnr   = padRight(bp.getPnr(), 7);
        String orig  = bp.getOrigin();
        String dest  = bp.getDestination();
        String carr  = padRight(extractAirline(bp.getFlightNumber()), 3);
        String fnum  = padLeft(extractFlightNumber(bp.getFlightNumber()), 5);
        String jdate = String.format("%03d", bp.getDeparture().getDayOfYear());
        char   cls   = classChar(bp.getSeatClass());
        String seat  = padLeft(bp.getSeat().replaceAll("[^0-9A-Za-z]", ""), 4);
        String seq   = padLeft(bp.getSequenceNumber(), 5);

        return "M1" + name + "E" + pnr + orig + dest + carr + fnum + jdate + cls + seat + seq + "000";
    }

    /**
     * Gera o texto de exibição do Boarding Pass no formato IATA AHM (legível).
     */
    public String generateBoardingPassText(BoardingPass bp) {
        String line = "═".repeat(54);
        String thin = "─".repeat(54);
        return  line + "\n" +
                "  BOARDING PASS / CARTÃO DE EMBARQUE\n" +
                thin + "\n" +
                String.format("  %-28s  VOO: %s%n", bp.getPassengerName(), bp.getFlightNumber()) +
                String.format("  DE: %-4s   PARA: %-4s   DATA: %s%n",
                        bp.getOrigin(), bp.getDestination(),
                        bp.getDeparture().toLocalDate()) +
                String.format("  PARTIDA: %-6s  GATE: %-6s  ASSENTO: %s%n",
                        bp.getDeparture().toLocalTime().toString().substring(0,5),
                        bp.getGate() != null ? bp.getGate() : "---",
                        bp.getSeat()) +
                String.format("  CLASSE: %-20s  SEQ: %s%n",
                        bp.getSeatClass().getLabel(), bp.getSequenceNumber()) +
                String.format("  PNR: %-8s%n", bp.getPnr()) +
                thin + "\n" +
                "  EMBARQUE ATÉ 20 MIN ANTES DA PARTIDA\n" +
                "  IATA BCBP Res.792 v7 | " + generateBcbpString(bp).substring(0, 20) + "...\n" +
                line;
    }

    // ── Bag Tag — IATA Resolution 740 / AHM 751 ──────────────────────

    /**
     * Gera os dados completos de uma etiqueta de bagagem IATA Res.740.
     *
     * Formato license plate: [prefixo_cia_3d][serial_7d] = 10 dígitos.
     * Exemple LATAM: 057 + 1234567 = 0571234567
     */
    public BagTagData generateBagTag(Baggage bag, BoardingPass bp, int bagNumber, int totalBags) {
        String prefix  = DEFAULT_AIRLINE_PREFIX;
        String serial  = String.format("%07d", Long.parseLong(bag.getTagNumber()) % 10_000_000L);
        String licensePlate = prefix + serial;

        return new BagTagData(
                licensePlate,
                bp.getPassengerName(),
                bp.getFlightNumber(),
                bp.getOrigin(),
                bp.getDestination(),
                bp.getDeparture().toLocalDate().toString(),
                bp.getSeat(),
                bp.getPnr(),
                String.format("%d/%d", bagNumber, totalBags),
                String.format("%.1f KG", bag.getWeightKg()),
                bag.getTagNumber()
        );
    }

    public String generateBagTagText(BagTagData t) {
        String line = "█".repeat(42);
        String thin = "─".repeat(42);
        return  line + "\n" +
                "  ETIQUETA DE BAGAGEM / BAG TAG\n" +
                "  IATA Resolution 740 / AHM 751\n" +
                thin + "\n" +
                String.format("  DESTINO: %-6s  VOO: %-10s%n", t.destination(), t.flightNumber()) +
                String.format("  DATA: %-12s  ASSENTO: %s%n", t.departureDate(), t.seat()) +
                String.format("  PAX: %-28s%n", t.passengerName()) +
                String.format("  PNR: %-8s   PESO: %s%n", t.pnr(), t.weight()) +
                String.format("  VOLUMES: %-6s%n", t.bagCount()) +
                thin + "\n" +
                String.format("  ║ LICENSE PLATE: %s ║%n", t.licensePlate()) +
                "  ▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓\n" +
                "  [BARCODE Code128: " + t.licensePlate() + "]\n" +
                line;
    }

    /** Busca boarding pass e gera dados de tag para todas as bagagens do passageiro no voo. */
    public List<BagTagData> generateAllTagsForPassenger(String flightNumber, String passengerId) {
        BoardingPass bp = bpRepo.find(flightNumber, passengerId)
                .orElseThrow(() -> new IllegalStateException("Boarding pass não encontrado."));
        List<Baggage> bags = bagRepo.findByPassenger(passengerId).stream()
                .filter(b -> b.getFlightNumber().equals(flightNumber))
                .toList();
        if (bags.isEmpty())
            throw new IllegalStateException("Nenhuma bagagem registrada para este passageiro no voo.");

        var result = new java.util.ArrayList<BagTagData>();
        for (int i = 0; i < bags.size(); i++)
            result.add(generateBagTag(bags.get(i), bp, i + 1, bags.size()));
        return result;
    }

    // ── Helpers ───────────────────────────────────────────────────────

    private String extractAirline(String fn) {
        if (fn == null) return "";
        int i = 0;
        while (i < fn.length() && !Character.isDigit(fn.charAt(i))) i++;
        return fn.substring(0, i).toUpperCase();
    }

    private String extractFlightNumber(String fn) {
        if (fn == null) return "";
        int i = 0;
        while (i < fn.length() && !Character.isDigit(fn.charAt(i))) i++;
        return fn.substring(i);
    }

    private char classChar(SeatClass sc) {
        return switch (sc) {
            case FIRST    -> 'F';
            case BUSINESS -> 'C';
            default       -> 'Y';
        };
    }

    private String padRight(String s, int len) {
        if (s == null) s = "";
        if (s.length() >= len) return s.substring(0, len);
        return s + " ".repeat(len - s.length());
    }

    private String padLeft(String s, int len) {
        if (s == null) s = "";
        if (s.length() >= len) return s.substring(s.length() - len);
        return "0".repeat(len - s.length()) + s;
    }

    /** DTO de dados da etiqueta de bagagem. */
    public record BagTagData(
            String licensePlate,
            String passengerName,
            String flightNumber,
            String origin,
            String destination,
            String departureDate,
            String seat,
            String pnr,
            String bagCount,
            String weight,
            String rawTagNumber
    ) {}
}
