package br.edu.dcs.service.anac;

import br.edu.dcs.model.Baggage;
import br.edu.dcs.model.Flight;
import br.edu.dcs.model.anac.WeightBalance;
import br.edu.dcs.repository.BaggageRepository;
import br.edu.dcs.repository.BoardingPassRepository;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Cálculo de Peso e Balanceamento.
 * Base: RBAC 121 §121.693-707 / RBAC 91 §91.9.
 *
 * Pesos padrão IATA (utilizados quando peso real não disponível):
 *  Adulto: 84 kg (inclui 6 kg bagagem de mão)
 *  Criança (2-12 anos): 35 kg
 *  Bebê de colo: 10 kg
 */
public class WeightBalanceService {
    private final BaggageRepository baggageRepo;
    private final BoardingPassRepository bpRepo;

    // Dados técnicos de aeronaves comuns (simplificado para TCC)
    private static final Map<String, double[]> AIRCRAFT_LIMITS = new HashMap<>();
    static {
        // [OEW, MTOW, MZFW, CG_FWD, CG_AFT]
        AIRCRAFT_LIMITS.put("A319", new double[]{40_600, 75_500, 57_000, 17.0, 36.0});
        AIRCRAFT_LIMITS.put("A320", new double[]{42_400, 77_000, 61_000, 17.0, 36.0});
        AIRCRAFT_LIMITS.put("A321", new double[]{48_500, 89_000, 71_500, 17.0, 36.0});
        AIRCRAFT_LIMITS.put("B737", new double[]{41_413, 79_016, 61_689, 13.0, 32.0});
        AIRCRAFT_LIMITS.put("B738", new double[]{41_413, 79_016, 61_689, 13.0, 32.0});
        AIRCRAFT_LIMITS.put("E175", new double[]{21_905, 38_790, 31_000, 15.0, 35.0});
        AIRCRAFT_LIMITS.put("E190", new double[]{27_837, 51_800, 42_500, 15.0, 35.0});
        AIRCRAFT_LIMITS.put("E195", new double[]{29_900, 54_500, 44_800, 15.0, 35.0});
    }

    public WeightBalanceService(BaggageRepository baggageRepo, BoardingPassRepository bpRepo) {
        this.baggageRepo = baggageRepo;
        this.bpRepo      = bpRepo;
    }

    /**
     * Calcula P&B para um voo usando pesos padrão IATA/ANAC.
     *
     * @param flight       voo a ser calculado
     * @param fuelWeightKg peso de combustível informado pelo tripulante
     * @param cgMac        centro de gravidade em % MAC
     */
    public WeightBalance calculate(Flight flight, double fuelWeightKg, double cgMac) {
        WeightBalance wb = new WeightBalance(flight.getFlightNumber());

        // Conta passageiros com check-in
        long checkedIn = (long) bpRepo.findByFlight(flight.getFlightNumber()).size();
        wb.setPaxCount((int) checkedIn);
        wb.setChildCount(0);     // Simplificado — expandir com dados reais
        wb.setInfantCount(0);

        // Peso total de bagagens registradas
        List<Baggage> bags = baggageRepo.findByFlight(flight.getFlightNumber());
        double bagTotal = bags.stream().mapToDouble(Baggage::getWeightKg).sum();
        wb.setTotalBagWeight(bagTotal);
        wb.setFuelWeight(fuelWeightKg);
        wb.setCgPercentMac(cgMac);

        // Limites da aeronave
        String aircraft = normalizeAircraft(flight.getAircraft());
        double[] limits = AIRCRAFT_LIMITS.getOrDefault(aircraft,
                new double[]{40_000, 77_000, 61_000, 17.0, 36.0});
        wb.setOperatingEmptyWeight(limits[0]);
        wb.setMaxTakeoffWeight(limits[1]);
        wb.setMaxZeroFuelWeight(limits[2]);
        wb.setCgForwardLimit(limits[3]);
        wb.setCgAftLimit(limits[4]);

        wb.calculate();
        return wb;
    }

    private String normalizeAircraft(String aircraft) {
        if (aircraft == null) return "A320";
        String a = aircraft.toUpperCase().replaceAll("[^A-Z0-9]", "");
        for (String key : AIRCRAFT_LIMITS.keySet())
            if (a.contains(key.replaceAll("[^A-Z0-9]", ""))) return key;
        return "A320";
    }
}
