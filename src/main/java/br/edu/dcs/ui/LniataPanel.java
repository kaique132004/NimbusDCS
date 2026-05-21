package br.edu.dcs.ui;

import br.edu.dcs.model.BoardingPass;
import br.edu.dcs.model.Flight;
import br.edu.dcs.model.Passenger;
import br.edu.dcs.model.anac.ComplianceResult;
import br.edu.dcs.model.bsm.BaggageScanPoint;
import br.edu.dcs.service.AppContext;
import br.edu.dcs.service.EmissionService.BagTagData;

import javax.swing.*;
import javax.swing.text.*;
import java.awt.*;
import java.awt.event.*;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * LNIATA — Linha de Entrada IATA (Cryptic Command Line).
 *
 * Interface críptica estilo Amadeus Altéa DCS / GDS.
 * Fica fixo na parte inferior da janela principal.
 *
 * Comandos disponíveis:
 *   FL <voo>                    Abrir voo (Flight)
 *   PAX <voo>                   Lista de passageiros
 *   CI <pnr|id>/<voo>/<assento> Check-in
 *   EM BP <id>/<voo>            Emitir Boarding Pass
 *   EM TAG <id>/<voo>           Emitir Etiqueta de Bagagem
 *   BG <id>/<voo>/<peso>        Adicionar Bagagem
 *   BRD <id>/<voo>              Registrar Embarque
 *   SM <voo>                    Seat Map (mapa de assentos)
 *   BSM <tag>/<voo>             Ver BSM da bagagem
 *   BSM GEN <tag>/<id>/<voo>    Gerar BSM
 *   DGR <id>/<voo>              Verificar Artigos Perigosos
 *   WB <voo>/<fuel>/<cg>        Peso e Balanceamento
 *   FL OPEN <voo>               Abrir check-in do voo
 *   FL BOARD <voo>/<gate>       Abrir embarque do voo
 *   FL DEPT <voo>               Registrar partida
 *   THEME DARK | THEME LIGHT    Alternar tema
 *   HELP                        Lista de comandos
 *   CLS                         Limpar tela
 */
public class LniataPanel extends JPanel {
    private static final DateTimeFormatter FMT = DateTimeFormatter.ofPattern("dd/MM HH:mm");
    private static final String PROMPT = ">";

    private final AppContext ctx;
    private final JTextField cmdField;
    private final JTextPane console;
    private final StyledDocument doc;
    private final List<String> history = new ArrayList<>();
    private final AtomicInteger histIdx = new AtomicInteger(-1);

    // Estilos de saída
    private SimpleAttributeSet styleOk, styleErr, styleInfo, styleCmd, styleWarn, styleHeader;

    public LniataPanel(AppContext ctx) {
        this.ctx = ctx;
        setLayout(new BorderLayout(0, 0));
        setPreferredSize(new Dimension(0, 180));

        console  = new JTextPane();
        doc      = console.getStyledDocument();
        cmdField = new JTextField();

        initStyles();
        buildUI();
        printWelcome();
    }

    private void initStyles() {
        styleOk     = style(new Color(0x00FF88), false);
        styleErr    = style(DcsTheme.DANGER,     false);
        styleInfo   = style(DcsTheme.TEXT_MAIN,  false);
        styleCmd    = style(DcsTheme.ACCENT2,    true);
        styleWarn   = style(DcsTheme.WARNING,    false);
        styleHeader = style(new Color(0xFFD700), true);
    }

    private SimpleAttributeSet style(Color c, boolean bold) {
        SimpleAttributeSet a = new SimpleAttributeSet();
        StyleConstants.setForeground(a, c);
        StyleConstants.setBold(a, bold);
        StyleConstants.setFontFamily(a, "Consolas");
        StyleConstants.setFontSize(a, 12);
        return a;
    }

