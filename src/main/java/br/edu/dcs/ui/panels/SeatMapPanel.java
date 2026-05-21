package br.edu.dcs.ui.panels;

import br.edu.dcs.model.*;
import br.edu.dcs.service.AppContext;
import br.edu.dcs.ui.DcsTheme;

import javax.swing.*;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.List;
import java.util.function.Consumer;

/**
 * Mapa visual interativo de assentos.
 *
 * Respeita o layout físico de AircraftConfig (colunas, fileiras, saídas de emergência)
 * e as regras de negócio de AirlineBusinessRules (máx de pax, classes).
 *
 * Interação:
 *  - Clique simples: selecionar assento
 *  - Duplo clique: ver detalhes do passageiro
 *  - Botão direito: menu de contexto (atribuir, bloquear, ver passageiro, etc.)
 */
public class SeatMapPanel extends JPanel {

    private Consumer<String> onSeatSelected;

    private final AppContext ctx;
    private final JTextField flightField;
    private final JLabel selectedLabel, statsLabel, aircraftLabel;
    private final JPanel cabinPanel;
    private final JScrollPane cabinScroll;
    private String selectedSeat  = null;
    private Flight currentFlight = null;

    // Cores dos assentos
    private static final Color C_FIRST_FREE    = new Color(0xFFD700);
    private static final Color C_FIRST_OCC     = new Color(0x8B6914);
    private static final Color C_BUSINESS_FREE = new Color(0x4FC3F7);
    private static final Color C_BUSINESS_OCC  = new Color(0x1565C0);
    private static final Color C_ECO_FREE      = new Color(0x81C784);
    private static final Color C_ECO_OCC       = new Color(0xC62828);
    private static final Color C_SELECTED      = new Color(0xFF6F00);
    private static final Color C_BOARDED       = new Color(0x757575);
    private static final Color C_EXIT_BORDER   = new Color(0xFF5722);
    private static final Color C_UMNR          = new Color(0x9C27B0);
    private static final Color C_PRM           = new Color(0xE91E63);
    private static final Color C_BLOCKED       = new Color(0x37474F);

    public SeatMapPanel(AppContext ctx) {
        this.ctx = ctx;
        setBackground(DcsTheme.BG_DARK);
        setLayout(new BorderLayout(8, 8));
        setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        JPanel header = new JPanel(new BorderLayout());
        header.setBackground(DcsTheme.HEADER_BG);
        header.setBorder(BorderFactory.createEmptyBorder(8, 12, 8, 12));
        header.add(DcsTheme.headerLabel("MAPA DE ASSENTOS — SEAT MAP"), BorderLayout.WEST);
        add(header, BorderLayout.NORTH);

        flightField   = DcsTheme.styledField(); flightField.setPreferredSize(new Dimension(100, 26));
        selectedLabel = new JLabel("Selecionado: —");
        selectedLabel.setFont(DcsTheme.FONT_BOLD); selectedLabel.setForeground(C_SELECTED);
        statsLabel    = new JLabel("");
        statsLabel.setFont(DcsTheme.FONT_SMALL); statsLabel.setForeground(DcsTheme.TEXT_DIM);
        aircraftLabel = new JLabel("Aeronave: —");
        aircraftLabel.setFont(DcsTheme.FONT_SMALL); aircraftLabel.setForeground(DcsTheme.ACCENT2);

        cabinPanel  = new JPanel();
        cabinPanel.setBackground(DcsTheme.BG_DARK);
        cabinScroll = new JScrollPane(cabinPanel);
        cabinScroll.setBackground(DcsTheme.BG_DARK);
        cabinScroll.getViewport().setBackground(DcsTheme.BG_DARK);
        cabinScroll.setBorder(BorderFactory.createLineBorder(DcsTheme.ACCENT));

        add(buildSidePanel(), BorderLayout.WEST);
        add(cabinScroll, BorderLayout.CENTER);
        add(buildLegend(), BorderLayout.SOUTH);
    }

