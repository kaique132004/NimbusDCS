package br.edu.dcs.service.anac;

import br.edu.dcs.model.Flight;
import br.edu.dcs.model.FlightStatus;
import br.edu.dcs.model.Passenger;
import br.edu.dcs.model.anac.ComplianceResult;
import br.edu.dcs.model.anac.ComplianceResult.Status;

import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;

/**
 * Verificações de conformidade com regulamentação ANAC.
 *
 * Normas implementadas:
 *  - RBAC 121 §121.307 — Documentação do passageiro
 *  - RBAC 121 §121.693 — Peso e Balanceamento
 *  - Resolução ANAC nº 400/2016 Art. 11 — Prazo de check-in
 *  - Resolução ANAC nº 400/2016 Art. 27-30 — Overbooking
 *  - Resolução ANAC nº 280/2013 — PRM (Passageiro com Mobilidade Reduzida)
 *  - ANAC IS-175.00 / IATA DGR — Artigos Perigosos
 *  - RBAC 91 §91.9 — Limites de Peso (MTOW)
 */
public class AnacComplianceService {

    private final List<ComplianceResult> log = new ArrayList<>();

    // ── Resolução 400/2016 — Prazos de Check-in ───────────────────────

    /**
     * Art. 11, Res. 400: o passageiro deve se apresentar ao check-in com
     * antecedência mínima de 30 min (doméstico) ou 60 min (internacional).
     */
    public ComplianceResult checkCheckInDeadline(Passenger p, Flight flight, boolean isInternational) {
        int minMinutes = isInternational ? 60 : 30;
        LocalDateTime deadline = flight.getScheduledDeparture().minusMinutes(minMinutes);
        LocalDateTime now = LocalDateTime.now();

        ComplianceResult result;
        if (now.isAfter(deadline)) {
            result = new ComplianceResult(
                    "RES400.ART11",
                    "Resolução ANAC nº 400/2016, Art. 11 — Prazo mínimo de apresentação ao check-in",
                    "PASSENGER", p.getId(), flight.getFlightNumber(),
                    Status.FAIL,
                    String.format("Check-in tardio. Prazo mínimo: %d min antes da partida. " +
                            "Limite era: %s. Agora: %s", minMinutes, deadline, now)
            );
        } else {
            long remaining = now.until(deadline, ChronoUnit.MINUTES);
            result = new ComplianceResult(
                    "RES400.ART11",
                    "Resolução ANAC nº 400/2016, Art. 11 — Prazo mínimo de apresentação ao check-in",
                    "PASSENGER", p.getId(), flight.getFlightNumber(),
                    Status.PASS,
                    String.format("Check-in dentro do prazo. Faltam %d min para o limite.", remaining)
            );
        }
        log.add(result);
        return result;
    }

    // ── RBAC 121 §121.307 — Documentação do Passageiro ───────────────

    /**
     * §121.307: o operador deve verificar documentação de identidade válida
     * do passageiro antes do embarque.
     */
    public ComplianceResult checkPassengerDocument(Passenger p, Flight flight) {
        boolean valid = p.getDocumentNumber() != null && !p.getDocumentNumber().isBlank()
                && p.getDocumentType() != null && !p.getDocumentType().isBlank();

        // CPF: 11 dígitos; Passaporte: 6-9 alfanuméricos; RG: 5-9 dígitos
        boolean formatValid = validateDocumentFormat(p.getDocumentType(), p.getDocumentNumber());

        Status status = (!valid || !formatValid) ? Status.FAIL : Status.PASS;
        String detail = status == Status.PASS
                ? "Documento " + p.getDocumentType() + " nº " + p.getDocumentNumber() + " verificado."
                : "Documento inválido ou ausente. Tipo: " + p.getDocumentType()
                  + " Nº: " + p.getDocumentNumber();

        ComplianceResult r = new ComplianceResult(
                "RBAC121.307",
                "RBAC 121 §121.307 — Verificação de Documentação do Passageiro",
                "PASSENGER", p.getId(), flight.getFlightNumber(), status, detail
        );
        log.add(r);
        return r;
    }

