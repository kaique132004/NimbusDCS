package br.edu.dcs.service;

import br.edu.dcs.model.*;
import br.edu.dcs.model.anac.PrmAssistance;
import br.edu.dcs.repository.*;
import br.edu.dcs.service.anac.AnacComplianceService;
import br.edu.dcs.service.anac.PrmService;
import br.edu.dcs.service.anac.WeightBalanceService;
import br.edu.dcs.service.bsm.BsmService;
import br.edu.dcs.service.kafka.KafkaProducerService;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * Container de dependências da aplicação.
 * Dados de demonstração usam códigos genéricos (sem branding de CIA específica).
 * Em produção, as CIAs são configuradas via AirlineConfigService + banco de dados.
 */
public class AppContext {

    // ── Repositórios ──────────────────────────────────────────────────────
    public final FlightRepository       flightRepo       = new FlightRepository();
    public final PassengerRepository    passengerRepo    = new PassengerRepository();
    public final BaggageRepository      baggageRepo      = new BaggageRepository();
    public final BoardingPassRepository boardingPassRepo = new BoardingPassRepository();

    // ── Serviços de configuração ──────────────────────────────────────────
    public final AircraftConfigService  aircraftConfigService  = new AircraftConfigService();
    public final AirlineConfigService   airlineConfigService   = new AirlineConfigService();

    // ── Serviços core ─────────────────────────────────────────────────────
    public final FlightService    flightService   = new FlightService(flightRepo);
    public final BaggageRulesService baggageRulesService = new BaggageRulesService();
    public final CheckInService   checkInService  = new CheckInService(flightRepo, passengerRepo, boardingPassRepo);
    public final BaggageService   baggageService  = new BaggageService(baggageRepo, boardingPassRepo, baggageRulesService);
    public final BoardingService  boardingService = new BoardingService(flightRepo, boardingPassRepo, passengerRepo);
    public final BoardingRulesService boardingRulesService = new BoardingRulesService(passengerRepo, boardingPassRepo);
    public final UmnrService      umnrService     = new UmnrService(passengerRepo);

    // ── BSM e Kafka ───────────────────────────────────────────────────────
    public final KafkaProducerService kafkaProducer = new KafkaProducerService();
    public final BsmService           bsmService;

    // ── Emissão ───────────────────────────────────────────────────────────
    public final EmissionService emissionService = new EmissionService(boardingPassRepo, baggageRepo, passengerRepo);

    // ── ANAC compliance ───────────────────────────────────────────────────
    public final AnacComplianceService  complianceService    = new AnacComplianceService();
    public final PrmService             prmService           = new PrmService();
    public final WeightBalanceService   weightBalanceService = new WeightBalanceService(baggageRepo, boardingPassRepo);

    public AppContext() {
        // Wira Kafka no BsmService
        bsmService = new BsmService(baggageRepo, boardingPassRepo);
        bsmService.setKafkaProducer(kafkaProducer);

        loadDemoData();
    }

