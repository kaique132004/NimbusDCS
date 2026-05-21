package br.edu.dcs.service;

import br.edu.dcs.model.AirlineBusinessRules;
import br.edu.dcs.model.Flight;
import br.edu.dcs.model.Passenger;
import br.edu.dcs.model.UmnrInfo;
import br.edu.dcs.repository.PassengerRepository;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Serviço para Menores Desacompanhados (UMNR — Unaccompanied Minor).
 *
 * IATA Passenger Services Conference Resolution — SSR UMNR
 * ANAC / RBAC 121 §121.539
 * IATA AHM 562 — Special passenger handling
 *
 * Regras:
 *  - Idade mínima: 5 anos (passageiros menores de 5 NUNCA viajam desacompanhados)
 *  - Idade máxima padrão: 14 anos (configurável por CIA)
 *  - Entre 5–11: SSR UMNR obrigatório
 *  - Entre 12–14: UMNR recomendado (pode ser recusado pela CIA)
 *  - Responsável deve estar presente na origem até decolagem
 *  - Responsável deve estar presente no destino para retirada
 *  - Pré-embarque obrigatório (Grupo PRE)
 *  - Não pode sentar em fileira de saída de emergência
 *  - Em conexões: escolta obrigatória entre aeronaves/terminais
 */
public class UmnrService {

    /** Idade mínima absoluta — menor de 5 anos nunca viaja desacompanhado. */
    public static final int ABSOLUTE_MIN_AGE = 5;

    private final PassengerRepository paxRepo;
    private final Map<String, UmnrInfo> umnrRegistry = new LinkedHashMap<>();

    public UmnrService(PassengerRepository paxRepo) {
        this.paxRepo = paxRepo;
    }

    // ── Registro ──────────────────────────────────────────────────────────

    public UmnrInfo register(UmnrInfo info) {
        validateUmnr(info, null);
        umnrRegistry.put(info.getPassengerId(), info);

        // Marca o passageiro como UMNR no repositório
        paxRepo.findById(info.getPassengerId()).ifPresent(pax -> {
            pax.setUmnr(true);
            pax.setUmnrInfo(info);
            pax.setPrm(false); // UMNR não é PRM, tratamentos diferentes
        });

        return info;
    }

    public Optional<UmnrInfo> findByPassenger(String passengerId) {
        return Optional.ofNullable(umnrRegistry.get(passengerId));
    }

    public List<UmnrInfo> getFlightUmnrs(String flightNumber, List<String> passengerIds) {
        List<UmnrInfo> result = new ArrayList<>();
        for (String pid : passengerIds) {
            UmnrInfo info = umnrRegistry.get(pid);
            if (info != null) result.add(info);
        }
        return result;
    }

    // ── Validação ─────────────────────────────────────────────────────────

    public static class UmnrValidationResult {
        private final boolean allowed;
        private final List<String> errors    = new ArrayList<>();
        private final List<String> warnings  = new ArrayList<>();
        private final List<String> checklist = new ArrayList<>();

        public UmnrValidationResult(boolean allowed) { this.allowed = allowed; }

        public boolean   isAllowed()           { return allowed; }
        public List<String> getErrors()        { return errors; }
        public List<String> getWarnings()      { return warnings; }
        public List<String> getChecklist()     { return checklist; }
        public boolean   hasErrors()           { return !errors.isEmpty(); }

        @Override
        public String toString() {
            StringBuilder sb = new StringBuilder();
            sb.append(allowed ? "✔ UMNR AUTORIZADO" : "✘ UMNR REJEITADO").append("\n");
            errors.forEach(e   -> sb.append("  ERRO: ").append(e).append("\n"));
            warnings.forEach(w -> sb.append("  AVISO: ").append(w).append("\n"));
            checklist.forEach(c-> sb.append("  ☑ ").append(c).append("\n"));
            return sb.toString().trim();
        }
    }

