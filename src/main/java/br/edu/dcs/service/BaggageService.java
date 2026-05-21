package br.edu.dcs.service;

import br.edu.dcs.model.Baggage;
import br.edu.dcs.model.SeatClass;
import br.edu.dcs.repository.BaggageRepository;
import br.edu.dcs.repository.BoardingPassRepository;
import br.edu.dcs.model.AirlineBusinessRules;
import br.edu.dcs.model.BoardingPass;

import java.util.List;
import java.util.concurrent.atomic.AtomicLong;

public class BaggageService {

    private final BaggageRepository       repo;
    private final BoardingPassRepository   boardingPassRepo;
    private final BaggageRulesService      rulesService;
    private final AtomicLong               tagCounter = new AtomicLong(1000000001L);

    public BaggageService(BaggageRepository repo, BoardingPassRepository boardingPassRepo,
                          BaggageRulesService rulesService) {
        this.repo            = repo;
        this.boardingPassRepo = boardingPassRepo;
        this.rulesService    = rulesService;
    }

    /**
     * Registra bagagem com validação das regras da CIA.
     * Aplica taxa se excesso de peso ou peça extra.
     *
     * @param flightNumber  número do voo
     * @param passengerId   ID do passageiro
     * @param weightKg      peso em kg
     * @param rules         regras da CIA (null = usa padrões IATA)
     */
    public Baggage addBaggage(String flightNumber, String passengerId, double weightKg,
                               AirlineBusinessRules rules) {
        BoardingPass bp = boardingPassRepo.find(flightNumber, passengerId)
                .orElseThrow(() -> new IllegalStateException(
                        "Passageiro não tem check-in no voo " + flightNumber));

        // Conta peças já registradas para este passageiro neste voo
        int pieceIndex = (int) repo.findByPassenger(passengerId).stream()
                .filter(b -> b.getFlightNumber().equals(flightNumber))
                .count();

        SeatClass seatClass = bp.getSeatClass();

        Baggage b = new Baggage(String.valueOf(tagCounter.getAndIncrement()),
                passengerId, flightNumber, weightKg);

        // Valida e aplica regras se disponíveis
        if (rules != null) {
            BaggageRulesService.BaggageValidationResult result =
                    rulesService.validate(weightKg, pieceIndex, seatClass, rules);

            if (!result.isAccepted()) {
                throw new IllegalStateException("Bagagem rejeitada: " +
                        String.join("; ", result.getViolations()));
            }

            AirlineBusinessRules.BaggageAllowance allowance = rules.getBaggageAllowance(seatClass);
            boolean isExtra = pieceIndex >= allowance.getFreePieces();
            boolean isOver  = weightKg > allowance.getMaxWeightKgPerPiece();

            b.setExtraPiece(isExtra);
            b.setOverweight(isOver);
            b.setExtraFeeBrl(result.getTotalFeeBrl());
        }

        repo.save(b);
        return b;
    }

    /** Compatibilidade com código legado sem regras da CIA. */
    public Baggage addBaggage(String flightNumber, String passengerId, double weightKg) {
        return addBaggage(flightNumber, passengerId, weightKg, null);
    }

    public Baggage findByTag(String tag) {
        return repo.findByTag(tag)
                .orElseThrow(() -> new IllegalArgumentException("Bagagem não encontrada: " + tag));
    }

    public List<Baggage> getFlightBaggage(String flightNumber) {
        return repo.findByFlight(flightNumber);
    }

    public List<Baggage> getPassengerBaggage(String passengerId) {
        return repo.findByPassenger(passengerId);
    }

    public List<Baggage> getPassengerBaggageOnFlight(String passengerId, String flightNumber) {
        return repo.findByPassenger(passengerId).stream()
                .filter(b -> b.getFlightNumber().equals(flightNumber))
                .toList();
    }

    public void updateStatus(String tag, Baggage.Status status) {
        Baggage b = findByTag(tag);
        b.setStatus(status);
    }

    public double getTotalWeight(String flightNumber) {
        return repo.findByFlight(flightNumber).stream().mapToDouble(Baggage::getWeightKg).sum();
    }

    /** Calcula total de taxas de bagagem para um passageiro num voo. */
    public double getTotalFeesForPassenger(String passengerId, String flightNumber) {
        return repo.findByPassenger(passengerId).stream()
                .filter(b -> b.getFlightNumber().equals(flightNumber))
                .mapToDouble(Baggage::getExtraFeeBrl)
                .sum();
    }
}
