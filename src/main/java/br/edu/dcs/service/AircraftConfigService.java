package br.edu.dcs.service;

import br.edu.dcs.model.AircraftConfig;

import java.util.*;

/**
 * Registro de configurações físicas de aeronaves.
 * Fonte: IATA Aircraft Characteristics Manual / fabricante.
 *
 * Cada configuração define layout de colunas, fileiras físicas e saídas de emergência.
 * As regras de negócio (quantos passageiros a CIA permite, classes) ficam em AirlineConfigService.
 */
public class AircraftConfigService {

    private final Map<String, AircraftConfig> registry = new LinkedHashMap<>();

    public AircraftConfigService() {
        registerDefaults();
    }

    private void registerDefaults() {
        // ── Airbus ───────────────────────────────────────────────────────
        register(new AircraftConfig("319", "Airbus A319",
                new int[]{3, 3}, 24, List.of(1, 11, 24)));

        register(new AircraftConfig("320", "Airbus A320-200",
                new int[]{3, 3}, 30, List.of(1, 14, 24, 30)));

        register(new AircraftConfig("321", "Airbus A321",
                new int[]{3, 3}, 35, List.of(1, 16, 26, 35)));

        register(new AircraftConfig("332", "Airbus A330-200",
                new int[]{2, 4, 2}, 34, List.of(1, 17, 34)));

        register(new AircraftConfig("333", "Airbus A330-300",
                new int[]{2, 4, 2}, 40, List.of(1, 20, 40)));

        register(new AircraftConfig("388", "Airbus A380-800",
                new int[]{3, 4, 3}, 46, List.of(1, 23, 46)));

        // ── Boeing ──────────────────────────────────────────────────────
        register(new AircraftConfig("737", "Boeing 737 Classic",
                new int[]{3, 3}, 26, List.of(1, 10, 26)));

        register(new AircraftConfig("73H", "Boeing 737-800",
                new int[]{3, 3}, 32, List.of(1, 13, 22, 32)));

        register(new AircraftConfig("73G", "Boeing 737-700",
                new int[]{3, 3}, 26, List.of(1, 10, 26)));

        register(new AircraftConfig("73J", "Boeing 737-900",
                new int[]{3, 3}, 35, List.of(1, 15, 26, 35)));

        register(new AircraftConfig("763", "Boeing 767-300",
                new int[]{2, 3, 2}, 30, List.of(1, 15, 30)));

        register(new AircraftConfig("772", "Boeing 777-200",
                new int[]{3, 3, 3}, 38, List.of(1, 19, 38)));

        register(new AircraftConfig("789", "Boeing 787-9",
                new int[]{3, 3, 3}, 36, List.of(1, 18, 36)));

        // ── Embraer ─────────────────────────────────────────────────────
        register(new AircraftConfig("E75", "Embraer E175",
                new int[]{2, 2}, 22, List.of(1, 11, 22)));

        register(new AircraftConfig("E90", "Embraer E190",
                new int[]{2, 2}, 28, List.of(1, 14, 28)));

        register(new AircraftConfig("E95", "Embraer E195",
                new int[]{2, 2}, 30, List.of(1, 15, 30)));

        // ── ATR ─────────────────────────────────────────────────────────
        register(new AircraftConfig("AT7", "ATR 72-600",
                new int[]{2, 2}, 18, List.of(1, 9, 18)));

        register(new AircraftConfig("AT4", "ATR 42-600",
                new int[]{2, 2}, 12, List.of(1, 6, 12)));
    }

    public void register(AircraftConfig cfg) {
        registry.put(cfg.getIataType().toUpperCase(), cfg);
    }

    /** Busca por código IATA exato (ex: "320", "73H") ou substring do displayName. */
    public Optional<AircraftConfig> find(String query) {
        if (query == null) return Optional.empty();
        String q = query.toUpperCase().trim();
        // Busca exata por código
        if (registry.containsKey(q)) return Optional.of(registry.get(q));
        // Busca parcial — ex: "A320" -> "320", "B737" -> "737"
        String stripped = q.replaceAll("[^0-9A-Z]", "");
        if (registry.containsKey(stripped)) return Optional.of(registry.get(stripped));
        // Busca por sufixo numérico
        for (Map.Entry<String, AircraftConfig> e : registry.entrySet()) {
            if (stripped.contains(e.getKey()) || e.getKey().contains(stripped))
                return Optional.of(e.getValue());
        }
        return Optional.empty();
    }

    public Optional<AircraftConfig> findByType(String iataType) {
        if (iataType == null) return Optional.empty();
        return Optional.ofNullable(registry.get(iataType.toUpperCase()));
    }

    public Collection<AircraftConfig> getAll() { return registry.values(); }

    public List<String> getAllTypes() { return new ArrayList<>(registry.keySet()); }
}
