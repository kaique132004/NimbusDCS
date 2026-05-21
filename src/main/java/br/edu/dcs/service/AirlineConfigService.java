package br.edu.dcs.service;

import br.edu.dcs.model.AirlineBusinessRules;
import br.edu.dcs.model.SeatClass;

import java.util.*;

/**
 * Registro de regras de negócio por companhia aérea.
 * Configurável — não há airline hardcoded como padrão operacional;
 * as entradas de demonstração usam códigos genéricos.
 *
 * Em produção, as regras seriam carregadas do banco de dados via V5__airline_config.sql.
 */
public class AirlineConfigService {

    private final Map<String, AirlineBusinessRules> byAirlineAndAircraft = new LinkedHashMap<>();

    /** Chave de cache: "AIRLINE_CODE|AIRCRAFT_TYPE". */
    private String key(String airlineCode, String aircraftType) {
        return airlineCode.toUpperCase() + "|" + aircraftType.toUpperCase();
    }

    public AirlineConfigService() {
        registerDefaults();
    }

    private void registerDefaults() {
        // ── Regras de demonstração — códigos genéricos ───────────────────
        // Operator "DCS" em A320 (150 pax máximo — exemplo de restrição de negócio)
        register(new AirlineBusinessRules.Builder("DCS", "DCS Demo Airline", "320", 150)
                .iataNumericPrefix("001")
                .firstClassRows(2)
                .businessClassRows(4)
                .checkInDeadlineDomesticMin(30)
                .checkInDeadlineIntlMin(60)
                .boardingDeadlineMin(15)
                .build());

        // Operator "DCS" em B737-800 (com limite de 140 — exemplo de restrição)
        register(new AirlineBusinessRules.Builder("DCS", "DCS Demo Airline", "73H", 140)
                .iataNumericPrefix("001")
                .firstClassRows(0)
                .businessClassRows(4)
                .build());

        // Operator "DCS" em E195 (118 pax)
        register(new AirlineBusinessRules.Builder("DCS", "DCS Demo Airline", "E95", 118)
                .iataNumericPrefix("001")
                .firstClassRows(0)
                .businessClassRows(3)
                .build());

        // Operator "DCS" em A321 (185 pax, incluindo internacional)
        register(new AirlineBusinessRules.Builder("DCS", "DCS Demo Airline", "321", 185)
                .iataNumericPrefix("001")
                .firstClassRows(2)
                .businessClassRows(5)
                .checkInDeadlineIntlMin(60)
                .build());

        // Operator genérico "XX" em B737-800 — exemplo com limite de 79 pax
        register(new AirlineBusinessRules.Builder("XX", "Example Regional", "73H", 79)
                .iataNumericPrefix("002")
                .firstClassRows(0)
                .businessClassRows(2)
                .build());
    }

    public void register(AirlineBusinessRules rules) {
        byAirlineAndAircraft.put(key(rules.getAirlineCode(), rules.getAircraftType()), rules);
    }

    /** Busca regras para airline+aircraft. Retorna Optional.empty() se não encontrado. */
    public Optional<AirlineBusinessRules> find(String airlineCode, String aircraftType) {
        if (airlineCode == null || aircraftType == null) return Optional.empty();
        return Optional.ofNullable(byAirlineAndAircraft.get(key(airlineCode, aircraftType)));
    }

    /**
     * Busca regras com fallback:
     * 1. airline + aircraftType exato
     * 2. airline + qualquer aircraft (primeira correspondência da CIA)
     * 3. regras padrão genéricas
     */
    public AirlineBusinessRules findWithFallback(String airlineCode, String aircraftType, int totalSeats) {
        Optional<AirlineBusinessRules> exact = find(airlineCode, aircraftType);
        if (exact.isPresent()) return exact.get();

        // Busca qualquer regra da CIA
        for (Map.Entry<String, AirlineBusinessRules> e : byAirlineAndAircraft.entrySet()) {
            if (e.getKey().startsWith(airlineCode.toUpperCase() + "|"))
                return e.getValue();
        }

        // Fallback: cria regras padrão genéricas
        return new AirlineBusinessRules.Builder(airlineCode, airlineCode, aircraftType, totalSeats)
                .iataNumericPrefix("000")
                .build();
    }

    public Collection<AirlineBusinessRules> getAll() { return byAirlineAndAircraft.values(); }

    public List<String> getAllAirlineCodes() {
        Set<String> codes = new LinkedHashSet<>();
        for (AirlineBusinessRules r : byAirlineAndAircraft.values())
            codes.add(r.getAirlineCode());
        return new ArrayList<>(codes);
    }
}
