package br.edu.dcs.repository;

import br.edu.dcs.model.Flight;

import java.util.*;

public class FlightRepository {
    private static final Map<String, Flight> store = new LinkedHashMap<>();

    public void save(Flight flight) {
        store.put(flight.getFlightNumber(), flight);
    }

    public Optional<Flight> findByNumber(String number) {
        return Optional.ofNullable(store.get(number));
    }

    public List<Flight> findAll() {
        return new ArrayList<>(store.values());
    }

    public void delete(String number) {
        store.remove(number);
    }
}