    private JPanel buildSidePanel() {
        JPanel p = new JPanel(new GridBagLayout());
        p.setBackground(DcsTheme.BG_PANEL);
        p.setBorder(DcsTheme.panelBorder("Controles"));
        p.setPreferredSize(new Dimension(230, 0));
        GridBagConstraints g = new GridBagConstraints();
        g.insets = new Insets(5, 8, 5, 8);
        g.fill = GridBagConstraints.HORIZONTAL;
        g.anchor = GridBagConstraints.WEST;

        g.gridy = 0; g.gridx = 0; g.gridwidth = 1; g.weightx = 0;
        p.add(DcsTheme.fieldLabel("Voo:"), g);
        g.gridx = 1; g.weightx = 1;
        p.add(flightField, g);

        JButton load = DcsTheme.primaryButton("Carregar Mapa");
        load.addActionListener(e -> loadFlight());
        flightField.addActionListener(e -> loadFlight());
        g.gridy = 1; g.gridx = 0; g.gridwidth = 2;
        p.add(load, g);

        g.gridy = 2;
        p.add(aircraftLabel, g);

        g.gridy = 3;
        p.add(selectedLabel, g);

        g.gridy = 4;
        p.add(statsLabel, g);

        JSeparator sep = new JSeparator();
        sep.setForeground(DcsTheme.ACCENT);
        g.gridy = 5;
        p.add(sep, g);

        JButton btnAllowance = DcsTheme.primaryButton("Ver Franquia Bagagem");
        btnAllowance.addActionListener(e -> showBaggageAllowance());
        g.gridy = 6;
        p.add(btnAllowance, g);

        JButton btnRules = DcsTheme.primaryButton("Ver Regras CIA");
        btnRules.addActionListener(e -> showAirlineRules());
        g.gridy = 7;
        p.add(btnRules, g);

        JTextArea info = new JTextArea(
                "Clique: selecionar assento\n" +
                "Duplo clique: detalhes\n" +
                "Botão direito: menu\n\n" +
                "Cores:\n" +
                " ■ Verde = Econômica livre\n" +
                " ■ Azul  = Executiva livre\n" +
                " ■ Ouro  = 1ª Classe livre\n" +
                " ■ Roxo  = UMNR\n" +
                " ■ Rosa  = PRM");
        info.setEditable(false);
        info.setFont(DcsTheme.FONT_SMALL);
        info.setBackground(DcsTheme.BG_DARK);
        info.setForeground(DcsTheme.TEXT_DIM);
        info.setBorder(BorderFactory.createEmptyBorder(4, 4, 4, 4));
        g.gridy = 8; g.weighty = 1;
        p.add(info, g);

        return p;
    }

    private JPanel buildLegend() {
        JPanel p = new JPanel(new FlowLayout(FlowLayout.LEFT, 12, 4));
        p.setBackground(DcsTheme.HEADER_BG);
        p.setBorder(BorderFactory.createEmptyBorder(4, 8, 4, 8));

        addLegend(p, C_FIRST_FREE,    "1ª Cls Livre");
        addLegend(p, C_BUSINESS_FREE, "Exec Livre");
        addLegend(p, C_ECO_FREE,      "Eco Livre");
        addLegend(p, C_ECO_OCC,       "Ocupado");
        addLegend(p, C_BOARDED,       "Embarcado");
        addLegend(p, C_SELECTED,      "Selecionado");
        addLegend(p, C_UMNR,          "UMNR");
        addLegend(p, C_PRM,           "PRM");
        addLegend(p, C_BLOCKED,       "Bloqueado CIA");

        JLabel exitNote = new JLabel("| ▣ Borda vermelha = Saída de Emergência");
        exitNote.setFont(DcsTheme.FONT_SMALL);
        exitNote.setForeground(C_EXIT_BORDER);
        p.add(exitNote);

        return p;
    }