    private void buildUI() {
        // ── Console area ──────────────────────────────────────────────
        console.setEditable(false);
        console.setBackground(new Color(0x050D14));
        console.setFont(DcsTheme.FONT_MONO);
        console.setBorder(BorderFactory.createEmptyBorder(4, 8, 4, 8));

        JScrollPane scroll = new JScrollPane(console);
        scroll.setBorder(BorderFactory.createMatteBorder(2, 0, 1, 0, DcsTheme.ACCENT));
        scroll.setVerticalScrollBarPolicy(JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED);

        // ── Command input ─────────────────────────────────────────────
        cmdField.setBackground(new Color(0x050D14));
        cmdField.setForeground(DcsTheme.ACCENT2);
        cmdField.setCaretColor(DcsTheme.ACCENT2);
        cmdField.setFont(DcsTheme.FONT_CMD);
        cmdField.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 0, 0, DcsTheme.ACCENT),
                BorderFactory.createEmptyBorder(4, 4, 4, 4)));

        // Prompt label
        JLabel promptLbl = new JLabel(" LNIATA" + PROMPT + " ");
        promptLbl.setFont(DcsTheme.FONT_CMD);
        promptLbl.setForeground(new Color(0xFFD700));
        promptLbl.setBackground(new Color(0x050D14));
        promptLbl.setOpaque(true);

        JPanel inputRow = new JPanel(new BorderLayout(0, 0));
        inputRow.setBackground(new Color(0x050D14));
        inputRow.add(promptLbl, BorderLayout.WEST);
        inputRow.add(cmdField,  BorderLayout.CENTER);

        add(scroll,   BorderLayout.CENTER);
        add(inputRow, BorderLayout.SOUTH);

        // ── Key bindings ──────────────────────────────────────────────
        cmdField.addActionListener(e -> execute());

        cmdField.addKeyListener(new KeyAdapter() {
            @Override public void keyPressed(KeyEvent e) {
                if (e.getKeyCode() == KeyEvent.VK_UP) {
                    navigateHistory(-1);
                } else if (e.getKeyCode() == KeyEvent.VK_DOWN) {
                    navigateHistory(1);
                } else if (e.getKeyCode() == KeyEvent.VK_ESCAPE) {
                    cmdField.setText("");
                }
            }
        });
    }

    private void execute() {
        String raw = cmdField.getText().trim();
        if (raw.isBlank()) return;

        history.add(0, raw);
        histIdx.set(-1);
        cmdField.setText("");

        println(PROMPT + " " + raw, styleCmd);
        processCommand(raw.toUpperCase());
        scrollBottom();
    }

    private void processCommand(String cmd) {
        String[] parts = cmd.split("\\s+", 3);
        String verb = parts[0];

        try {
            switch (verb) {
                case "HELP"  -> cmdHelp();
                case "CLS"   -> { doc.remove(0, doc.getLength()); printWelcome(); }
                case "FL"    -> cmdFl(parts);
                case "PAX"   -> cmdPax(parts);
                case "CI"    -> cmdCi(parts);
                case "EM"    -> cmdEm(parts);
                case "BG"    -> cmdBg(parts);
                case "BRD"   -> cmdBrd(parts);
                case "SM"    -> cmdSm(parts);
                case "BSM"   -> cmdBsm(parts);
                case "DGR"   -> cmdDgr(parts);
                case "WB"    -> cmdWb(parts);
                case "THEME" -> cmdTheme(parts);
                default      -> println("Comando desconhecido: " + verb + "  (HELP para ajuda)", styleErr);
            }
        } catch (Exception e) {
            println("ERRO: " + e.getMessage(), styleErr);
        }
    }

    // ── Command handlers ──────────────────────────────────────────────

    private void cmdHelp() {
        println("""
                ╔══════════════════════════════════════════════════════╗
                ║         LNIATA — COMANDOS DISPONÍVEIS                ║
                ╠══════════════════════════════════════════════════════╣
                ║ FL <voo>               Exibir dados do voo           ║
                ║ FL OPEN <voo>          Abrir check-in                ║
                ║ FL BOARD <voo>/<gate>  Abrir embarque                ║
                ║ FL DEPT <voo>          Registrar partida             ║
                ║ PAX <voo>              Lista de passageiros          ║
                ║ CI <pnr|id>/<voo>/<as> Check-in passageiro          ║
                ║ EM BP <id>/<voo>       Emitir Boarding Pass (BCBP)  ║
                ║ EM TAG <id>/<voo>      Emitir Etiqueta (Res.740)    ║
                ║ BG <id>/<voo>/<peso>   Adicionar bagagem            ║
                ║ BRD <id>/<voo>         Registrar embarque           ║
                ║ SM <voo>               Mapa de assentos             ║
                ║ BSM <tag>              Ver BSM da bagagem           ║
                ║ BSM GEN <tag>/<id>/<v> Gerar BSM                   ║
                ║ DGR <id>/<voo>         Check Artigos Perigosos      ║
                ║ WB <voo>/<fuel>/<cg>   Peso e Balanceamento        ║
                ║ THEME DARK|LIGHT       Alternar tema visual         ║
                ║ CLS                    Limpar console               ║
                ║ HELP                   Esta mensagem                ║
                ╚══════════════════════════════════════════════════════╝""", styleHeader);
    }

    private void cmdFl(String[] parts) {
        if (parts.length < 2) { println("Uso: FL <voo> | FL OPEN <voo> | FL BOARD <voo>/<gate> | FL DEPT <voo>", styleErr); return; }
        String sub = parts[1];

        if (sub.equals("OPEN") && parts.length >= 3) {
            ctx.flightService.openCheckIn(parts[2]);
            println("OK — Check-in aberto: " + parts[2], styleOk);
            return;
        }
        if (sub.equals("BOARD") && parts.length >= 3) {
            String[] fg = parts[2].split("/");
            String gate = fg.length > 1 ? fg[1] : "A01";
            ctx.flightService.openBoarding(fg[0], gate);
            println("OK — Embarque aberto: " + fg[0] + "  GATE: " + gate, styleOk);
            return;
        }
        if (sub.equals("DEPT") && parts.length >= 3) {
            ctx.flightService.depart(parts[2]);
            println("OK — Partida registrada: " + parts[2], styleOk);
            return;
        }

        // Display flight info
        Flight f = ctx.flightService.getFlight(sub);
        println(String.format(
                "VOO   : %s  %s → %s",
                f.getFlightNumber(), f.getOrigin(), f.getDestination()), styleInfo);
        println(String.format(
                "AERONAVE: %-8s  PARTIDA: %s  GATE: %s",
                f.getAircraft(),
                f.getScheduledDeparture().format(FMT),
                f.getGate() != null ? f.getGate() : "---"), styleInfo);
        println(String.format(
                "STATUS: %-20s  CI: %d/%d  EMBD: %d",
                f.getStatus().getLabel(),
                f.countCheckedIn(), f.getTotalSeats(), f.countBoarded()), styleOk);
    }

    private void cmdPax(String[] parts) {
        if (parts.length < 2) { println("Uso: PAX <voo>", styleErr); return; }
        String fn = parts[1];
        List<BoardingPass> bps = ctx.checkInService.getFlightPassengerList(fn);
        if (bps.isEmpty()) { println("Nenhum passageiro com check-in em " + fn, styleWarn); return; }
        println(String.format("%-5s %-22s %-6s %-5s %-10s %s", "SEQ", "PASSAGEIRO", "PNR", "ASTO", "CLASSE", "EMBD"), styleHeader);
        println("─".repeat(65), styleInfo);
        for (BoardingPass bp : bps) {
            println(String.format("%-5s %-22s %-6s %-5s %-10s %s",
                    bp.getSequenceNumber(), bp.getPassengerName(), bp.getPnr(),
                    bp.getSeat(), bp.getSeatClass().getLabel(),
                    bp.isBoarded() ? "SIM" : "NÃO"), styleInfo);
        }
        println(String.format("TOTAL: %d PAX", bps.size()), styleOk);
    }

    private void cmdCi(String[] parts) {
        if (parts.length < 2) { println("Uso: CI <pnr|id>/<voo>/<assento>", styleErr); return; }
        String[] args = (parts.length > 2 ? parts[1] + " " + parts[2] : parts[1]).split("[/ ]");
        if (args.length < 3) { println("Uso: CI <pnr|id>/<voo>/<assento>", styleErr); return; }
        String pnrOrId = args[0], fn = args[1], seat = args[2];

        // Resolver por PNR ou ID
        Passenger pax = ctx.passengerRepo.findById(pnrOrId)
                .orElseGet(() -> ctx.passengerRepo.findByPnr(pnrOrId).orElse(null));
        if (pax == null) { println("Passageiro não encontrado: " + pnrOrId, styleErr); return; }

        BoardingPass bp = ctx.checkInService.checkIn(fn, pax.getId(), seat);
        println("OK — CHECK-IN REALIZADO", styleOk);
        println(String.format("  %s  VOO: %s  ASSENTO: %s  SEQ: %s",
                bp.getPassengerName(), bp.getFlightNumber(), bp.getSeat(), bp.getSequenceNumber()), styleOk);
        println("  PNR: " + bp.getPnr() + "  GATE: " + (bp.getGate() != null ? bp.getGate() : "---"), styleInfo);

        // Verificação ANAC automática
        Flight f = ctx.flightService.getFlight(fn);
        ComplianceResult doc = ctx.complianceService.checkPassengerDocument(pax, f);
        if (!doc.isPassed()) println("⚠ ANAC RBAC121.307: " + doc.getDetail(), styleWarn);
    }

    private void cmdEm(String[] parts) {
        if (parts.length < 3) { println("Uso: EM BP <id>/<voo>  |  EM TAG <id>/<voo>", styleErr); return; }
        String sub  = parts[1];
        String[] args = parts[2].split("[/ ]");
        if (args.length < 2) { println("Informe <id>/<voo>", styleErr); return; }
        String pid = args[0], fn = args[1];

        if (sub.equals("BP")) {
            BoardingPass bp = ctx.boardingPassRepo.find(fn, pid)
                    .orElseThrow(() -> new IllegalStateException("Boarding pass não encontrado."));
            String text = ctx.emissionService.generateBoardingPassText(bp);
            String bcbp = ctx.emissionService.generateBcbpString(bp);
            println(text, styleInfo);
            println("BCBP: " + bcbp, styleOk);
        } else if (sub.equals("TAG")) {
            List<BagTagData> tags = ctx.emissionService.generateAllTagsForPassenger(fn, pid);
            for (BagTagData t : tags) {
                println(ctx.emissionService.generateBagTagText(t), styleInfo);
                println("LICENSE PLATE: " + t.licensePlate() + " [IATA Res.740]", styleOk);
            }
        } else {
            println("Subcomando inválido: " + sub + " (use BP ou TAG)", styleErr);
        }
    }

    private void cmdBg(String[] parts) {
        if (parts.length < 2) { println("Uso: BG <id>/<voo>/<peso>", styleErr); return; }
        String[] args = (parts.length > 2 ? parts[1] + "/" + parts[2] : parts[1]).split("[/ ]");
        if (args.length < 3) { println("Uso: BG <id>/<voo>/<peso>", styleErr); return; }
        String pid = args[0], fn = args[1];
        double peso = Double.parseDouble(args[2].replace(",", "."));
        var bag = ctx.baggageService.addBaggage(fn, pid, peso);
        var bsm = ctx.bsmService.generateCheckInBsm(bag.getTagNumber(), fn, pid);
        println("OK — BAGAGEM REGISTRADA", styleOk);
        println("  TAG: " + bag.getTagNumber() + "  PESO: " + peso + " kg", styleOk);
        println("  BSM gerado (IATA Res.753 Ponto 1): " + bsm.getRawMessage().substring(0, 40) + "...", styleInfo);
    }

    private void cmdBrd(String[] parts) {
        if (parts.length < 2) { println("Uso: BRD <id>/<voo>", styleErr); return; }
        String[] args = parts[1].split("[/ ]");
        if (args.length < 2) { println("Uso: BRD <id>/<voo>", styleErr); return; }
        String pid = args[0], fn = args[1];
        BoardingPass bp = ctx.boardingService.scanBoardingPass(fn, pid);
        println("OK — EMBARQUE REGISTRADO", styleOk);
        println("  " + bp.getPassengerName() + "  ASSENTO: " + bp.getSeat()
                + "  " + bp.getBoardedAt().format(FMT), styleOk);
    }

    private void cmdSm(String[] parts) {
        if (parts.length < 2) { println("Uso: SM <voo>", styleErr); return; }
        Flight f = ctx.flightService.getFlight(parts[1]);
        println("SEAT MAP — " + f.getFlightNumber() + " (" + f.getAircraft() + ")", styleHeader);
        println(String.format("Assentos: %d total | %d livres | %d com CI | %d embarcados",
                f.getSeats().size(), f.getSeats().size() - f.countCheckedIn(),
                f.countCheckedIn(), f.countBoarded()), styleInfo);
        println("→ Abra a aba [Seat Map] para visualização interativa da cabine.", styleWarn);
    }

    private void cmdBsm(String[] parts) {
        if (parts.length < 2) { println("Uso: BSM <tag>  |  BSM GEN <tag>/<id>/<voo>", styleErr); return; }
        if (parts[1].equals("GEN") && parts.length >= 3) {
            String[] args = parts[2].split("[/ ]");
            if (args.length < 3) { println("Uso: BSM GEN <tag>/<id>/<voo>", styleErr); return; }
            var msg = ctx.bsmService.generateCheckInBsm(args[0], args[2], args[1]);
            println("OK — BSM GERADO (" + msg.getMessageType() + ")", styleOk);
            println(msg.getRawMessage(), styleInfo);
            return;
        }
        String tag = parts[1];
        ctx.bsmService.getAllMessages().stream()
                .filter(m -> tag.equals(m.getTagNumber()))
                .forEach(m -> {
                    println("[" + m.getMessageType() + "]  " + m.getTagNumber()
                            + "  VOO: " + m.getFlightNumber()
                            + "  PAX: " + m.getPassengerName(), styleInfo);
                    println(m.getRawMessage(), styleOk);
                });
        // Res.753 tracking
        var tracking = ctx.bsmService.getTrackingStatus(tag);
        println("IATA Res.753 — Rastreamento:", styleHeader);
        tracking.forEach((p, done) ->
                println("  " + (done ? "[✓]" : "[ ]") + " " + p.getLabel(), done ? styleOk : styleWarn));
    }

    private void cmdDgr(String[] parts) {
        if (parts.length < 2) { println("Uso: DGR <id>/<voo>", styleErr); return; }
        String[] args = parts[1].split("[/ ]");
        if (args.length < 2) { println("Uso: DGR <id>/<voo>", styleErr); return; }
        String pid = args[0], fn = args[1];
        Passenger p = ctx.passengerRepo.findById(pid)
                .orElseThrow(() -> new IllegalArgumentException("Passageiro não encontrado: " + pid));
        Flight f = ctx.flightService.getFlight(fn);
        ComplianceResult r = ctx.complianceService.checkDangerousGoodsDeclaration(p, f, false, false);
        println("[DGR] " + r.getRuleCode() + " — " + r.getStatus(), r.isPassed() ? styleOk : styleWarn);
        println(r.getDetail(), styleInfo);
    }

    private void cmdWb(String[] parts) {
        if (parts.length < 2) { println("Uso: WB <voo>/<fuel>/<cg>", styleErr); return; }
        String[] args = (parts.length > 2 ? parts[1] + "/" + parts[2] : parts[1]).split("[/ ]");
        if (args.length < 3) { println("Uso: WB <voo>/<fuel_kg>/<cg_mac%>", styleErr); return; }
        String fn = args[0];
        double fuel = Double.parseDouble(args[1]);
        double cg   = Double.parseDouble(args[2]);
        Flight f = ctx.flightService.getFlight(fn);
        var wb = ctx.weightBalanceService.calculate(f, fuel, cg);
        println(String.format("LOADSHEET — %s  [RBAC 121 §121.693]", fn), styleHeader);
        println(String.format("  TOW: %.0f kg / MTOW: %.0f kg  (%.1f%%)",
                wb.getTakeoffWeight(), wb.getMaxTakeoffWeight(), wb.getLoadFactor()), styleInfo);
        println(String.format("  ZFW: %.0f kg / MZFW: %.0f kg",
                wb.getZeroFuelWeight(), wb.getMaxZeroFuelWeight()), styleInfo);
        println(String.format("  CG: %.1f%% MAC  [FWD: %.1f%%  AFT: %.1f%%]",
                wb.getCgPercentMac(), wb.getCgForwardLimit(), wb.getCgAftLimit()), styleInfo);
        println(wb.isWithinLimits() ? "OK — DENTRO DOS LIMITES" : "EXCEDE LIMITE — NÃO AUTORIZADO",
                wb.isWithinLimits() ? styleOk : styleErr);
    }

    private void cmdTheme(String[] parts) {
        if (parts.length < 2) { println("Uso: THEME DARK | THEME LIGHT", styleErr); return; }
        String t = parts[1];
        if (t.equals("DARK")) {
            ThemeManager.set(ThemeManager.Theme.DARK);
            println("Tema alterado: DARK", styleOk);
        } else if (t.equals("LIGHT")) {
            ThemeManager.set(ThemeManager.Theme.LIGHT);
            println("Tema alterado: LIGHT", styleOk);
        } else {
            println("Tema inválido. Use: DARK ou LIGHT", styleErr);
        }
    }

    // ── Console output ────────────────────────────────────────────────

    private void println(String text, SimpleAttributeSet attr) {
        try {
            doc.insertString(doc.getLength(), text + "\n", attr);
        } catch (BadLocationException ignored) {}
    }

    private void scrollBottom() {
        SwingUtilities.invokeLater(() ->
                console.setCaretPosition(doc.getLength()));
    }

    private void printWelcome() {
        println("╔═══════════════════════════════════════════════════════╗", styleHeader);
        println("║  LNIATA — DCS Departure Control System                ║", styleHeader);
        println("║  Interface de Linha de Comando IATA (Cryptic Entry)   ║", styleHeader);
        println("║  Digite HELP para lista de comandos                   ║", styleHeader);
        println("╚═══════════════════════════════════════════════════════╝", styleHeader);
    }

    private void navigateHistory(int dir) {
        if (history.isEmpty()) return;
        int idx = histIdx.addAndGet(dir);
        idx = Math.max(0, Math.min(idx, history.size() - 1));
        histIdx.set(idx);
        cmdField.setText(history.get(idx));
    }

    public void focus() { cmdField.requestFocusInWindow(); }
}
