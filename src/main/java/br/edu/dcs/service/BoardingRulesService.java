package br.edu.dcs.service;

import br.edu.dcs.model.*;
import br.edu.dcs.repository.BoardingPassRepository;
import br.edu.dcs.repository.PassengerRepository;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

/**
 * Serviço de regras de embarque.
 *
 * ANAC Res. 280/2013 — PRM (Pessoas com Mobilidade Reduzida): pré-embarque
 * ANAC Res. 400/2016 — Embarque prioritário, fechamento de embarque
 * RBAC 121 §121.586   — Ordem de embarque e zonas
 * IATA AHM 562        — Sequência de embarque (grupos)
 *
 * Ordem de chamada (do padrão IATA):
 *   0. PRÉ-EMBARQUE: PRM (WCHR/WCHS/WCHC), UMNR, bebê de colo, gestantes
 *   1. Grupo 1:  1ª Classe (fileiras 1-N)
 *   2. Grupo 2:  Executiva
 *   3. Grupo 3:  Econômica janela fileiras traseiras
 *   4. Grupo 4:  Econômica meio fileiras traseiras
 *   5. Grupo 5:  Restante
 */
public class BoardingRulesService {

    private final PassengerRepository   paxRepo;
    private final BoardingPassRepository bpRepo;

    public BoardingRulesService(PassengerRepository paxRepo, BoardingPassRepository bpRepo) {
        this.paxRepo = paxRepo;
        this.bpRepo  = bpRepo;
    }

    // ── Grupo de embarque ─────────────────────────────────────────────────

    /**
     * Determina o grupo de embarque de um passageiro com base nas regras da CIA.
     * Retorna o código do grupo (ex: "PRE", "G1", "G2", etc.)
     */
    public String determineBoardingGroup(BoardingPass bp, Passenger pax,
                                          AirlineBusinessRules rules) {
        // Pré-embarque: PRM, UMNR, infantLap
        if (pax != null && pax.requiresPreBoarding()) return "PRE";

        // Classe
        switch (bp.getSeatClass()) {
            case FIRST:    return "G1";
            case BUSINESS: return "G2";
            default:       break;
        }

        // Econômica: divide por fileiras
        int row = extractRow(bp.getSeat());
        int totalRows = getTotalRows(bp.getFlightNumber(), rules);

        if (row <= Math.min(10, totalRows / 3))       return "G3";
        if (row <= Math.min(20, (totalRows * 2) / 3)) return "G4";
        return "G5";
    }

    /** Verifica se passageiro está na fileira de saída de emergência. */
    public boolean isInExitRow(BoardingPass bp, Flight flight) {
        int row = extractRow(bp.getSeat());
        return flight.isExitRow(row);
    }

    /**
     * Valida restrições de assento para embarque.
     * Retorna lista de avisos/violações.
     */
    public List<String> validateSeatRestrictions(BoardingPass bp, Passenger pax, Flight flight) {
        List<String> issues = new ArrayList<>();
        int row = extractRow(bp.getSeat());

        // UMNR não pode estar em fileira de saída de emergência
        if (pax != null && pax.isUmnr() && flight.isExitRow(row)) {
            issues.add("UMNR não pode ser alocado em fileira de saída de emergência (RBAC 121 §121.310).");
        }

        // PRM em WCHC não pode estar em saída de emergência
        if (pax != null && pax.isPrm() && "WCHC".equals(pax.getPrmType()) && flight.isExitRow(row)) {
            issues.add("Passageiro WCHC (cadeira de rodas, sem mobilidade) não pode ocupar fileira de saída (Res.280).");
        }

        // Assento de saída: passageiro deve ser capaz de operar a saída
        if (flight.isExitRow(row)) {
            issues.add("Fileira " + row + " é saída de emergência — passageiro deve ser capaz de operar a saída (RBAC 121 §121.310).");
        }

        return issues;
    }

    /**
     * Gera lista de embarque ordenada por grupo.
     * Retorna a lista de boarding passes ordenada pela sequência de chamada.
     */
    public List<BoardingPass> getOrderedBoardingList(String flightNumber,
                                                      AirlineBusinessRules rules) {
        List<BoardingPass> allBps = bpRepo.findByFlight(flightNumber);
        List<BoardingPass> result = new ArrayList<>(allBps);
        result.sort(Comparator.comparingInt(bp -> {
            Passenger pax = paxRepo.findById(bp.getPassengerId()).orElse(null);
            String grp = determineBoardingGroup(bp, pax, rules);
            return switch (grp) {
                case "PRE" -> 0;
                case "G1"  -> 1;
                case "G2"  -> 2;
                case "G3"  -> 3;
                case "G4"  -> 4;
                default    -> 5;
            };
        }));
        return result;
    }

    /**
     * Verifica se passageiro pode embarcar por sobrenome + assento ou sobrenome + sequência.
     * Suporte a leitores de cartão de embarque no formato da CIA.
     */
    public Optional<BoardingPass> findByLastNameAndSeat(String flightNumber,
                                                         String lastName, String seatNumber) {
        return bpRepo.findByFlight(flightNumber).stream()
                .filter(bp -> bp.getSeat().equalsIgnoreCase(seatNumber)
                        && bp.getPassengerName().toUpperCase()
                               .startsWith(lastName.toUpperCase()))
                .findFirst();
    }

    public Optional<BoardingPass> findByLastNameAndSeq(String flightNumber,
                                                        String lastName, String seqNumber) {
        return bpRepo.findByFlight(flightNumber).stream()
                .filter(bp -> bp.getSequenceNumber().equalsIgnoreCase(seqNumber)
                        && bp.getPassengerName().toUpperCase()
                               .startsWith(lastName.toUpperCase()))
                .findFirst();
    }

    // ── Helpers ───────────────────────────────────────────────────────────

    private int extractRow(String seat) {
        if (seat == null) return 99;
        try {
            return Integer.parseInt(seat.replaceAll("[^0-9]", ""));
        } catch (NumberFormatException e) {
            return 99;
        }
    }

    private int getTotalRows(String flightNumber, AirlineBusinessRules rules) {
        if (rules == null) return 30;
        // Estima linhas baseado no máximo de passageiros
        return (int) Math.ceil((double) rules.getMaxPassengers() / 6);
    }
}
