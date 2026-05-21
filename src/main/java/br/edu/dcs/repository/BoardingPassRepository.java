package br.edu.dcs.repository;

import br.edu.dcs.model.BoardingPass;

import java.util.*;
import java.util.stream.Collectors;

public class BoardingPassRepository {
    private static final Map<String, BoardingPass> store = new LinkedHashMap<>();

    public void save(BoardingPass bp) {
        store.put(key(bp.getFlightNumber(), bp.getPassengerId()), bp);
    }

    public Optional<BoardingPass> find(String flightNumber, String passengerId) {
        return Optional.ofNullable(store.get(key(flightNumber, passengerId)));
    }

    public List<BoardingPass> findByFlight(String flightNumber) {
        return store.values().stream()
                .filter(bp -> bp.getFlightNumber().equalsIgnoreCase(flightNumber))
                .collect(Collectors.toList());
    }

    public List<BoardingPass> findAll() {
        return new ArrayList<>(store.values());
    }

    public void remove(String flightNumber, String passengerId) {
        store.remove(key(flightNumber, passengerId));
    }

    private String key(String flight, String passenger) {
        return flight + "|" + passenger;
    }
}
