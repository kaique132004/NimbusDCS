package br.edu.dcs.service;

import br.edu.dcs.model.Flight;
import br.edu.dcs.model.FlightStatus;
import br.edu.dcs.repository.FlightRepository;

import java.time.LocalDateTime;
import java.util.List;

public class FlightService {
    private final FlightRepository repo;

    public FlightService(FlightRepository repo) {
        this.repo = repo;
    }

    public Flight createFlight(String number, String airline, String origin, String destination,
                               LocalDateTime departure, String aircraft, int seats) {
        if (repo.findByNumber(number).isPresent())
            throw new IllegalArgumentException("Voo " + number + " já existe.");
        Flight f = new Flight(number, airline, origin, destination, departure, aircraft, seats);
        repo.save(f);
        return f;
    }

    public Flight getFlight(String number) {
        return repo.findByNumber(number)
                .orElseThrow(() -> new IllegalArgumentException("Voo não encontrado: " + number));
    }

    public List<Flight> getAllFlights() {
        return repo.findAll();
    }

    public void updateStatus(String number, FlightStatus status) {
        Flight f = getFlight(number);
        f.setStatus(status);
    }

    public void setGate(String number, String gate) {
        getFlight(number).setGate(gate);
    }

    public void openCheckIn(String number) {
        updateStatus(number, FlightStatus.CHECK_IN_OPEN);
    }

    public void openBoarding(String number, String gate) {
        Flight f = getFlight(number);
        f.setGate(gate);
        f.setStatus(FlightStatus.BOARDING);
    }

    public void depart(String number) {
        Flight f = getFlight(number);
        f.setStatus(FlightStatus.DEPARTED);
        f.setActualDeparture(LocalDateTime.now());
    }

    public void deleteFlight(String number) {
        getFlight(number); // throws if not found
        repo.delete(number);
    }
}
