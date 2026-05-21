package br.edu.dcs.service;

import br.edu.dcs.model.*;
import br.edu.dcs.repository.*;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

public class BoardingService {

    private final FlightRepository       flightRepo;
    private final BoardingPassRepository boardingPassRepo;
    private final PassengerRepository    paxRepo;

    public BoardingService(FlightRepository flightRepo, BoardingPassRepository boardingPassRepo,
                           PassengerRepository paxRepo) {
        this.flightRepo       = flightRepo;
        this.boardingPassRepo = boardingPassRepo;
        this.paxRepo          = paxRepo;
    }

    // ── Embarque por ID (legado) ─────────────────────────────────────────

    public BoardingPass scanBoardingPass(String flightNumber, String passengerId) {
        Flight flight = requireBoardingFlight(flightNumber);
        BoardingPass bp = boardingPassRepo.find(flightNumber, passengerId)
                .orElseThrow(() -> new IllegalStateException(
                        "Boarding pass não encontrado para passageiro " + passengerId));
        return performBoarding(flight, bp);
    }

    // ── Embarque por sobrenome + assento (padrão CIA) ────────────────────

    /**
     * Embarque identificado por sobrenome + número do assento.
     * Padrão: agente no portão digita sobrenome + assento ao verificar o documento.
     */
    public BoardingPass scanByLastNameAndSeat(String flightNumber, String lastName, String seat) {
        Flight flight = requireBoardingFlight(flightNumber);
        BoardingPass bp = boardingPassRepo.findByFlight(flightNumber).stream()
                .filter(b -> b.getSeat().equalsIgnoreCase(seat)
                        && b.getPassengerName().toUpperCase().startsWith(lastName.toUpperCase()))
                .findFirst()
                .orElseThrow(() -> new IllegalStateException(
                        "Boarding pass não encontrado: sobrenome '" + lastName + "' + assento '" + seat + "'."));
        return performBoarding(flight, bp);
    }

    /**
     * Embarque identificado por sobrenome + número de sequência do boarding pass.
     * Padrão: leitura do código de barras do cartão de embarque.
     */
    public BoardingPass scanByLastNameAndSeq(String flightNumber, String lastName, String seq) {
        Flight flight = requireBoardingFlight(flightNumber);
        BoardingPass bp = boardingPassRepo.findByFlight(flightNumber).stream()
                .filter(b -> b.getSequenceNumber().equalsIgnoreCase(seq)
                        && b.getPassengerName().toUpperCase().startsWith(lastName.toUpperCase()))
                .findFirst()
                .orElseThrow(() -> new IllegalStateException(
                        "Boarding pass não encontrado: sobrenome '" + lastName + "' + seq '" + seq + "'."));
        return performBoarding(flight, bp);
    }

    /**
     * Embarque identificado apenas pelo número de sequência (scan de código de barras).
     * Padrão: leitura automática de QR/barcode no portão.
     */
    public BoardingPass scanBySequence(String flightNumber, String seq) {
        Flight flight = requireBoardingFlight(flightNumber);
        BoardingPass bp = boardingPassRepo.findByFlight(flightNumber).stream()
                .filter(b -> b.getSequenceNumber().equalsIgnoreCase(seq))
                .findFirst()
                .orElseThrow(() -> new IllegalStateException(
                        "Boarding pass não encontrado para sequência: " + seq));
        return performBoarding(flight, bp);
    }

    // ── Lógica central de embarque ────────────────────────────────────────

    private BoardingPass performBoarding(Flight flight, BoardingPass bp) {
        if (bp.isBoarded())
            throw new IllegalStateException("Passageiro já embarcou (seq: " + bp.getSequenceNumber() + ").");

        bp.setBoarded(true);
        bp.setBoardedAt(LocalDateTime.now());

        Seat seat = flight.findSeat(bp.getSeat());
        if (seat != null) seat.setBoarded(true);

        return bp;
    }

    // ── Consultas ─────────────────────────────────────────────────────────

    public List<BoardingPass> getNotBoardedList(String flightNumber) {
        return boardingPassRepo.findByFlight(flightNumber).stream()
                .filter(bp -> !bp.isBoarded())
                .collect(Collectors.toList());
    }

    public List<BoardingPass> getBoardedList(String flightNumber) {
        return boardingPassRepo.findByFlight(flightNumber).stream()
                .filter(BoardingPass::isBoarded)
                .collect(Collectors.toList());
    }

    public int getBoardingCount(String flightNumber) {
        return (int) boardingPassRepo.findByFlight(flightNumber).stream()
                .filter(BoardingPass::isBoarded).count();
    }

    public int getCheckedInCount(String flightNumber) {
        return boardingPassRepo.findByFlight(flightNumber).size();
    }

    /** Busca passageiro por sobrenome para lookup no portão (sem embarcar). */
    public Optional<BoardingPass> findByLastName(String flightNumber, String lastName) {
        return boardingPassRepo.findByFlight(flightNumber).stream()
                .filter(b -> b.getPassengerName().toUpperCase().startsWith(lastName.toUpperCase()))
                .findFirst();
    }

    // ── Helpers ───────────────────────────────────────────────────────────

    private Flight requireBoardingFlight(String flightNumber) {
        Flight f = flightRepo.findByNumber(flightNumber)
                .orElseThrow(() -> new IllegalArgumentException("Voo não encontrado: " + flightNumber));
        if (f.getStatus() != FlightStatus.BOARDING)
            throw new IllegalStateException("Embarque não está aberto para o voo " + flightNumber);
        return f;
    }
}
