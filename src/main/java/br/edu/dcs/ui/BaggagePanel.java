package br.edu.dcs.ui;

import br.edu.dcs.model.*;
import br.edu.dcs.service.AppContext;
import br.edu.dcs.service.BaggageRulesService;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.List;

public class BaggagePanel extends JPanel {

    private final AppContext ctx;
    private final JTextField flightField, passengerIdField, weightField, tagField;
    private final JComboBox<Baggage.BaggageType> typeCombo;
    private final DefaultTableModel tableModel;
    private final JLabel totalWeightLabel;
    private final JTextArea rulesArea;
    private JTable table;

    public BaggagePanel(AppContext ctx) {
        this.ctx = ctx;
        setBackground(DcsTheme.BG_DARK);
        setLayout(new BorderLayout(8, 8));
        setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        JPanel header = new JPanel(new BorderLayout());
        header.setBackground(DcsTheme.HEADER_BG);
        header.setBorder(BorderFactory.createEmptyBorder(8, 12, 8, 12));
        header.add(DcsTheme.headerLabel("BAGAGEM — REGISTRO, RASTREAMENTO E REGRAS  |  ANAC Res.400 | IATA AHM 751"), BorderLayout.WEST);
        add(header, BorderLayout.NORTH);

        flightField      = DcsTheme.styledField(); flightField.setPreferredSize(new Dimension(100, 26));
        passengerIdField = DcsTheme.styledField(); passengerIdField.setPreferredSize(new Dimension(100, 26));
        weightField      = DcsTheme.styledField(); weightField.setPreferredSize(new Dimension(80, 26));
        tagField         = DcsTheme.styledField(); tagField.setPreferredSize(new Dimension(130, 26));
        typeCombo        = new JComboBox<>(Baggage.BaggageType.values());
        typeCombo.setBackground(DcsTheme.BG_PANEL);
        typeCombo.setForeground(DcsTheme.TEXT_MAIN);
        totalWeightLabel = new JLabel("Peso Total: 0.0 kg");
        totalWeightLabel.setFont(DcsTheme.FONT_BOLD);
        totalWeightLabel.setForeground(DcsTheme.ACCENT2);

        rulesArea = new JTextArea(6, 35);
        rulesArea.setEditable(false);
        rulesArea.setFont(DcsTheme.FONT_MONO);
        rulesArea.setBackground(new Color(0x0A1929));
        rulesArea.setForeground(new Color(0x80DEEA));
        rulesArea.setBorder(BorderFactory.createEmptyBorder(6, 8, 6, 8));

        String[] cols = {"Tag", "Passageiro", "Voo", "Peso (kg)", "Tipo", "Status", "Taxa R$"};
        tableModel = new DefaultTableModel(cols, 0) {
            public boolean isCellEditable(int r, int c) { return false; }
        };
        table = new JTable(tableModel);
        DcsTheme.styleTable(table);
        installContextMenu(table);

        JSplitPane split = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT,
                buildFormAndRules(), buildListPanel());
        split.setDividerLocation(380);
        split.setBackground(DcsTheme.BG_DARK);
        split.setBorder(null);
        add(split, BorderLayout.CENTER);
    }

    private JPanel buildFormAndRules() {
        JPanel outer = new JPanel(new BorderLayout(4, 4));
        outer.setBackground(DcsTheme.BG_DARK);

        JPanel form = buildForm();
        JScrollPane rulesScroll = new JScrollPane(rulesArea);
        rulesScroll.setBorder(DcsTheme.panelBorder("Franquia de Bagagem (CIA)"));

        outer.add(form, BorderLayout.NORTH);
        outer.add(rulesScroll, BorderLayout.CENTER);

        return outer;
    }

    private JPanel buildForm() {
        JPanel p = new JPanel(new GridBagLayout());
        p.setBackground(DcsTheme.BG_PANEL);
        p.setBorder(DcsTheme.panelBorder("Adicionar Bagagem"));
        GridBagConstraints g = new GridBagConstraints();
        g.insets = new Insets(5, 8, 5, 8);
        g.anchor = GridBagConstraints.WEST;
        g.fill   = GridBagConstraints.HORIZONTAL;

        addRow(p, g, 0, "Voo:", flightField);
        addRow(p, g, 1, "ID Passageiro:", passengerIdField);
        addRow(p, g, 2, "Peso (kg):", weightField);

        g.gridy = 3; g.gridx = 0; g.gridwidth = 1; g.weightx = 0;
        p.add(DcsTheme.fieldLabel("Tipo:"), g);
        g.gridx = 1; g.weightx = 1;
        p.add(typeCombo, g);

        JButton add = DcsTheme.primaryButton("Registrar Bagagem");
        add.addActionListener(e -> addBaggage());
        g.gridy = 4; g.gridx = 0; g.gridwidth = 2;
        p.add(add, g);

        JButton showAllowance = DcsTheme.primaryButton("Ver Franquia do Voo");
        showAllowance.addActionListener(e -> loadBaggageAllowance());
        g.gridy = 5;
        p.add(showAllowance, g);

        JSeparator sep = new JSeparator();
        sep.setForeground(DcsTheme.ACCENT);
        g.gridy = 6;
        p.add(sep, g);

        addRow(p, g, 7, "Tag:", tagField);

        JComboBox<Baggage.Status> statusCombo = new JComboBox<>(Baggage.Status.values());
        statusCombo.setBackground(DcsTheme.BG_PANEL);
        statusCombo.setForeground(DcsTheme.TEXT_MAIN);
        addRow(p, g, 8, "Novo Status:", statusCombo);

        JButton update = DcsTheme.primaryButton("Atualizar Status");
        update.addActionListener(e -> updateStatus(statusCombo));
        g.gridy = 9; g.gridwidth = 2;
        p.add(update, g);

        return p;
    }

    private JPanel buildListPanel() {
        JTextField filterFlight = DcsTheme.styledField();
        filterFlight.setPreferredSize(new Dimension(100, 26));

        JButton refresh = DcsTheme.primaryButton("Filtrar/Atualizar");
        refresh.addActionListener(e -> refreshList(filterFlight.getText().trim()));

        JPanel top = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
        top.setBackground(DcsTheme.BG_DARK);
        top.add(DcsTheme.fieldLabel("Voo:"));
        top.add(filterFlight);
        top.add(refresh);
        top.add(totalWeightLabel);

        JPanel p = new JPanel(new BorderLayout(4, 4));
        p.setBackground(DcsTheme.BG_DARK);
        p.setBorder(DcsTheme.panelBorder("Bagagens Registradas  [Botão direito = opções]"));
        p.add(top, BorderLayout.NORTH);
        p.add(DcsTheme.styledScroll(table), BorderLayout.CENTER);

        refreshList("");
        return p;
    }

    private void installContextMenu(JTable t) {
        t.addMouseListener(new MouseAdapter() {
            @Override public void mousePressed(MouseEvent e)  { if (e.isPopupTrigger()) show(e); }
            @Override public void mouseReleased(MouseEvent e) { if (e.isPopupTrigger()) show(e); }
            private void show(MouseEvent e) {
                int row = t.rowAtPoint(e.getPoint());
                if (row >= 0) t.setRowSelectionInterval(row, row);
                JPopupMenu menu = new JPopupMenu();
                menu.setBackground(DcsTheme.BG_PANEL);

                JMenuItem miDetail = menuItem("Ver Detalhes");
                miDetail.addActionListener(ev -> showDetail(row));
                menu.add(miDetail);

                JMenuItem miTag = menuItem("Preencher Tag no Formulário");
                miTag.addActionListener(ev -> {
                    if (row >= 0) tagField.setText((String) tableModel.getValueAt(row, 0));
                });
                menu.add(miTag);

                menu.addSeparator();

                JMenuItem miLoaded = menuItem("Marcar: Carregado na Aeronave");
                miLoaded.addActionListener(ev -> updateStatusRow(row, Baggage.Status.LOADED));
                menu.add(miLoaded);

                JMenuItem miMissing = menuItem("Marcar: Extraviado");
                miMissing.setForeground(DcsTheme.DANGER);
                miMissing.addActionListener(ev -> updateStatusRow(row, Baggage.Status.MISSING));
                menu.add(miMissing);

                JMenuItem miOffload = menuItem("Marcar: Offload (retirar do voo)");
                miOffload.setForeground(DcsTheme.WARNING);
                miOffload.addActionListener(ev -> updateStatusRow(row, Baggage.Status.OFFLOADED));
                menu.add(miOffload);

                menu.addSeparator();

                JMenuItem miBsm = menuItem("Gerar BSM (Res.753)");
                miBsm.addActionListener(ev -> generateBsm(row));
                menu.add(miBsm);

                menu.show(t, e.getX(), e.getY());
            }
        });
    }

    // ── Ações ─────────────────────────────────────────────────────────────

    private void addBaggage() {
        try {
            String flight = flightField.getText().trim().toUpperCase();
            String pid    = passengerIdField.getText().trim().toUpperCase();
            double weight = Double.parseDouble(weightField.getText().trim().replace(",", "."));
            Baggage.BaggageType type = (Baggage.BaggageType) typeCombo.getSelectedItem();

            // Busca regras da CIA para este voo
            AirlineBusinessRules rules = null;
            try {
                Flight f = ctx.flightService.getFlight(flight);
                rules = f.getBusinessRules();
            } catch (Exception ignored) {}

            Baggage b = ctx.baggageService.addBaggage(flight, pid, weight, rules);
            b.setBaggageType(type);

            // Gera BSM automaticamente
            ctx.bsmService.generateCheckInBsm(b.getTagNumber(), flight, pid);

            String feeMsg = b.getExtraFeeBrl() > 0
                    ? String.format(" | Taxa: R$ %.2f", b.getExtraFeeBrl()) : "";
            String warnMsg = b.isOverweight() ? " | ⚠ EXCESSO PESO" : "";
            String extraMsg = b.isExtraPiece() ? " | PEÇA EXTRA" : "";

            JOptionPane.showMessageDialog(this,
                    "Bagagem registrada!\nTag: " + b.getTagNumber() +
                    "\nPeso: " + weight + " kg" + feeMsg + warnMsg + extraMsg,
                    "Sucesso", JOptionPane.INFORMATION_MESSAGE);

            weightField.setText("");
            refreshList(flight);
            loadBaggageAllowance();
        } catch (NumberFormatException ex) {
            JOptionPane.showMessageDialog(this, "Peso inválido. Use formato numérico (ex: 23.0).",
                    "Erro", JOptionPane.ERROR_MESSAGE);
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Erro", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void updateStatus(JComboBox<Baggage.Status> combo) {
        try {
            ctx.baggageService.updateStatus(tagField.getText().trim(), (Baggage.Status) combo.getSelectedItem());
            refreshList(flightField.getText().trim());
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Erro", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void updateStatusRow(int row, Baggage.Status status) {
        if (row < 0 || row >= tableModel.getRowCount()) return;
        String tag = (String) tableModel.getValueAt(row, 0);
        try {
            ctx.baggageService.updateStatus(tag, status);
            refreshList(flightField.getText().trim());
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Erro", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void showDetail(int row) {
        if (row < 0 || row >= tableModel.getRowCount()) return;
        String tag    = (String) tableModel.getValueAt(row, 0);
        String pax    = (String) tableModel.getValueAt(row, 1);
        String voo    = (String) tableModel.getValueAt(row, 2);
        String peso   = (String) tableModel.getValueAt(row, 3);
        String tipo   = (String) tableModel.getValueAt(row, 4);
        String status = (String) tableModel.getValueAt(row, 5);
        String taxa   = (String) tableModel.getValueAt(row, 6);

        // BSM tracking
        var scans = ctx.bsmService.getScansByTag(tag);
        StringBuilder sb = new StringBuilder();
        sb.append("Tag     : " + tag + "\n");
        sb.append("Passag. : " + pax + "\n");
        sb.append("Voo     : " + voo + "\n");
        sb.append("Peso    : " + peso + " kg\n");
        sb.append("Tipo    : " + tipo + "\n");
        sb.append("Status  : " + status + "\n");
        sb.append("Taxa    : R$ " + taxa + "\n\n");
        sb.append("Rastreamento IATA Res.753:\n");
        if (scans.isEmpty()) {
            sb.append("  Nenhum scan registrado.\n");
        } else {
            scans.forEach(s -> sb.append(String.format("  [%s] %s @ %s%n",
                    s.getEventType(), s.getLocation(), s.getScannedAt())));
        }
        JOptionPane.showMessageDialog(this, sb.toString(), "Detalhe da Bagagem",
                JOptionPane.INFORMATION_MESSAGE);
    }

    private void generateBsm(int row) {
        if (row < 0 || row >= tableModel.getRowCount()) return;
        String tag  = (String) tableModel.getValueAt(row, 0);
        String pid  = (String) tableModel.getValueAt(row, 1);
        String voo  = (String) tableModel.getValueAt(row, 2);
        try {
            // Extrai ID real do passageiro (formatado como "SOBRENOME/NOME")
            String passengerId = null;
            for (Passenger p : ctx.passengerRepo.findAll()) {
                if (p.getFullName().equals(pid)) { passengerId = p.getId(); break; }
            }
            if (passengerId == null) passengerId = pid;
            var msg = ctx.bsmService.generateCheckInBsm(tag, voo, passengerId);
            JOptionPane.showMessageDialog(this, "BSM gerado:\n" + msg.getRawMessage(),
                    "BSM Gerado", JOptionPane.INFORMATION_MESSAGE);
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Erro", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void loadBaggageAllowance() {
        String flight = flightField.getText().trim().toUpperCase();
        if (flight.isBlank()) {
            rulesArea.setText("Informe um número de voo para ver a franquia da companhia.");
            return;
        }
        try {
            Flight f = ctx.flightService.getFlight(flight);
            if (f.getBusinessRules() != null) {
                rulesArea.setText(ctx.baggageRulesService.formatAllowanceSummary(f.getBusinessRules()));
            } else {
                rulesArea.setText("Regras de bagagem não configuradas para este voo.");
            }
        } catch (Exception e) {
            rulesArea.setText("Voo não encontrado.");
        }
    }

    private void refreshList(String filter) {
        tableModel.setRowCount(0);
        List<Baggage> list = filter.isBlank()
                ? ctx.baggageRepo.findAll()
                : ctx.baggageService.getFlightBaggage(filter.toUpperCase());
        double total = 0;
        for (Baggage b : list) {
            String paxName = ctx.passengerRepo.findById(b.getPassengerId())
                    .map(Passenger::getFullName).orElse(b.getPassengerId());
            tableModel.addRow(new Object[]{
                b.getTagNumber(), paxName, b.getFlightNumber(),
                String.format("%.1f", b.getWeightKg()),
                b.getBaggageType().getLabel(),
                b.statusLabel(),
                String.format("%.2f", b.getExtraFeeBrl())
            });
            total += b.getWeightKg();
        }
        totalWeightLabel.setText(String.format("Peso Total: %.1f kg  |  %d peça(s)", total, list.size()));

        if (!filter.isBlank()) loadBaggageAllowance();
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
