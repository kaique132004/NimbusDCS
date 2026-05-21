package br.edu.dcs.ui;

import br.edu.dcs.model.*;
import br.edu.dcs.service.AppContext;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.time.format.DateTimeFormatter;
import java.util.List;

public class BoardingPanel extends JPanel {
    private static final DateTimeFormatter FMT = DateTimeFormatter.ofPattern("HH:mm:ss");

    private final AppContext ctx;
    private final JTextField flightField, lastNameField, idField;
    private final JComboBox<String> scanModeCombo;
    private final JLabel statusLabel, statsLabel;
    private DefaultTableModel boardedModel, pendingModel;
    private JTable tBoarded, tPending;
    private final JProgressBar progressBar;

    private static final String[] SCAN_MODES = {
        "Sobrenome + Assento",
        "Sobrenome + Sequência",
        "Sequência (Barcode)",
        "ID Passageiro (legado)"
    };

    public BoardingPanel(AppContext ctx) {
        this.ctx = ctx;
        setBackground(DcsTheme.BG_DARK);
        setLayout(new BorderLayout(8, 8));
        setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        JPanel header = new JPanel(new BorderLayout());
        header.setBackground(DcsTheme.HEADER_BG);
        header.setBorder(BorderFactory.createEmptyBorder(8, 12, 8, 12));
        header.add(DcsTheme.headerLabel("BOARDING CONTROL — GESTÃO DE EMBARQUE"), BorderLayout.WEST);
        add(header, BorderLayout.NORTH);

        flightField   = DcsTheme.styledField(); flightField.setPreferredSize(new Dimension(100, 26));
        lastNameField = DcsTheme.styledField(); lastNameField.setPreferredSize(new Dimension(120, 26));
        lastNameField.setToolTipText("Sobrenome conforme documento de identidade");
        idField       = DcsTheme.styledField(); idField.setPreferredSize(new Dimension(120, 26));

        scanModeCombo = new JComboBox<>(SCAN_MODES);
        scanModeCombo.setBackground(DcsTheme.BG_PANEL);
        scanModeCombo.setForeground(DcsTheme.TEXT_MAIN);

        statusLabel = new JLabel("—");
        statusLabel.setFont(DcsTheme.FONT_TITLE);
        statusLabel.setForeground(DcsTheme.SUCCESS);

        statsLabel = new JLabel("PAX: 0 / 0");
        statsLabel.setFont(DcsTheme.FONT_BOLD);
        statsLabel.setForeground(DcsTheme.TEXT_MAIN);

        progressBar = new JProgressBar(0, 100);
        progressBar.setStringPainted(true);
        progressBar.setBackground(DcsTheme.BG_PANEL);
        progressBar.setForeground(DcsTheme.SUCCESS);
        progressBar.setFont(DcsTheme.FONT_BOLD);
        progressBar.setPreferredSize(new Dimension(0, 20));

        JSplitPane center = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT,
                buildControlPanel(), buildListsPanel());
        center.setDividerLocation(360);
        center.setBackground(DcsTheme.BG_DARK);
        center.setBorder(null);
        add(center, BorderLayout.CENTER);
    }

    private JPanel buildControlPanel() {
        JPanel p = new JPanel(new GridBagLayout());
        p.setBackground(DcsTheme.BG_PANEL);
        p.setBorder(DcsTheme.panelBorder("Scanner de Embarque — Gate"));
        GridBagConstraints g = new GridBagConstraints();
        g.insets = new Insets(6, 8, 6, 8);
        g.anchor = GridBagConstraints.WEST;
        g.fill   = GridBagConstraints.HORIZONTAL;

        addRow(p, g, 0, "Voo:", flightField);

        g.gridy = 1; g.gridx = 0; g.gridwidth = 1; g.weightx = 0;
        p.add(DcsTheme.fieldLabel("Modo Scan:"), g);
        g.gridx = 1; g.weightx = 1;
        p.add(scanModeCombo, g);

        final JLabel dynLabel = new JLabel("Sobrenome:");
        dynLabel.setFont(DcsTheme.FONT_SMALL);
        dynLabel.setForeground(DcsTheme.TEXT_DIM);
        addRow(p, g, 2, "Sobrenome:", lastNameField);

        final JLabel idLabel = new JLabel("Assento:");
        idLabel.setFont(DcsTheme.FONT_SMALL);
        idLabel.setForeground(DcsTheme.TEXT_DIM);
        g.gridy = 3; g.gridx = 0; g.gridwidth = 1; g.weightx = 0;
        p.add(idLabel, g);
        g.gridx = 1; g.weightx = 1;
        p.add(idField, g);

        // Atualiza label do campo ID conforme modo
        scanModeCombo.addActionListener(e -> {
            int mode = scanModeCombo.getSelectedIndex();
            idLabel.setText(switch (mode) {
                case 0 -> "Assento:";
                case 1 -> "Sequência BP:";
                case 2 -> "Sequência BP:";
                default -> "ID Passageiro:";
            });
            lastNameField.setEnabled(mode < 3);
            lastNameField.setBackground(mode < 3 ? DcsTheme.BG_DARK : DcsTheme.BG_PANEL);
        });

        JButton scan = DcsTheme.successButton("⊳ SCAN / EMBARCAR");
        scan.setPreferredSize(new Dimension(200, 36));
        scan.addActionListener(e -> scanPassenger());

        // Enter no campo idField dispara scan
        idField.addActionListener(e -> scanPassenger());

        JButton refresh = DcsTheme.primaryButton("Atualizar Listas");
        refresh.addActionListener(e -> refresh());

        JButton showGroups = DcsTheme.primaryButton("Ver Grupos de Embarque");
        showGroups.addActionListener(e -> showBoardingGroups());

        g.gridy = 4; g.gridx = 0; g.gridwidth = 2;
        p.add(scan, g);
        g.gridy = 5;
        p.add(refresh, g);
        g.gridy = 6;
        p.add(showGroups, g);

        g.gridy = 7;
        JPanel statusPanel = new JPanel(new BorderLayout(4, 4));
        statusPanel.setBackground(DcsTheme.BG_PANEL);
        statusPanel.add(DcsTheme.fieldLabel("Último resultado:"), BorderLayout.NORTH);
        statusPanel.add(statusLabel, BorderLayout.CENTER);
        p.add(statusPanel, g);

        g.gridy = 8;
        p.add(statsLabel, g);

        g.gridy = 9;
        p.add(progressBar, g);

        // Legenda
        JTextArea hint = new JTextArea(
                "Modos de scan:\n" +
                "• Sobrenome + Assento: agente\n  digita sobrenome e assento\n" +
                "• Sobrenome + Seq: agente verifica\n  cartão de embarque\n" +
                "• Sequência: leitura automática\n  de barcode/QR code\n" +
                "• Botão direito na lista:\n  opções adicionais");
        hint.setEditable(false);
        hint.setFont(DcsTheme.FONT_SMALL);
        hint.setBackground(DcsTheme.BG_DARK);
        hint.setForeground(DcsTheme.TEXT_DIM);
        hint.setBorder(BorderFactory.createEmptyBorder(4, 4, 4, 4));
        g.gridy = 10; g.weighty = 1;
        p.add(hint, g);

        return p;
    }

    private JPanel buildListsPanel() {
        String[] cols = {"Seq", "Passageiro", "Assento", "Classe", "Hora Embarque", "Grupo"};
        boardedModel = new DefaultTableModel(cols, 0) {
            public boolean isCellEditable(int r, int c) { return false; }
        };
        String[] cols2 = {"Seq", "PNR", "Passageiro", "Assento", "Classe", "Grupo", "Flags"};
        pendingModel = new DefaultTableModel(cols2, 0) {
            public boolean isCellEditable(int r, int c) { return false; }
        };

        tBoarded = new JTable(boardedModel);
        DcsTheme.styleTable(tBoarded);
        installBoardedContextMenu(tBoarded);

        tPending = new JTable(pendingModel);
        DcsTheme.styleTable(tPending);
        installPendingContextMenu(tPending);

        JPanel bPanel = new JPanel(new BorderLayout());
        bPanel.setBackground(DcsTheme.BG_DARK);
        bPanel.setBorder(DcsTheme.panelBorder("Embarcados"));
        bPanel.add(DcsTheme.styledScroll(tBoarded), BorderLayout.CENTER);

        JPanel pPanel = new JPanel(new BorderLayout());
        pPanel.setBackground(DcsTheme.BG_DARK);
        pPanel.setBorder(DcsTheme.panelBorder("Aguardando Embarque"));
        pPanel.add(DcsTheme.styledScroll(tPending), BorderLayout.CENTER);

        JSplitPane sp = new JSplitPane(JSplitPane.VERTICAL_SPLIT, bPanel, pPanel);
        sp.setResizeWeight(0.5);
        sp.setBackground(DcsTheme.BG_DARK);
        sp.setBorder(null);

        JPanel wrap = new JPanel(new BorderLayout());
        wrap.setBackground(DcsTheme.BG_DARK);
        wrap.add(sp, BorderLayout.CENTER);
        return wrap;
    }

    private void installBoardedContextMenu(JTable table) {
        table.addMouseListener(new MouseAdapter() {
            @Override public void mousePressed(MouseEvent e)  { if (e.isPopupTrigger()) show(e); }
            @Override public void mouseReleased(MouseEvent e) { if (e.isPopupTrigger()) show(e); }
            private void show(MouseEvent e) {
                int row = table.rowAtPoint(e.getPoint());
                if (row >= 0) table.setRowSelectionInterval(row, row);
                JPopupMenu menu = new JPopupMenu();
                menu.setBackground(DcsTheme.BG_PANEL);
                JMenuItem mi = menuItem("Ver Detalhes");
                mi.addActionListener(ev -> showBoardedDetail(row));
                menu.add(mi);
                menu.show(table, e.getX(), e.getY());
            }
        });
    }

    private void installPendingContextMenu(JTable table) {
        table.addMouseListener(new MouseAdapter() {
            @Override public void mousePressed(MouseEvent e)  { if (e.isPopupTrigger()) show(e); }
            @Override public void mouseReleased(MouseEvent e) { if (e.isPopupTrigger()) show(e); }
            private void show(MouseEvent e) {
                int row = table.rowAtPoint(e.getPoint());
                if (row >= 0) table.setRowSelectionInterval(row, row);
                JPopupMenu menu = new JPopupMenu();
                menu.setBackground(DcsTheme.BG_PANEL);

                JMenuItem miEmbarcar = menuItem("Embarcar Este Passageiro");
                miEmbarcar.addActionListener(ev -> boardFromTable(row));
                menu.add(miEmbarcar);

                JMenuItem miPreen = menuItem("Preencher Campo de Scan");
                miPreen.addActionListener(ev -> fillFromPending(row));
                menu.add(miPreen);

                menu.addSeparator();

                JMenuItem miDetail = menuItem("Ver Detalhes do Passageiro");
                miDetail.addActionListener(ev -> showPendingDetail(row));
                menu.add(miDetail);

                JMenuItem miBag = menuItem("Ver Bagagens");
                miBag.addActionListener(ev -> showPendingBaggage(row));
                menu.add(miBag);

                JMenuItem miNoShow = menuItem("Marcar como No-Show");
                miNoShow.setForeground(DcsTheme.DANGER);
                miNoShow.addActionListener(ev -> markNoShow(row));
                menu.add(miNoShow);

                menu.show(table, e.getX(), e.getY());
            }
        });
    }

    // ── Lógica de scan ────────────────────────────────────────────────────

    private void scanPassenger() {
        String flight = flightField.getText().trim().toUpperCase();
        String lastName = lastNameField.getText().trim().toUpperCase();
        String id     = idField.getText().trim().toUpperCase();
        int mode      = scanModeCombo.getSelectedIndex();

        if (flight.isBlank() || id.isBlank()) {
            showStatus("Preencha o voo e o campo de identificação.", false);
            return;
        }
        try {
            BoardingPass bp;
            switch (mode) {
                case 0: // Sobrenome + Assento
                    bp = ctx.boardingService.scanByLastNameAndSeat(flight, lastName, id);
                    break;
                case 1: // Sobrenome + Sequência
                    bp = ctx.boardingService.scanByLastNameAndSeq(flight, lastName, id);
                    break;
                case 2: // Sequência (barcode)
                    bp = ctx.boardingService.scanBySequence(flight, id);
                    break;
                default: // ID legado
                    bp = ctx.boardingService.scanBoardingPass(flight, id);
                    break;
            }

            // Verifica restrições de assento
            Flight f = ctx.flightService.getFlight(flight);
            Passenger pax = ctx.passengerRepo.findById(bp.getPassengerId()).orElse(null);
            String warningsStr = "";
            if (pax != null && f.getBusinessRules() != null) {
                var warnings = ctx.boardingRulesService.validateSeatRestrictions(bp, pax, f);
                if (!warnings.isEmpty()) {
                    warningsStr = "\n⚠ " + String.join("\n⚠ ", warnings);
                }
            }

            String umnrNote = (pax != null && pax.isUmnr()) ? "\n★ UMNR — notificar tripulação" : "";
            String prmNote  = (pax != null && pax.isPrm())  ? "\n♿ " + pax.getPrmType()        : "";

            showStatus("✔  " + bp.getPassengerName() +
                    "  ASSENTO: " + bp.getSeat() +
                    "  " + bp.getBoardedAt().format(FMT) +
                    umnrNote + prmNote + warningsStr, true);
            idField.setText("");
            refresh();

            // Publica evento de embarque no Kafka
            ctx.kafkaProducer.publishBoarding(
                new br.edu.dcs.service.kafka.DcsKafkaEvent.Builder(
                        br.edu.dcs.service.kafka.DcsKafkaEvent.EventType.PASSENGER_BOARDED)
                    .flightNumber(flight)
                    .passengerId(bp.getPassengerId())
                    .seatNumber(bp.getSeat())
                    .build());

        } catch (Exception ex) {
            showStatus(ex.getMessage(), false);
        }
    }

    private void boardFromTable(int row) {
        if (row < 0 || row >= pendingModel.getRowCount()) return;
        String seq    = (String) pendingModel.getValueAt(row, 0);
        String flight = flightField.getText().trim().toUpperCase();
        if (flight.isBlank()) { showStatus("Defina o número do voo primeiro.", false); return; }
        try {
            BoardingPass bp = ctx.boardingService.scanBySequence(flight, seq);
            showStatus("✔ Embarcado: " + bp.getPassengerName() + "  " + bp.getSeat(), true);
            refresh();
        } catch (Exception ex) { showStatus(ex.getMessage(), false); }
    }

    private void fillFromPending(int row) {
        if (row < 0 || row >= pendingModel.getRowCount()) return;
        String name = (String) pendingModel.getValueAt(row, 2);
        String seat = (String) pendingModel.getValueAt(row, 3);
        if (name.contains("/")) lastNameField.setText(name.substring(0, name.indexOf("/")));
        idField.setText(seat);
        scanModeCombo.setSelectedIndex(0);
    }

    private void showBoardedDetail(int row) {
        if (row < 0 || row >= boardedModel.getRowCount()) return;
        String seq  = (String) boardedModel.getValueAt(row, 0);
        String name = (String) boardedModel.getValueAt(row, 1);
        String seat = (String) boardedModel.getValueAt(row, 2);
        String hora = (String) boardedModel.getValueAt(row, 4);
        JOptionPane.showMessageDialog(this,
                String.format("SEQ: %s%nPassageiro: %s%nAssento: %s%nHora Embarque: %s", seq, name, seat, hora),
                "Passageiro Embarcado", JOptionPane.INFORMATION_MESSAGE);
    }

    private void showPendingDetail(int row) {
        if (row < 0 || row >= pendingModel.getRowCount()) return;
        String name  = (String) pendingModel.getValueAt(row, 2);
        String seat  = (String) pendingModel.getValueAt(row, 3);
        String cls   = (String) pendingModel.getValueAt(row, 4);
        String grp   = (String) pendingModel.getValueAt(row, 5);
        String flags = (String) pendingModel.getValueAt(row, 6);
        JOptionPane.showMessageDialog(this,
                String.format("Passageiro: %s%nAssento: %s%nClasse: %s%nGrupo: %s%nFlags: %s",
                        name, seat, cls, grp, flags.isBlank() ? "—" : flags),
                "Aguardando Embarque", JOptionPane.INFORMATION_MESSAGE);
    }

    private void showPendingBaggage(int row) {
        if (row < 0 || row >= pendingModel.getRowCount()) return;
        // busca por sequência — encontra o BP
        String seq    = (String) pendingModel.getValueAt(row, 0);
        String flight = flightField.getText().trim().toUpperCase();
        if (flight.isBlank()) return;
        ctx.boardingPassRepo.findByFlight(flight).stream()
            .filter(bp -> bp.getSequenceNumber().equals(seq))
            .findFirst()
            .ifPresent(bp -> {
                var bags = ctx.baggageService.getPassengerBaggageOnFlight(bp.getPassengerId(), flight);
                StringBuilder sb = new StringBuilder("Bagagens de " + bp.getPassengerName() + "\n\n");
                if (bags.isEmpty()) { sb.append("Nenhuma bagagem registrada."); }
                else bags.forEach(b -> sb.append(String.format("  Tag: %s  %.1f kg  %s%n",
                        b.getTagNumber(), b.getWeightKg(), b.statusLabel())));
                JOptionPane.showMessageDialog(this, sb.toString(), "Bagagens", JOptionPane.INFORMATION_MESSAGE);
            });
    }

    private void markNoShow(int row) {
        if (row < 0 || row >= pendingModel.getRowCount()) return;
        String name = (String) pendingModel.getValueAt(row, 2);
        int confirm = JOptionPane.showConfirmDialog(this,
                "Marcar " + name + " como NO-SHOW?\nAs bagagens serão offloaded.",
                "No-Show", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
        if (confirm != JOptionPane.YES_OPTION) return;
        showStatus("NO-SHOW registrado para " + name + " — remover bagagens do porão.", false);
        // Em produção: offload de bagagens + notificação de operações
    }

    private void showBoardingGroups() {
        String flight = flightField.getText().trim().toUpperCase();
        if (flight.isBlank()) {
            JOptionPane.showMessageDialog(this, "Defina o número do voo.", "Grupos de Embarque",
                    JOptionPane.WARNING_MESSAGE);
            return;
        }
        try {
            Flight f = ctx.flightService.getFlight(flight);
            AirlineBusinessRules rules = f.getBusinessRules();
            if (rules == null) {
                JOptionPane.showMessageDialog(this, "Regras de embarque não configuradas para este voo.",
                        "Grupos de Embarque", JOptionPane.WARNING_MESSAGE);
                return;
            }
            StringBuilder sb = new StringBuilder();
            sb.append("═══ GRUPOS DE EMBARQUE — " + flight + " ═══\n\n");
            rules.getBoardingGroups().forEach(grp ->
                sb.append(String.format("  %s — %s%n    %s%n%n",
                        grp.getCode(), grp.getName(), grp.getDescription())));
            sb.append("ANAC Res. 400/2016 | IATA AHM 562");
            JTextArea ta = new JTextArea(sb.toString());
            ta.setFont(DcsTheme.FONT_MONO);
            ta.setEditable(false);
            JOptionPane.showMessageDialog(this, new JScrollPane(ta),
                    "Grupos de Embarque", JOptionPane.INFORMATION_MESSAGE);
        } catch (Exception ex) {
            showStatus(ex.getMessage(), false);
        }
    }

    // ── Refresh ───────────────────────────────────────────────────────────

    private void refresh() {
        String flight = flightField.getText().trim().toUpperCase();
        boardedModel.setRowCount(0);
        pendingModel.setRowCount(0);
        if (flight.isBlank()) return;

        AirlineBusinessRules rules = null;
        try {
            Flight f = ctx.flightService.getFlight(flight);
            rules = f.getBusinessRules();
        } catch (Exception ignored) {}

        List<BoardingPass> boarded = ctx.boardingService.getBoardedList(flight);
        for (BoardingPass bp : boarded) {
            String grp = "";
            Passenger pax = ctx.passengerRepo.findById(bp.getPassengerId()).orElse(null);
            if (rules != null)
                grp = ctx.boardingRulesService.determineBoardingGroup(bp, pax, rules);
            boardedModel.addRow(new Object[]{
                bp.getSequenceNumber(), bp.getPassengerName(), bp.getSeat(),
                bp.getSeatClass().getLabel(),
                bp.getBoardedAt() != null ? bp.getBoardedAt().format(FMT) : "",
                grp
            });
        }

        List<BoardingPass> pending = ctx.boardingService.getNotBoardedList(flight);
        for (BoardingPass bp : pending) {
            String grp = "";
            String flags = "";
            Passenger pax = ctx.passengerRepo.findById(bp.getPassengerId()).orElse(null);
            if (rules != null)
                grp = ctx.boardingRulesService.determineBoardingGroup(bp, pax, rules);
            if (pax != null) {
                if (pax.isUmnr())   flags += "UMNR ";
                if (pax.isPrm())    flags += pax.getPrmType() != null ? pax.getPrmType() : "PRM";
                if (pax.isInfantLap()) flags += "INF";
            }
            pendingModel.addRow(new Object[]{
                bp.getSequenceNumber(), bp.getPnr(), bp.getPassengerName(),
                bp.getSeat(), bp.getSeatClass().getLabel(), grp, flags.trim()
            });
        }

        int total = boarded.size() + pending.size();
        statsLabel.setText(String.format("Embarcados: %d / %d", boarded.size(), total));
        if (total > 0) {
            int pct = (int)((double) boarded.size() / total * 100);
            progressBar.setValue(pct);
            progressBar.setString(pct + "%  (" + boarded.size() + "/" + total + ")");
        } else {
            progressBar.setValue(0);
        }
    }

    private void showStatus(String msg, boolean ok) {
        statusLabel.setForeground(ok ? DcsTheme.SUCCESS : DcsTheme.DANGER);
        statusLabel.setText("<html>" + msg.replace("\n", "<br>") + "</html>");
    }

    private void addRow(JPanel p, GridBagConstraints g, int row, String lbl, JComponent field) {
        g.gridy = row; g.gridx = 0; g.gridwidth = 1; g.weightx = 0;
        p.add(DcsTheme.fieldLabel(lbl), g);
        g.gridx = 1; g.weightx = 1;
        p.add(field, g);
    }

    private JMenuItem menuItem(String text) {
        JMenuItem mi = new JMenuItem(text);
        mi.setBackground(DcsTheme.BG_PANEL);
        mi.setForeground(DcsTheme.TEXT_MAIN);
        mi.setFont(DcsTheme.FONT_SMALL);
        return mi;
    }
}
