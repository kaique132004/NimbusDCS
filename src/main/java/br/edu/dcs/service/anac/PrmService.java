package br.edu.dcs.service.anac;

import br.edu.dcs.model.anac.PrmAssistance;
import br.edu.dcs.model.anac.PrmAssistance.AssistanceCode;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Gerenciamento de Passageiros com Necessidades Especiais.
 * Base: ANAC Resolução nº 280/2013.
 */
public class PrmService {
    private final List<PrmAssistance> records = new ArrayList<>();

    /**
     * Registra necessidade de assistência (Res. 280, Art. 5).
     * O passageiro pode solicitar até 48h antes do voo.
     */
    public PrmAssistance register(String passengerId, String flightNumber,
                                   AssistanceCode code, String notes) {
        boolean exists = records.stream()
                .anyMatch(r -> r.getPassengerId().equals(passengerId)
                        && r.getFlightNumber().equals(flightNumber)
                        && r.getAssistanceCode() == code);
        if (exists)
            throw new IllegalStateException("Assistência " + code.getCode()
                    + " já registrada para este passageiro/voo.");

        PrmAssistance prm = new PrmAssistance(passengerId, flightNumber, code);
        prm.setNotes(notes);
        records.add(prm);
        return prm;
    }

    /**
     * Registra pré-embarque do PRM (Res. 280, Art. 7).
     * Deve ser realizado antes do embarque geral.
     */
    public PrmAssistance registerPreBoarding(String passengerId, String flightNumber,
                                              String equipment) {
        PrmAssistance prm = records.stream()
                .filter(r -> r.getPassengerId().equals(passengerId)
                        && r.getFlightNumber().equals(flightNumber))
                .findFirst()
                .orElseThrow(() -> new IllegalStateException(
                        "Nenhuma assistência PRM registrada para passageiro " + passengerId));

        prm.registerPreBoarding();
        prm.setEquipmentUsed(equipment);
        return prm;
    }

    public List<PrmAssistance> getByFlight(String flightNumber) {
        return records.stream().filter(r -> r.getFlightNumber().equalsIgnoreCase(flightNumber))
                .collect(Collectors.toList());
    }

    public List<PrmAssistance> getByPassenger(String passengerId) {
        return records.stream().filter(r -> r.getPassengerId().equals(passengerId))
                .collect(Collectors.toList());
    }

    public List<PrmAssistance> getPendingPreBoarding(String flightNumber) {
        return records.stream()
                .filter(r -> r.getFlightNumber().equalsIgnoreCase(flightNumber) && !r.isPreBoarded())
                .collect(Collectors.toList());
    }

    public List<PrmAssistance> getAll() { return new ArrayList<>(records); }
}
