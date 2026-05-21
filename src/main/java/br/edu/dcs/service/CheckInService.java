package br.edu.dcs.service;

import br.edu.dcs.model.*;
import br.edu.dcs.repository.*;

import java.util.List;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicInteger;

public class CheckInService {

    private final FlightRepository       flightRepo;
    private final PassengerRepository    passengerRepo;
    private final BoardingPassRepository boardingPassRepo;
    private final AtomicInteger          seqCounter = new AtomicInteger(1);

    public CheckInService(FlightRepository flightRepo, PassengerRepository passengerRepo,
                          BoardingPassRepository boardingPassRepo) {
        this.flightRepo       = flightRepo;
        this.passengerRepo    = passengerRepo;
        this.boardingPassRepo = boardingPassRepo;
    }

    // ── Check-in principal ────────────────────────────────────────────────

    public BoardingPass checkIn(String flightNumber, String passengerId, String seatNumber) {
        Flight flight = requireFlight(flightNumber);
        checkFlightOpen(flight);

        Passenger passenger = passengerRepo.findById(passengerId)
                .orElseThrow(() -> new IllegalArgumentException("Passageiro não encontrado: " + passengerId));

        if (boardingPassRepo.find(flightNumber, passengerId).isPresent())
            throw new IllegalStateException("Passageiro já realizou check-in neste voo.");

        Seat seat = requireAvailableSeat(flight, seatNumber);
        seat.setPassengerId(passengerId);

        String seq = String.format("%04d", seqCounter.getAndIncrement());
        BoardingPass bp = new BoardingPass(
                passengerId, passenger.getFullName(), flightNumber,
                flight.getOrigin(), flight.getDestination(),
                flight.getScheduledDeparture(), flight.getGate(),
                seatNumber, seat.getSeatClass(), seq, passenger.getPnr()
        );
        boardingPassRepo.save(bp);
        return bp;
    }

    // ── Lookup por sobrenome + PNR / assento / ticket (padrão de CIAs) ───

    /**
     * Busca passageiro por sobrenome + PNR e realiza check-in.
     * Padrão usado por CIAs no balcão: agente digita sobrenome + PNR ou número de assento.
     */
    public BoardingPass checkInByLastNameAndPnr(String flightNumber, String lastName,
                                                  String pnr, String seatNumber) {
        Passenger pax = passengerRepo.findAll().stream()
                .filter(p -> p.getLastName().equalsIgnoreCase(lastName)
                          && p.getPnr().equalsIgnoreCase(pnr))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException(
                        "Passageiro não encontrado: sobrenome '" + lastName + "' + PNR '" + pnr + "'."));
        return checkIn(flightNumber, pax.getId(), seatNumber);
    }

    /**
     * Busca passageiro por sobrenome + número do documento.
     */
    public BoardingPass checkInByLastNameAndDocument(String flightNumber, String lastName,
                                                       String document, String seatNumber) {
        Passenger pax = passengerRepo.findAll().stream()
                .filter(p -> p.getLastName().equalsIgnoreCase(lastName)
                          && p.getDocumentNumber().equalsIgnoreCase(document))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException(
                        "Passageiro não encontrado: sobrenome '" + lastName + "' + documento '" + document + "'."));
        return checkIn(flightNumber, pax.getId(), seatNumber);
    }

    /**
     * Busca passageiro por sobrenome + número do ticket.
     */
    public BoardingPass checkInByLastNameAndTicket(String flightNumber, String lastName,
                                                    String ticketNumber, String seatNumber) {
        Passenger pax = passengerRepo.findAll().stream()
                .filter(p -> p.getLastName().equalsIgnoreCase(lastName)
                          && p.getTicketNumber() != null
                          && p.getTicketNumber().equalsIgnoreCase(ticketNumber))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException(
                        "Passageiro não encontrado: sobrenome '" + lastName + "' + ticket '" + ticketNumber + "'."));
        return checkIn(flightNumber, pax.getId(), seatNumber);
    }

    // ── Desfazer check-in ─────────────────────────────────────────────────

    public void undoCheckIn(String flightNumber, String passengerId) {
        Flight flight = requireFlight(flightNumber);
        BoardingPass bp = boardingPassRepo.find(flightNumber, passengerId)
                .orElseThrow(() -> new IllegalStateException("Passageiro não tem check-in neste voo."));
        if (bp.isBoarded())
            throw new IllegalStateException("Passageiro já embarcou — check-in não pode ser desfeito.");

        Seat seat = flight.findSeat(bp.getSeat());
        if (seat != null) seat.setPassengerId(null);
        boardingPassRepo.remove(flightNumber, passengerId);
    }

    // ── Consultas ─────────────────────────────────────────────────────────

    public List<BoardingPass> getFlightPassengerList(String flightNumber) {
        return boardingPassRepo.findByFlight(flightNumber);
    }

    public Optional<BoardingPass> findCheckIn(String flightNumber, String passengerId) {
        return boardingPassRepo.find(flightNumber, passengerId);
    }

    /** Busca boarding pass por sobrenome + número de assento (para consulta no balcão). */
    public Optional<BoardingPass> findByLastNameAndSeat(String flightNumber,
                                                         String lastName, String seat) {
        return boardingPassRepo.findByFlight(flightNumber).stream()
                .filter(bp -> bp.getSeat().equalsIgnoreCase(seat)
                        && bp.getPassengerName().toUpperCase().startsWith(lastName.toUpperCase()))
                .findFirst();
    }

    public void addPassenger(Passenger p) {
        passengerRepo.save(p);
    }

    // ── Helpers privados ──────────────────────────────────────────────────

    private Flight requireFlight(String flightNumber) {
        return flightRepo.findByNumber(flightNumber)
                .orElseThrow(() -> new IllegalArgumentException("Voo não encontrado: " + flightNumber));
    }

    private void checkFlightOpen(Flight flight) {
        if (flight.getStatus() != FlightStatus.CHECK_IN_OPEN
                && flight.getStatus() != FlightStatus.BOARDING)
            throw new IllegalStateException("Check-in não está aberto para o voo " + flight.getFlightNumber());
    }

    private Seat requireAvailableSeat(Flight flight, String seatNumber) {
        Seat seat = flight.findSeat(seatNumber);
        if (seat == null)
            throw new IllegalArgumentException("Assento " + seatNumber + " não existe neste voo.");
        if (!seat.isAvailable())
            throw new IllegalStateException("Assento " + seatNumber + " já está ocupado.");
        return seat;
    }
}
