package br.edu.dcs.service.bsm;

import br.edu.dcs.model.Baggage;
import br.edu.dcs.model.BoardingPass;
import br.edu.dcs.model.bsm.BaggageScanEvent;
import br.edu.dcs.model.bsm.BaggageScanPoint;
import br.edu.dcs.model.bsm.BsmMessage;
import br.edu.dcs.model.bsm.BsmMessageType;
import br.edu.dcs.repository.BaggageRepository;
import br.edu.dcs.repository.BoardingPassRepository;
import br.edu.dcs.service.kafka.DcsKafkaEvent;
import br.edu.dcs.service.kafka.KafkaProducerService;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Orquestra geração, parse, armazenamento de BSMs e scan events IATA Res. 753.
 * Publica eventos no Kafka (opcional) quando configurado.
 */
public class BsmService {

    private final BaggageRepository      baggageRepo;
    private final BoardingPassRepository  bpRepo;
    private final BsmGenerator            generator = new BsmGenerator();
    private final BsmParser               parser    = new BsmParser();
    private KafkaProducerService          kafka;    // injetado opcionalmente

    private final List<BsmMessage>        bsmLog    = new ArrayList<>();
    private final List<BaggageScanEvent>  scanLog   = new ArrayList<>();
    private final Map<String, List<BaggageScanEvent>> scansByTag = new LinkedHashMap<>();

    public BsmService(BaggageRepository baggageRepo, BoardingPassRepository bpRepo) {
        this.baggageRepo = baggageRepo;
        this.bpRepo      = bpRepo;
    }

    public void setKafkaProducer(KafkaProducerService kafka) {
        this.kafka = kafka;
    }

    // ── BSM Generation ────────────────────────────────────────────────────

    /** Gera e armazena BSM ao registrar bagagem no check-in. Publica no Kafka. */
    public BsmMessage generateCheckInBsm(String tagNumber, String flightNumber, String passengerId) {
        Baggage bag = baggageRepo.findByTag(tagNumber)
                .orElseThrow(() -> new IllegalArgumentException("Bagagem não encontrada: " + tagNumber));
        BoardingPass bp = bpRepo.find(flightNumber, passengerId)
                .orElseThrow(() -> new IllegalStateException("Boarding pass não encontrado."));

        BsmMessage msg = generator.generateBsm(bag, bp);
        bsmLog.add(msg);

        // Scan point 1 — IATA Res. 753
        BaggageScanEvent scan = recordScan(tagNumber, BaggageScanPoint.CHECK_IN_ACCEPTANCE,
                "Balcão " + flightNumber, flightNumber, "AGENTE-CI");

        // Publica no Kafka
        if (kafka != null) {
            kafka.publishBsm(new DcsKafkaEvent.Builder(DcsKafkaEvent.EventType.BSM_CHECKIN_ACCEPTANCE)
                    .flightNumber(flightNumber)
                    .passengerId(passengerId)
                    .tagNumber(tagNumber)
                    .payload(msg.getRawMessage())
                    .build());
        }

        return msg;
    }

    /** Gera BPM para bagagem extraviada/avariada. Publica no Kafka. */
    public BsmMessage generateBpm(String tagNumber, String flightNumber, String passengerId,
                                   String reason, String location) {
        Baggage bag = baggageRepo.findByTag(tagNumber)
                .orElseThrow(() -> new IllegalArgumentException("Bagagem não encontrada: " + tagNumber));
        BoardingPass bp = bpRepo.find(flightNumber, passengerId)
                .orElseThrow(() -> new IllegalStateException("Boarding pass não encontrado."));

        BsmMessage msg = generator.generateBpm(bag, bp, reason, location);
        bsmLog.add(msg);

        if (kafka != null) {
            kafka.publishBsm(new DcsKafkaEvent.Builder(DcsKafkaEvent.EventType.BSM_PROBLEM_REPORT)
                    .flightNumber(flightNumber)
                    .passengerId(passengerId)
                    .tagNumber(tagNumber)
                    .payload(msg.getRawMessage())
                    .build());
        }

        return msg;
    }