    private boolean validateDocumentFormat(String type, String number) {
        if (type == null || number == null) return false;
        return switch (type.toUpperCase()) {
            case "CPF"       -> number.replaceAll("[^0-9]", "").length() == 11;
            case "PASSAPORTE"-> number.matches("[A-Z0-9]{6,9}");
            case "RG"        -> number.replaceAll("[^0-9A-Z]", "").length() >= 5;
            case "RNE"       -> number.matches("[A-Z]{1,2}[0-9]{5,7}[A-Z]?");
            default          -> !number.isBlank();
        };
    }

    // ── Resolução 280/2013 — PRM ──────────────────────────────────────

    /**
     * Res. 280, Art. 7: passageiros PRM devem ter pré-embarque assegurado
     * com antecedência mínima de 30 min em relação aos demais.
     */
    public ComplianceResult checkPrmPreBoarding(Passenger p, Flight flight) {
        if (!p.isInfantLap()) {
            ComplianceResult r = new ComplianceResult(
                    "RES280.ART7",
                    "Resolução ANAC nº 280/2013, Art. 7 — Pré-embarque de PRM",
                    "PASSENGER", p.getId(), flight.getFlightNumber(),
                    Status.PASS, "Passageiro não é PRM — verificação não aplicável."
            );
            log.add(r);
            return r;
        }

        boolean boardingOpen = flight.getStatus() == FlightStatus.BOARDING;
        Status status = boardingOpen ? Status.WARNING : Status.PASS;
        String detail = boardingOpen
                ? "ATENÇÃO: PRM identificado com embarque já em andamento. Verificar se pré-embarque foi realizado."
                : "PRM identificado. Assegurar pré-embarque conforme Res. 280/2013, Art. 7.";

        ComplianceResult r = new ComplianceResult(
                "RES280.ART7",
                "Resolução ANAC nº 280/2013, Art. 7 — Pré-embarque de PRM",
                "PASSENGER", p.getId(), flight.getFlightNumber(), status, detail
        );
        log.add(r);
        return r;
    }

    // ── Resolução 400/2016 Art. 27-30 — Overbooking ──────────────────

    /**
     * Art. 27: em caso de preterição involuntária, o passageiro tem direito a:
     * reacomodação, reembolso integral, ou execução do serviço por outra modalidade.
     * Art. 28: direitos materiais (alimentação, hospedagem).
     * Art. 29: compensação financeira mínima.
     */
    public ComplianceResult checkOverbookingRights(String passengerId, String flightNumber,
                                                    boolean isVoluntary) {
        String detail;
        Status status;
        if (isVoluntary) {
            status = Status.WARNING;
            detail = "Preterição VOLUNTÁRIA (Art. 27). Passageiro aceitou ser reacomodado. " +
                    "Registrar benefícios oferecidos e assinatura de aceite.";
        } else {
            status = Status.FAIL;
            detail = "Preterição INVOLUNTÁRIA (Art. 27-30). Direitos obrigatórios:\n" +
                    "• Reacomodação no próximo voo (Art. 27, I)\n" +
                    "• Reembolso integral + retorno ao ponto de origem (Art. 27, II-III)\n" +
                    "• Assistência material: alimentação a partir de 1h de espera (Art. 28)\n" +
                    "• Hospedagem e traslado se aguardar mais de 4h (Art. 28, §2)\n" +
                    "• Compensação financeira mínima conforme Art. 29";
        }

        ComplianceResult r = new ComplianceResult(
                "RES400.ART27",
                "Resolução ANAC nº 400/2016, Art. 27-30 — Preterição de Embarque (Overbooking)",
                "PASSENGER", passengerId, flightNumber, status, detail
        );
        log.add(r);
        return r;
    }

    // ── RBAC 121 §121.693 — Peso & Balanceamento ─────────────────────