    /**
     * Valida se um UMNR pode embarcar.
     *
     * @param info    informações do UMNR
     * @param rules   regras da CIA (null usa padrões IATA)
     */
    public UmnrValidationResult validateUmnr(UmnrInfo info, AirlineBusinessRules rules) {
        int age    = info.getAge();
        int minAge = rules != null ? rules.getMinUmnrAge() : ABSOLUTE_MIN_AGE;
        int maxAge = rules != null ? rules.getMaxUmnrAge() : 14;

        UmnrValidationResult result = new UmnrValidationResult(true);

        // Validações de erro (bloqueantes)
        if (age < ABSOLUTE_MIN_AGE) {
            result.errors.add(String.format(
                    "Menor de %d anos (%d) não pode viajar desacompanhado em hipótese alguma (IATA/ANAC).",
                    ABSOLUTE_MIN_AGE, age));
            UmnrValidationResult failed = new UmnrValidationResult(false);
            failed.errors.addAll(result.errors);
            return failed;
        }

        if (age < minAge) {
            result.errors.add(String.format(
                    "Menor de %d anos (%d) — abaixo da idade mínima UMNR desta companhia.",
                    minAge, age));
        }

        if (age > maxAge) {
            result.warnings.add(String.format(
                    "Passageiro com %d anos acima da faixa UMNR (%d) — serviço pode não ser aplicável.",
                    age, maxAge));
        }

        // Responsável na origem
        if (isBlank(info.getGuardianNameOrigin())) {
            result.errors.add("Nome do responsável na origem é obrigatório.");
        }
        if (isBlank(info.getGuardianPhoneOrigin())) {
            result.errors.add("Telefone do responsável na origem é obrigatório.");
        }

        // Responsável no destino
        if (isBlank(info.getGuardianNameDestination())) {
            result.errors.add("Nome do responsável no destino é obrigatório.");
        }
        if (isBlank(info.getGuardianPhoneDestination())) {
            result.errors.add("Telefone do responsável no destino é obrigatório.");
        }

        // Voo de conexão
        if (info.isHasConnectingFlight()) {
            result.warnings.add("Voo com conexão — escolta no aeroporto intermediário obrigatória (IATA).");
        }

        // Checklist operacional
        result.checklist.add("Verificar documentos do menor");
        result.checklist.add("Confirmar responsável presente na área de embarque");
        result.checklist.add("Registrar SSR " + info.getSsrCode() + " no PNR");
        result.checklist.add("Assento próximo à tripulação (evitar saídas de emergência)");
        result.checklist.add("Notificar tripulação sobre UMNR a bordo");
        result.checklist.add("Confirmar responsável aguardando no destino");
        if (info.isHasConnectingFlight()) {
            result.checklist.add("CONEXÃO: providenciar escolta entre terminais/aeronaves");
        }

        return result.errors.isEmpty()
                ? result
                : buildFailed(result);
    }

    /** Gera o texto de confirmação do UMNR para impressão/registro. */
    public String formatUmnrConfirmation(UmnrInfo info, AirlineBusinessRules rules) {
        UmnrValidationResult validation = validateUmnr(info, rules);
        StringBuilder sb = new StringBuilder();
        sb.append("══════════════════════════════════════\n");
        sb.append("  MENOR DESACOMPANHADO — SSR ").append(info.getSsrCode()).append("\n");
        sb.append("══════════════════════════════════════\n");
        sb.append("Passageiro ID : ").append(info.getPassengerId()).append("\n");
        sb.append("Idade         : ").append(info.getAge()).append(" anos\n");
        sb.append("Data Nasc.    : ").append(info.getDateOfBirth()).append("\n");
        sb.append("──────────────────────────────────────\n");
        sb.append("RESPONSÁVEL ORIGEM\n");
        sb.append("  Nome     : ").append(info.getGuardianNameOrigin()).append("\n");
        sb.append("  Telefone : ").append(info.getGuardianPhoneOrigin()).append("\n");
        sb.append("  Grau/Par.: ").append(info.getGuardianRelationOrigin()).append("\n");
        sb.append("──────────────────────────────────────\n");
        sb.append("RESPONSÁVEL DESTINO\n");
        sb.append("  Nome     : ").append(info.getGuardianNameDestination()).append("\n");
        sb.append("  Telefone : ").append(info.getGuardianPhoneDestination()).append("\n");
        sb.append("  Grau/Par.: ").append(info.getGuardianRelationDestination()).append("\n");
        if (!isBlank(info.getNotes())) {
            sb.append("──────────────────────────────────────\n");
            sb.append("Observações: ").append(info.getNotes()).append("\n");
        }
        sb.append("──────────────────────────────────────\n");
        sb.append(validation).append("\n");
        sb.append("══════════════════════════════════════\n");
        sb.append("ANAC/RBAC 121 §121.539 | IATA SSR UMNR");
        return sb.toString();
    }

    private UmnrValidationResult buildFailed(UmnrValidationResult src) {
        UmnrValidationResult r = new UmnrValidationResult(false);
        r.errors.addAll(src.errors);
        r.warnings.addAll(src.warnings);
        r.checklist.addAll(src.checklist);
        return r;
    }

    private boolean isBlank(String s) { return s == null || s.trim().isEmpty(); }
}
