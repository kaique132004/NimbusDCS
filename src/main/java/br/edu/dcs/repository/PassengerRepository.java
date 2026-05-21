package br.edu.dcs.repository;

import br.edu.dcs.model.Passenger;

import java.util.*;

public class PassengerRepository {
    private static final Map<String, Passenger> store = new LinkedHashMap<>();

    public void save(Passenger p) {
        store.put(p.getId(), p);
    }

    public Optional<Passenger> findById(String id) {
        return Optional.ofNullable(store.get(id));
    }

    public Optional<Passenger> findByPnr(String pnr) {
        return store.values().stream().filter(p -> p.getPnr().equalsIgnoreCase(pnr)).findFirst();
    }

    public Optional<Passenger> findByDocument(String doc) {
        return store.values().stream().filter(p -> p.getDocumentNumber().equalsIgnoreCase(doc)).findFirst();
    }

    public List<Passenger> findAll() {
        return new ArrayList<>(store.values());
    }
}
