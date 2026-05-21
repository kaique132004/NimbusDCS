package br.edu.dcs.repository;

import br.edu.dcs.model.Baggage;

import java.util.*;
import java.util.stream.Collectors;

public class BaggageRepository {
    private static final Map<String, Baggage> store = new LinkedHashMap<>();

    public void save(Baggage b) {
        store.put(b.getTagNumber(), b);
    }

    public Optional<Baggage> findByTag(String tag) {
        return Optional.ofNullable(store.get(tag));
    }

    public List<Baggage> findByFlight(String flightNumber) {
        return store.values().stream()
                .filter(b -> b.getFlightNumber().equalsIgnoreCase(flightNumber))
                .collect(Collectors.toList());
    }

    public List<Baggage> findByPassenger(String passengerId) {
        return store.values().stream()
                .filter(b -> b.getPassengerId().equals(passengerId))
                .collect(Collectors.toList());
    }

    public List<Baggage> findAll() {
        return new ArrayList<>(store.values());
    }
}