    /**
     * §121.693: o operador deve calcular o peso e balanceamento antes de cada voo.
     * MTOW e MZFW não podem ser excedidos.
     */
    public ComplianceResult checkWeightLimits(String flightNumber, double takeoffWeight,
                                               double mtow, double zeroFuelWeight, double mzfw) {
        boolean mtowOk = takeoffWeight <= mtow;
        boolean mzfwOk = zeroFuelWeight <= mzfw;

        Status status = (!mtowOk || !mzfwOk) ? Status.FAIL : Status.PASS;
        String detail;
        if (status == Status.FAIL) {
            detail = String.format("LIMITE EXCEDIDO! " +
                    "TOW: %.0f kg / MTOW: %.0f kg (%.1f%%) | " +
                    "ZFW: %.0f kg / MZFW: %.0f kg",
                    takeoffWeight, mtow, (takeoffWeight/mtow)*100,
                    zeroFuelWeight, mzfw);
        } else {
            detail = String.format("Dentro dos limites. TOW: %.0f kg (%.1f%% do MTOW) | ZFW: %.0f kg",
                    takeoffWeight, (takeoffWeight/mtow)*100, zeroFuelWeight);
        }

        ComplianceResult r = new ComplianceResult(
                "RBAC121.693",
                "RBAC 121 §121.693 — Peso e Balanceamento — MTOW/MZFW",
                "FLIGHT", flightNumber, flightNumber, status, detail
        );
        log.add(r);
        return r;
    }

    // ── IS-175.00 — Artigos Perigosos ─────────────────────────────────

    /**
     * ANAC IS-175.00: o operador deve aplicar as restrições IATA DGR a artigos perigosos.
     * Na ausência de declaração, registrar como pergunta de segurança obrigatória.
     */
    public ComplianceResult checkDangerousGoodsDeclaration(Passenger p, Flight flight,
                                                            boolean declared, boolean approved) {
        Status status;
        String detail;

        if (!declared) {
            status = Status.WARNING;
            detail = "Pergunta DGR não registrada para o passageiro. " +
                    "ANAC IS-175.00 / IATA DGR: o agente deve questionar " +
                    "obrigatoriamente sobre artigos perigosos no check-in.";
        } else if (!approved) {
            status = Status.FAIL;
            detail = "Artigos Perigosos declarados — pendente aprovação. " +
                    "Não permitir embarque até avaliação pelo agente DGR conforme IATA DGR Cap. 2.";
        } else {
            status = Status.PASS;
            detail = "Declaração DGR verificada e aprovada conforme ANAC IS-175.00 / IATA DGR.";
        }

        ComplianceResult r = new ComplianceResult(
                "IS175.DGR",
                "ANAC IS-175.00 — Artigos Perigosos / IATA DGR",
                "PASSENGER", p.getId(), flight.getFlightNumber(), status, detail
        );
        log.add(r);
        return r;
    }

    // ── Verificação Completa de Voo ───────────────────────────────────

    /** Executa todas as verificações disponíveis para um voo. */
    public List<ComplianceResult> runFlightCheck(Flight flight, List<Passenger> passengers,
                                                  double takeoffWeight, double mtow,
                                                  double zeroFuelWeight, double mzfw) {
        List<ComplianceResult> results = new ArrayList<>();

        // Peso & Balanceamento
        results.add(checkWeightLimits(flight.getFlightNumber(),
                takeoffWeight, mtow, zeroFuelWeight, mzfw));

        // Verificação de cada passageiro
        for (Passenger p : passengers) {
            results.add(checkPassengerDocument(p, flight));
            results.add(checkCheckInDeadline(p, flight, isInternational(flight)));
        }

        return results;
    }

    private boolean isInternational(Flight f) {
        // Brasil: GRU, GIG, BSB, GPA, FOR, SSA, etc.
        // Simplificado: internacional se destino não estiver na lista de ICAO BR
        String dest = f.getDestination();
        return dest != null && !dest.matches("(GRU|GIG|BSB|GPA|FOR|SSA|VCP|CWB|POA|REC|MAO|BEL|CGH|SDU|CNF|NAT|MCZ|AJU)");
    }

    public List<ComplianceResult> getLog()                   { return new ArrayList<>(log); }
    public List<ComplianceResult> getFailures() {
        return log.stream().filter(ComplianceResult::isFailed).collect(java.util.stream.Collectors.toList());
    }
    public List<ComplianceResult> getWarnings() {
        return log.stream().filter(ComplianceResult::isWarning).collect(java.util.stream.Collectors.toList());
    }
    public List<ComplianceResult> getLogForFlight(String fn) {
        return log.stream().filter(r -> fn.equalsIgnoreCase(r.getFlightNumber()))
                .collect(java.util.stream.Collectors.toList());
    }
}