    private void addLegend(JPanel p, Color c, String label) {
        JPanel dot = new JPanel();
        dot.setBackground(c);
        dot.setPreferredSize(new Dimension(14, 14));
        dot.setBorder(BorderFactory.createLineBorder(Color.DARK_GRAY, 1));
        p.add(dot);
        JLabel l = new JLabel(label);
        l.setFont(DcsTheme.FONT_SMALL);
        l.setForeground(DcsTheme.TEXT_DIM);
        p.add(l);
    }

    // ── Carregamento e renderização ───────────────────────────────────────

    private void loadFlight() {
        String fn = flightField.getText().trim().toUpperCase();
        if (fn.isBlank()) return;
        try {
            currentFlight = ctx.flightService.getFlight(fn);
            selectedSeat  = null;
            selectedLabel.setText("Selecionado: —");

            // Info de aeronave e regras
            AircraftConfig cfg   = currentFlight.getAircraftConfig();
            AirlineBusinessRules rules = currentFlight.getBusinessRules();
            String aircraftInfo = currentFlight.getAircraft();
            if (cfg != null) aircraftInfo = cfg.getDisplayName();
            int maxPax = rules != null ? rules.getMaxPassengers() : currentFlight.getTotalSeats();
            int physical = cfg != null ? cfg.getPhysicalCapacity() : currentFlight.getTotalSeats();
            aircraftLabel.setText(String.format("<html>Aeronave: <b>%s</b><br>Máx CIA: <b>%d</b> / Físico: %d</html>",
                    aircraftInfo, maxPax, physical));

            renderCabin(currentFlight);
            updateStats(currentFlight);
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Erro", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void renderCabin(Flight flight) {
        cabinPanel.removeAll();
        List<Seat> seats = flight.getSeats();
        if (seats.isEmpty()) { cabinPanel.revalidate(); return; }

        AircraftConfig cfg   = flight.getAircraftConfig();
        int[] colLayout      = cfg != null ? cfg.getColumnLayout() : inferLayout(flight.getAircraft());
        String[] colLabels   = buildAllColLabels(colLayout);
        int colsPerRow       = totalCols(colLayout);
        int rows             = (int) Math.ceil((double) seats.size() / colsPerRow);

        int aisles   = colLayout.length - 1;
        int gridCols = 1 + colsPerRow + aisles;
        GridLayout gl = new GridLayout(rows + 1, gridCols, 2, 2);
        cabinPanel.setLayout(gl);
        cabinPanel.setBackground(DcsTheme.BG_DARK);

        // Cabeçalho de colunas
        cabinPanel.add(makeRowLabel(""));
        int ci = 0;
        for (int grpIdx = 0; grpIdx < colLayout.length; grpIdx++) {
            for (int c = 0; c < colLayout[grpIdx]; c++) {
                cabinPanel.add(makeColHeader(colLabels[ci++]));
            }
            if (grpIdx < colLayout.length - 1) cabinPanel.add(makeAisleGap());
        }

        // Fileiras de assentos
        int seatIdx = 0;
        for (int r = 1; r <= rows; r++) {
            boolean exitRow = flight.isExitRow(r);
            cabinPanel.add(makeRowLabel(exitRow ? r + "✦" : String.valueOf(r)));
            ci = 0;
            for (int grpIdx = 0; grpIdx < colLayout.length; grpIdx++) {
                for (int c = 0; c < colLayout[grpIdx]; c++) {
                    if (seatIdx < seats.size()) {
                        final Seat seat = seats.get(seatIdx++);
                        cabinPanel.add(makeSeatButton(seat, r, exitRow));
                    } else {
                        cabinPanel.add(makeBlockedLabel());
                    }
                    ci++;
                }
                if (grpIdx < colLayout.length - 1) cabinPanel.add(makeAisleGap());
            }
        }

        cabinPanel.revalidate();
        cabinPanel.repaint();
    }

    private JButton makeSeatButton(Seat seat, int row, boolean exitRow) {
        JButton btn = new JButton(seat.getNumber());
        btn.setFont(new Font("Segoe UI", Font.BOLD, 9));
        btn.setFocusPainted(false);
        btn.setBorderPainted(true);
        btn.setPreferredSize(new Dimension(36, 28));
        btn.setMargin(new Insets(0, 0, 0, 0));

        // Cor especial para UMNR/PRM
        Color bg = seatColor(seat);
        if (!seat.getNumber().equals(selectedSeat) && seat.getPassengerId() != null && !seat.isBoarded()) {
            var paxOpt = ctx.passengerRepo.findById(seat.getPassengerId());
            if (paxOpt.isPresent()) {
                Passenger pax = paxOpt.get();
                if (pax.isUmnr()) bg = C_UMNR;
                else if (pax.isPrm()) bg = C_PRM;
            }
        }

        btn.setBackground(bg);
        btn.setForeground(colorText(bg));

        if (exitRow)
            btn.setBorder(BorderFactory.createLineBorder(C_EXIT_BORDER, 2));
        else
            btn.setBorder(BorderFactory.createLineBorder(Color.DARK_GRAY, 1));

        btn.setToolTipText(buildTooltip(seat));

        btn.addMouseListener(new MouseAdapter() {
            @Override public void mouseClicked(MouseEvent e) {
                if (SwingUtilities.isRightMouseButton(e)) {
                    showSeatContextMenu(seat, btn, e.getX(), e.getY());
                } else if (e.getClickCount() == 2) {
                    showSeatDetail(seat);
                } else {
                    selectSeat(seat);
                }
            }
        });
        return btn;
    }

    private void selectSeat(Seat seat) {
        selectedSeat = seat.getNumber();
        selectedLabel.setText("Selecionado: " + seat.getNumber()
                + " [" + seat.getSeatClass().getLabel() + "]"
                + (seat.isAvailable() ? " — Livre" : " — Ocupado"));
        if (onSeatSelected != null && seat.isAvailable())
            onSeatSelected.accept(seat.getNumber());
        renderCabin(currentFlight);
    }

    // ── Menu de contexto no assento ───────────────────────────────────────

    private void showSeatContextMenu(Seat seat, JButton btn, int x, int y) {
        JPopupMenu menu = new JPopupMenu();
        menu.setBackground(DcsTheme.BG_PANEL);

        JMenuItem miInfo = menuItem("ℹ Informações do Assento");
        miInfo.addActionListener(e -> showSeatDetail(seat));
        menu.add(miInfo);

        if (seat.isAvailable()) {
            JMenuItem miSelect = menuItem("✔ Selecionar para Check-in");
            miSelect.addActionListener(e -> selectSeat(seat));
            menu.add(miSelect);
        }

        if (seat.getPassengerId() != null) {
            menu.addSeparator();
            JMenuItem miPax = menuItem("👤 Ver Passageiro");
            miPax.addActionListener(e -> showPassengerOnSeat(seat));
            menu.add(miPax);

            JMenuItem miBag = menuItem("🧳 Ver Bagagens");
            miBag.addActionListener(e -> showBaggageOnSeat(seat));
            menu.add(miBag);

            if (seat.isBoarded()) {
                JMenuItem miBoard = menuItem("✈ Embarcado — " + seat.getNumber());
                miBoard.setEnabled(false);
                menu.add(miBoard);
            }
        }

        menu.addSeparator();

        boolean exitRow = currentFlight != null && currentFlight.isExitRow(extractRow(seat.getNumber()));
        if (exitRow) {
            JMenuItem miExit = menuItem("⚠ Fileira de Saída de Emergência");
            miExit.setForeground(C_EXIT_BORDER);
            miExit.setEnabled(false);
            menu.add(miExit);
        }

        // Classe do assento
        JMenuItem miCls = menuItem("Classe: " + seat.getSeatClass().getLabel());
        miCls.setEnabled(false);
        menu.add(miCls);

        menu.show(btn, x, y);
    }

    private void showSeatDetail(Seat seat) {
        String info;
        if (seat.getPassengerId() != null) {
            Passenger pax = ctx.passengerRepo.findById(seat.getPassengerId()).orElse(null);
            String paxName = pax != null ? pax.getFullName() : seat.getPassengerId();
            String flags   = pax != null ? (pax.isUmnr() ? "UMNR " : "") + (pax.isPrm() ? pax.getPrmType() : "") : "";
            info = "Assento  : " + seat.getNumber() + "\n" +
                   "Classe   : " + seat.getSeatClass().getLabel() + "\n" +
                   "Passageiro: " + paxName + "\n" +
                   "Flags    : " + (flags.isBlank() ? "—" : flags) + "\n" +
                   "Status   : " + (seat.isBoarded() ? "✈ Embarcado" : "✔ Check-in realizado");
        } else {
            boolean exitRow = currentFlight != null && currentFlight.isExitRow(extractRow(seat.getNumber()));
            info = "Assento  : " + seat.getNumber() + "\n" +
                   "Classe   : " + seat.getSeatClass().getLabel() + "\n" +
                   "Status   : DISPONÍVEL\n" +
                   (exitRow ? "⚠ SAÍDA DE EMERGÊNCIA — RBAC 121 §121.310" : "");
        }
        JOptionPane.showMessageDialog(this, info, "Assento " + seat.getNumber(),
                JOptionPane.INFORMATION_MESSAGE);
    }

    private void showPassengerOnSeat(Seat seat) {
        if (seat.getPassengerId() == null) return;
        ctx.passengerRepo.findById(seat.getPassengerId()).ifPresent(pax -> {
            String umnrInfo = "";
            if (pax.isUmnr() && pax.getUmnrInfo() != null) {
                UmnrInfo u = pax.getUmnrInfo();
                umnrInfo = "\n\n[UMNR] Resp.Origem: " + u.getGuardianNameOrigin()
                        + "\n[UMNR] Resp.Destino: " + u.getGuardianNameDestination();
            }
            String msg = String.format(
                "Nome     : %s%nDocumento: %s (%s)%nPNR      : %s%nNac.     : %s%n%s",
                pax.getFullName(), pax.getDocumentNumber(), pax.getDocumentType(),
                pax.getPnr(), pax.getNationality(), umnrInfo);
            JOptionPane.showMessageDialog(this, msg, "Passageiro — " + seat.getNumber(),
                    JOptionPane.INFORMATION_MESSAGE);
        });
    }

    private void showBaggageOnSeat(Seat seat) {
        if (seat.getPassengerId() == null || currentFlight == null) return;
        var bags = ctx.baggageService.getPassengerBaggageOnFlight(
                seat.getPassengerId(), currentFlight.getFlightNumber());
        if (bags.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Nenhuma bagagem registrada.", "Bagagens",
                    JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        StringBuilder sb = new StringBuilder("Bagagens — Assento " + seat.getNumber() + "\n\n");
        bags.forEach(b -> sb.append(String.format("  Tag: %-12s  %.1f kg  %s%n",
                b.getTagNumber(), b.getWeightKg(), b.statusLabel())));
        JOptionPane.showMessageDialog(this, sb.toString(), "Bagagens", JOptionPane.INFORMATION_MESSAGE);
    }

    private void showBaggageAllowance() {
        if (currentFlight == null || currentFlight.getBusinessRules() == null) {
            JOptionPane.showMessageDialog(this, "Carregue um voo primeiro.", "Franquia",
                    JOptionPane.WARNING_MESSAGE);
            return;
        }
        String text = ctx.baggageRulesService.formatAllowanceSummary(currentFlight.getBusinessRules());
        JTextArea ta = new JTextArea(text);
        ta.setFont(DcsTheme.FONT_MONO);
        ta.setEditable(false);
        JOptionPane.showMessageDialog(this, new JScrollPane(ta), "Franquia de Bagagem",
                JOptionPane.INFORMATION_MESSAGE);
    }

    private void showAirlineRules() {
        if (currentFlight == null) {
            JOptionPane.showMessageDialog(this, "Carregue um voo primeiro.", "Regras CIA",
                    JOptionPane.WARNING_MESSAGE);
            return;
        }
        AirlineBusinessRules rules = currentFlight.getBusinessRules();
        AircraftConfig cfg = currentFlight.getAircraftConfig();
        StringBuilder sb = new StringBuilder();
        sb.append("═══ REGRAS DE NEGÓCIO DA COMPANHIA ═══\n\n");
        sb.append("Voo         : ").append(currentFlight.getFlightNumber()).append("\n");
        sb.append("Aeronave    : ").append(currentFlight.getAircraft());
        if (cfg != null) sb.append(" — ").append(cfg.getDisplayName());
        sb.append("\n");
        if (cfg != null)
            sb.append("Cap. Física : ").append(cfg.getPhysicalCapacity()).append(" assentos\n");
        if (rules != null) {
            sb.append("Máx. Pax CIA: ").append(rules.getMaxPassengers())
              .append(" passageiros [REGRA DE NEGÓCIO]\n\n");
            if (cfg != null && rules.getMaxPassengers() < cfg.getPhysicalCapacity()) {
                sb.append("⚠ A CIA limita a ").append(rules.getMaxPassengers())
                  .append(" pax embora a aeronave comporte ").append(cfg.getPhysicalCapacity()).append(".\n\n");
            }
            sb.append("CI deadline : ").append(rules.getCheckInDeadlineDomesticMin())
              .append(" min antes (doméstico) / ")
              .append(rules.getCheckInDeadlineIntlMin()).append(" min (internacional)\n");
            sb.append("Embarque    : fecha ").append(rules.getBoardingDeadlineMin())
              .append(" min antes da decolagem\n");
            sb.append("UMNR faixa  : ").append(rules.getMinUmnrAge())
              .append("–").append(rules.getMaxUmnrAge()).append(" anos\n\n");
            sb.append("Grupos de embarque:\n");
            rules.getBoardingGroups().forEach(g ->
                sb.append("  ").append(g.getCode()).append(" — ").append(g.getName()).append("\n"));
        }
        sb.append("\nANAC Res.400/2016 | RBAC 121 | IATA AHM 562");
        JTextArea ta = new JTextArea(sb.toString());
        ta.setFont(DcsTheme.FONT_MONO);
        ta.setEditable(false);
        JOptionPane.showMessageDialog(this, new JScrollPane(ta), "Regras da Companhia",
                JOptionPane.INFORMATION_MESSAGE);
    }

    // ── Stats ─────────────────────────────────────────────────────────────

    private void updateStats(Flight flight) {
        long total  = flight.getSeats().size();
        long occ    = flight.countCheckedIn();
        long board  = flight.countBoarded();
        long free   = total - occ;
        int  maxPax = flight.getBusinessRules() != null
                ? flight.getBusinessRules().getMaxPassengers() : (int) total;
        statsLabel.setText(String.format(
                "<html>Total: <b>%d</b>  Livres: %d<br>CI: %d  Emb: %d  Máx CIA: %d</html>",
                total, free, occ, board, maxPax));
    }

    // ── Helpers de cor ────────────────────────────────────────────────────

    private Color seatColor(Seat s) {
        if (s.getNumber().equals(selectedSeat)) return C_SELECTED;
        if (s.isBoarded()) return C_BOARDED;
        if (!s.isAvailable()) {
            return switch (s.getSeatClass()) {
                case FIRST    -> C_FIRST_OCC;
                case BUSINESS -> C_BUSINESS_OCC;
                default       -> C_ECO_OCC;
            };
        }
        return switch (s.getSeatClass()) {
            case FIRST    -> C_FIRST_FREE;
            case BUSINESS -> C_BUSINESS_FREE;
            default       -> C_ECO_FREE;
        };
    }

    private Color colorText(Color bg) {
        double lum = 0.299 * bg.getRed() + 0.587 * bg.getGreen() + 0.114 * bg.getBlue();
        return lum > 140 ? Color.BLACK : Color.WHITE;
    }

    private String buildTooltip(Seat s) {
        StringBuilder tt = new StringBuilder(s.getNumber() + " | " + s.getSeatClass().getLabel());
        if (s.getPassengerId() != null) {
            ctx.passengerRepo.findById(s.getPassengerId()).ifPresent(pax -> {
                tt.append(" | ").append(pax.getFullName());
                if (pax.isUmnr())  tt.append(" [UMNR]");
                if (pax.isPrm())   tt.append(" [").append(pax.getPrmType()).append("]");
            });
        } else {
            tt.append(" | LIVRE");
        }
        return tt.toString();
    }

    // ── Layout helpers ────────────────────────────────────────────────────

    private int[] inferLayout(String aircraft) {
        if (aircraft == null) return new int[]{3, 3};
        String a = aircraft.toUpperCase();
        if (a.contains("E19") || a.contains("E17") || a.contains("E95") || a.contains("E90"))
            return new int[]{2, 2};
        if (a.contains("380") || a.contains("388"))
            return new int[]{3, 4, 3};
        if (a.contains("77"))
            return new int[]{3, 3, 3};
        return new int[]{3, 3};
    }

    private int totalCols(int[] layout) {
        int sum = 0;
        for (int c : layout) sum += c;
        return sum;
    }

    private String[] buildAllColLabels(int[] layout) {
        String[] all = {"A","B","C","D","E","F","G","H","J","K"};
        String[] labels = new String[totalCols(layout)];
        for (int i = 0; i < labels.length; i++) labels[i] = all[i];
        return labels;
    }

    private int extractRow(String seat) {
        if (seat == null) return 0;
        try { return Integer.parseInt(seat.replaceAll("[^0-9]", "")); }
        catch (NumberFormatException e) { return 0; }
    }

    // ── Component factories ───────────────────────────────────────────────

    private JLabel makeRowLabel(String text) {
        JLabel l = new JLabel(text, SwingConstants.CENTER);
        l.setFont(new Font("Segoe UI", Font.BOLD, 10));
        l.setForeground(DcsTheme.TEXT_DIM);
        l.setPreferredSize(new Dimension(28, 28));
        return l;
    }

    private JLabel makeColHeader(String text) {
        JLabel l = new JLabel(text, SwingConstants.CENTER);
        l.setFont(new Font("Segoe UI", Font.BOLD, 10));
        l.setForeground(DcsTheme.ACCENT2);
        l.setPreferredSize(new Dimension(36, 20));
        return l;
    }

    private JLabel makeAisleGap() {
        JLabel l = new JLabel("  ");
        l.setPreferredSize(new Dimension(16, 28));
        return l;
    }

    private JLabel makeBlockedLabel() {
        JLabel l = new JLabel("—", SwingConstants.CENTER);
        l.setBackground(C_BLOCKED);
        l.setForeground(Color.GRAY);
        l.setOpaque(true);
        l.setPreferredSize(new Dimension(36, 28));
        l.setFont(new Font("Segoe UI", Font.PLAIN, 9));
        l.setToolTipText("Assento bloqueado pela CIA");
        return l;
    }

    private JMenuItem menuItem(String text) {
        JMenuItem mi = new JMenuItem(text);
        mi.setBackground(DcsTheme.BG_PANEL);
        mi.setForeground(DcsTheme.TEXT_MAIN);
        mi.setFont(DcsTheme.FONT_SMALL);
        return mi;
    }

    // ── API pública ───────────────────────────────────────────────────────

    public String getSelectedSeat() { return selectedSeat; }
    public void setOnSeatSelected(Consumer<String> cb) { this.onSeatSelected = cb; }
    public void loadFlightExternal(String fn) {
        flightField.setText(fn);
        loadFlight();
    }
}