    /** Gera BUM ao atualizar status da bagagem. Publica no Kafka. */
    public BsmMessage generateBum(String tagNumber, String flightNumber, String passengerId,
                                   String newStatus) {
        Baggage bag = baggageRepo.findByTag(tagNumber)
                .orElseThrow(() -> new IllegalArgumentException("Bagagem não encontrada: " + tagNumber));
        BoardingPass bp = bpRepo.find(flightNumber, passengerId)
                .orElseThrow(() -> new IllegalStateException("Boarding pass não encontrado."));

        BsmMessage msg = generator.generateBum(bag, bp, newStatus);
        bsmLog.add(msg);

        if (kafka != null) {
            kafka.publishBsm(new DcsKafkaEvent.Builder(DcsKafkaEvent.EventType.BSM_UPDATE)
                    .flightNumber(flightNumber)
                    .passengerId(passengerId)
                    .tagNumber(tagNumber)
                    .payload(msg.getRawMessage())
                    .build());
        }

        return msg;
    }

    /** Registra carregamento na aeronave (Scan point 2 — Res. 753). Publica no Kafka. */
    public BaggageScanEvent recordLoadedToAircraft(String tagNumber, String flightNumber, String operator) {
        BaggageScanEvent e = recordScan(tagNumber, BaggageScanPoint.LOADED_TO_AIRCRAFT,
                "Porão / " + flightNumber, flightNumber, operator);

        if (kafka != null) {
            kafka.publishBsm(new DcsKafkaEvent.Builder(DcsKafkaEvent.EventType.BSM_LOADED_TO_AIRCRAFT)
                    .flightNumber(flightNumber)
                    .tagNumber(tagNumber)
                    .build());
        }
        return e;
    }

    // ── BSM Parse ─────────────────────────────────────────────────────────

    public BsmMessage parseAndStore(String rawText) {
        BsmMessage msg = parser.parse(rawText);
        bsmLog.add(msg);
        return msg;
    }

    // ── IATA Resolution 753 — Scan Points ────────────────────────────────

    public BaggageScanEvent recordScan(String tagNumber, BaggageScanPoint point,
                                        String location, String flightNumber, String operator) {
        BaggageScanEvent event = new BaggageScanEvent(tagNumber, point, location, flightNumber, operator);
        scanLog.add(event);
        scansByTag.computeIfAbsent(tagNumber, k -> new ArrayList<>()).add(event);

        Baggage.Status newStatus = switch (point) {
            case LOADED_TO_AIRCRAFT  -> Baggage.Status.LOADED;
            case TRANSFER_DELIVERY   -> Baggage.Status.LOADED;
            case FINAL_DELIVERY      -> Baggage.Status.LOADED;
            default                  -> null;
        };
        if (newStatus != null)
            baggageRepo.findByTag(tagNumber).ifPresent(b -> b.setStatus(newStatus));

        return event;
    }

    public Map<BaggageScanPoint, Boolean> getTrackingStatus(String tagNumber) {
        List<BaggageScanEvent> events = scansByTag.getOrDefault(tagNumber, List.of());
        Map<BaggageScanPoint, Boolean> status = new LinkedHashMap<>();
        for (BaggageScanPoint p : BaggageScanPoint.values())
            status.put(p, events.stream().anyMatch(e -> e.getEventType() == p));
        return status;
    }

    // ── Queries ───────────────────────────────────────────────────────────

    public List<BsmMessage>       getAllMessages()              { return new ArrayList<>(bsmLog); }
    public List<BsmMessage>       getByFlight(String flight)   {
        return bsmLog.stream().filter(m -> flight.equalsIgnoreCase(m.getFlightNumber()))
                .collect(Collectors.toList());
    }
    public List<BsmMessage>       getByType(BsmMessageType t)  {
        return bsmLog.stream().filter(m -> m.getMessageType() == t).collect(Collectors.toList());
    }
    public List<BaggageScanEvent> getScansByTag(String tag)    {
        return new ArrayList<>(scansByTag.getOrDefault(tag, List.of()));
    }
    public List<BaggageScanEvent> getAllScans()                 { return new ArrayList<>(scanLog); }
}
