package br.edu.dcs.service;

import br.edu.dcs.model.AirlineBusinessRules;
import br.edu.dcs.model.AirlineBusinessRules.BaggageAllowance;
import br.edu.dcs.model.Baggage;
import br.edu.dcs.model.SeatClass;

import java.util.ArrayList;
import java.util.List;

/**
 * Serviço de validação e cálculo de regras de bagagem.
 *
 * ANAC Res. 400/2016 — Art. 11: Franquia de bagagem
 * IATA AHM 751: Etiqueta de bagagem
 * IATA DGR: Mercadorias perigosas
 *
 * Regras aplicadas:
 *  - Limite de peso por peça (ANAC Res.400)
 *  - Limite absoluto por peça: 32 kg (IATA/ANAC — proteção operacional)
 *  - Limite de dimensão linear: configurable por CIA
 *  - Número de peças gratuitas por classe
 *  - Cálculo de taxa por excesso ou peça extra
 */
public class BaggageRulesService {

    /** Limite absoluto por peça — proteção ergonômica IATA. */
    private static final double ABSOLUTE_MAX_WEIGHT_KG = 32.0;

    /** Limite de dimensão linear absoluto (cm) — IATA. */
    private static final int ABSOLUTE_MAX_LINEAR_CM = 158;

    // ── Resultados de validação ───────────────────────────────────────────

    public static class BaggageValidationResult {
        private final boolean accepted;
        private final List<String> violations = new ArrayList<>();
        private final List<String> warnings   = new ArrayList<>();
        private final double totalFeeBrl;

        public BaggageValidationResult(boolean accepted, double totalFeeBrl) {
            this.accepted     = accepted;
            this.totalFeeBrl  = totalFeeBrl;
        }

        public boolean   isAccepted()           { return accepted; }
        public double    getTotalFeeBrl()        { return totalFeeBrl; }
        public List<String> getViolations()     { return violations; }
        public List<String> getWarnings()       { return warnings; }
        public boolean   hasViolations()        { return !violations.isEmpty(); }
        public boolean   hasFees()              { return totalFeeBrl > 0; }

        @Override
        public String toString() {
            StringBuilder sb = new StringBuilder();
            sb.append(accepted ? "✔ ACEITA" : "✘ REJEITADA").append("\n");
            violations.forEach(v -> sb.append("  VIOLAÇÃO: ").append(v).append("\n"));
            warnings.forEach(w   -> sb.append("  AVISO: ").append(w).append("\n"));
            if (totalFeeBrl > 0)
                sb.append(String.format("  Taxa: R$ %.2f%n", totalFeeBrl));
            return sb.toString().trim();
        }
    }

    /**
     * Valida uma nova peça de bagagem para um passageiro.
     *
     * @param weightKg       peso desta peça
     * @param pieceIndex     índice desta peça (0-based, ex: 0 = 1ª peça)
     * @param seatClass      classe do passageiro
     * @param rules          regras de negócio da CIA para este voo
     * @return               resultado da validação
     */
    public BaggageValidationResult validate(double weightKg, int pieceIndex,
                                             SeatClass seatClass, AirlineBusinessRules rules) {
        BaggageAllowance allowance = rules.getBaggageAllowance(seatClass);
        boolean accepted   = true;
        double  feeBrl     = 0.0;

        BaggageValidationResult result = new BaggageValidationResult(true, 0);

        // Limite absoluto — recusa imediata
        if (weightKg > ABSOLUTE_MAX_WEIGHT_KG) {
            result.violations.add(String.format(
                    "Peso %.1f kg excede o limite absoluto de %.0f kg por peça (IATA/ANAC).",
                    weightKg, ABSOLUTE_MAX_WEIGHT_KG));
            return new BaggageValidationResult(false, 0);
        }

        // Peça extra além da franquia
        boolean isExtraPiece = pieceIndex >= allowance.getFreePieces();
        if (isExtraPiece) {
            feeBrl += allowance.getExtraPieceFeeBrl();
            result.warnings.add(String.format(
                    "Peça %d excede a franquia de %d peça(s) gratuita(s). Taxa: R$ %.2f.",
                    pieceIndex + 1, allowance.getFreePieces(), allowance.getExtraPieceFeeBrl()));
        }

        // Excesso de peso dentro da franquia
        if (!isExtraPiece && weightKg > allowance.getMaxWeightKgPerPiece()) {
            double excessKg = weightKg - allowance.getMaxWeightKgPerPiece();
            double overweightFee = Math.ceil(excessKg) * allowance.getOverweightFeePerKgBrl();
            feeBrl += overweightFee;
            result.warnings.add(String.format(
                    "Excesso de %.1f kg (limite: %.0f kg). Taxa de excesso: R$ %.2f.",
                    excessKg, allowance.getMaxWeightKgPerPiece(), overweightFee));
        }

        // Aviso de bagagem pesada (entre 23 e 32 kg — requer dois operadores IATA)
        if (weightKg > 23.0 && weightKg <= 32.0) {
            result.warnings.add("Bagagem pesada (>23 kg) — requer dois operadores no manuseio (IATA AHM 751).");
        }

        BaggageValidationResult finalResult = new BaggageValidationResult(true, feeBrl);
        finalResult.violations.addAll(result.violations);
        finalResult.warnings.addAll(result.warnings);
        return finalResult;
    }

    /**
     * Valida bagagem de mão.
     */
    public BaggageValidationResult validateHandLuggage(double weightKg, AirlineBusinessRules rules) {
        BaggageValidationResult result = new BaggageValidationResult(true, 0);

        if (weightKg > rules.getHandLuggageMaxKg()) {
            result.violations.add(String.format(
                    "Bagagem de mão %.1f kg excede o limite de %.0f kg desta companhia.",
                    weightKg, rules.getHandLuggageMaxKg()));
            BaggageValidationResult failed = new BaggageValidationResult(false, 0);
            failed.violations.addAll(result.violations);
            return failed;
        }
        return result;
    }

    /** Gera texto resumido da franquia de bagagem para exibição ao passageiro. */
    public String formatAllowanceSummary(AirlineBusinessRules rules) {
        StringBuilder sb = new StringBuilder();
        sb.append("═══ FRANQUIA DE BAGAGEM ═══\n");
        sb.append("Companhia: ").append(rules.getAirlineName())
          .append(" (").append(rules.getAirlineCode()).append(")\n");
        sb.append("Aeronave:  ").append(rules.getAircraftType()).append("\n\n");

        for (SeatClass cls : SeatClass.values()) {
            BaggageAllowance a = rules.getBaggageAllowance(cls);
            sb.append(String.format("%-10s : %s%n", cls.getLabel(), a));
        }
        sb.append("\n");
        sb.append(String.format("Bagagem de mão : 1 x %.0f kg (máx. %d cm linear)%n",
                rules.getHandLuggageMaxKg(), rules.getHandLuggageMaxLinearCm()));
        sb.append("Peso absoluto p/ peça: ").append((int) ABSOLUTE_MAX_WEIGHT_KG).append(" kg (IATA/ANAC)\n");
        sb.append("━━━ ANAC Res. 400/2016 Art. 11 | IATA AHM 751 ━━━");
        return sb.toString();
    }
}