    /**
     * Dados de demonstração com códigos genéricos.
     * Voos usam código "DCS" como operador para demonstração comercial.
     * Em produção: substituir por dados reais do banco de dados.
     */
    private void loadDemoData() {
        LocalDateTime now = LocalDateTime.now();

        // ── Criação dos voos de demonstração ─────────────────────────────
        // Voo 1: A320, check-in aberto
        Flight f1 = flightService.createFlight("DCS101", "DCS", "GRU", "GIG",
                now.plusHours(2), "320", 150);
        f1.setGate("C12");
        applyAircraftAndRules(f1);
        flightService.openCheckIn("DCS101");

        // Voo 2: B737-800, aguardando abertura
        Flight f2 = flightService.createFlight("DCS202", "DCS", "GRU", "BSB",
                now.plusHours(4), "73H", 140);
        f2.setGate("B07");
        applyAircraftAndRules(f2);

        // Voo 3: E195, em embarque
        Flight f3 = flightService.createFlight("DCS303", "DCS", "VCP", "SSA",
                now.plusHours(1), "E95", 118);
        f3.setGate("A03");
        applyAircraftAndRules(f3);
        flightService.openCheckIn("DCS303");
        flightService.openBoarding("DCS303", "A03");

        // Voo 4: A321, internacional
        Flight f4 = flightService.createFlight("DCS404", "DCS", "GRU", "LIS",
                now.plusHours(6), "321", 185);
        f4.setGate("D01");
        f4.setInternational(true);
        applyAircraftAndRules(f4);

        // Voo 5: demonstração de limite de pax (B737 com restrição a 79 pax — operador "XX")
        Flight f5 = flightService.createFlight("XX001", "XX", "CGH", "SDU",
                now.plusHours(3), "73H", 79);
        f5.setGate("E05");
        AirlineBusinessRules rulesXx = airlineConfigService.findWithFallback("XX", "73H", 79);
        aircraftConfigService.find("73H").ifPresent(cfg -> {
            // Aplica AircraftConfig mas mantém limite de 79 pax da CIA
            f5.setAircraftConfig(cfg);
        });
        f5.setBusinessRules(rulesXx);
        flightService.openCheckIn("XX001");

        // ── Passageiros de demonstração ───────────────────────────────────
        Passenger p1 = new Passenger("P001", "SILVA",    "JOAO",   "12345678901", "CPF",        "BR", "ABC123", "9572345678901");
        p1.setDateOfBirth(LocalDate.of(1985, 3, 15));
        p1.setEmail("joao.silva@email.com");
        p1.setPhone("+55 11 99999-0001");

        Passenger p2 = new Passenger("P002", "SANTOS",   "MARIA",  "98765432100", "CPF",        "BR", "DEF456", "9572345678902");
        p2.setDateOfBirth(LocalDate.of(1990, 7, 22));

        Passenger p3 = new Passenger("P003", "COSTA",    "PEDRO",  "AB123456",    "PASSAPORTE", "BR", "GHI789", "9572345678903");
        p3.setDateOfBirth(LocalDate.of(1978, 11, 3));

        Passenger p4 = new Passenger("P004", "OLIVEIRA", "ANA",    "11122233344", "CPF",        "BR", "JKL012", "9572345678904");
        p4.setDateOfBirth(LocalDate.of(1995, 1, 30));
        p4.setPrm(true);
        p4.setPrmType("WCHR");

        Passenger p5 = new Passenger("P005", "FERREIRA", "CARLOS", "55566677788", "CPF",        "BR", "MNO345", "9572345678905");
        p5.setDateOfBirth(LocalDate.of(1982, 9, 14));

        // UMNR de demonstração (criança de 8 anos)
        Passenger p6 = new Passenger("P006", "ALMEIDA",  "LUCAS",  "44455566677", "CPF",        "BR", "PQR678", "9572345678906");
        p6.setDateOfBirth(LocalDate.of(2016, 5, 10)); // ~8 anos em 2024
        UmnrInfo umnr = new UmnrInfo("P006", LocalDate.of(2016, 5, 10),
                "ROBERTO ALMEIDA", "+55 11 98888-0001", "PAI",
                "CLAUDIA ALMEIDA", "+55 21 97777-0001", "MÃE",
                false, "Menor viaja pelo primeiro voo solo.");
        p6.setUmnrInfo(umnr);

        checkInService.addPassenger(p1);
        checkInService.addPassenger(p2);
        checkInService.addPassenger(p3);
        checkInService.addPassenger(p4);
        checkInService.addPassenger(p5);
        checkInService.addPassenger(p6);
        umnrService.register(umnr);

        // ── Check-in DCS101 ───────────────────────────────────────────────
        AirlineBusinessRules rules1 = f1.getBusinessRules();
        checkInService.checkIn("DCS101", "P001", "14A");
        checkInService.checkIn("DCS101", "P002", "14B");
        checkInService.checkIn("DCS101", "P006", "8C"); // UMNR

        // Bagagens DCS101
        Baggage bag1 = baggageService.addBaggage("DCS101", "P001", 23.0, rules1);
        Baggage bag2 = baggageService.addBaggage("DCS101", "P001", 12.5, rules1);
        Baggage bag3 = baggageService.addBaggage("DCS101", "P002", 20.0, rules1);

        bsmService.generateCheckInBsm(bag1.getTagNumber(), "DCS101", "P001");
        bsmService.generateCheckInBsm(bag2.getTagNumber(), "DCS101", "P001");
        bsmService.generateCheckInBsm(bag3.getTagNumber(), "DCS101", "P002");

        // ── Check-in DCS303 (em embarque) ────────────────────────────────
        AirlineBusinessRules rules3 = f3.getBusinessRules();
        checkInService.checkIn("DCS303", "P003", "5C");
        checkInService.checkIn("DCS303", "P004", "5D"); // PRM WCHR

        Baggage bag4 = baggageService.addBaggage("DCS303", "P003", 18.0, rules3);
        bsmService.generateCheckInBsm(bag4.getTagNumber(), "DCS303", "P003");
        boardingService.scanBoardingPass("DCS303", "P003");

        // ── PRM registration ──────────────────────────────────────────────
        prmService.register("P004", "DCS303",
                PrmAssistance.AssistanceCode.WCHR,
                "Cadeira de rodas necessária do portão à aeronave");

        // ── Compliance checks ─────────────────────────────────────────────
        complianceService.checkPassengerDocument(p1, f1);
        complianceService.checkPassengerDocument(p2, f1);
        complianceService.checkCheckInDeadline(p1, f1, false);
    }

    /** Aplica AircraftConfig e AirlineBusinessRules a um voo. */
    public void applyAircraftAndRules(Flight f) {
        aircraftConfigService.find(f.getAircraft()).ifPresent(f::setAircraftConfig);
        AirlineBusinessRules rules = airlineConfigService.findWithFallback(
                f.getAirline(), f.getAircraft(), f.getTotalSeats());
        rules = new AirlineBusinessRules.Builder(
                f.getAirline(), f.getAirline() + " Airlines", f.getAircraft(),
                Math.min(rules.getMaxPassengers(), f.getTotalSeats()))
                .iataNumericPrefix(rules.getIataNumericPrefix())
                .firstClassRows(rules.getFirstClassRows())
                .businessClassRows(rules.getBusinessClassRows())
                .build();
        f.setBusinessRules(rules);
        f.setAirlineName(rules.getAirlineName());
    }
}
