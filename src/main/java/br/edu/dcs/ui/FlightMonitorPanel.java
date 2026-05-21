package br.edu.dcs.ui;

import br.edu.dcs.model.AircraftConfig;
import br.edu.dcs.model.Flight;
import br.edu.dcs.model.FlightStatus;
import br.edu.dcs.service.AppContext;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.stream.Collectors;

public class FlightMonitorPanel extends JPanel {
    private static final DateTimeFormatter FMT      = DateTimeFormatter.ofPattern("HH:mm");
    private static final DateTimeFormatter INPUT_FMT = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    private final AppContext ctx;
    private final DefaultTableModel tableModel;
    private final JTable table;
    private JComboBox<FlightStatus> statusCombo;
    private JTextField gateField;

    public FlightMonitorPanel(AppContext ctx) {
        this.ctx = ctx;
        setBackground(DcsTheme.BG_DARK);
        setLayout(new BorderLayout(8, 8));
        setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        add(buildHeader(), BorderLayout.NORTH);

        String[] cols = {"Voo", "Cia", "Origem", "Destino", "Partida", "Gate",
                         "Aeronave", "PAX CI", "Embarcados", "Status"};
        tableModel = new DefaultTableModel(cols, 0) {
            public boolean isCellEditable(int r, int c) { return false; }
        };
        table = new JTable(tableModel);
        DcsTheme.styleTable(table);
        table.setFont(DcsTheme.FONT_MONO);
        installContextMenu();

        add(DcsTheme.styledScroll(table), BorderLayout.CENTER);
        add(buildControls(), BorderLayout.SOUTH);

        refresh();
    }

    // ── Header ────────────────────────────────────────────────────────────

    private JPanel buildHeader() {
        JPanel p = new JPanel(new BorderLayout());
        p.setBackground(DcsTheme.HEADER_BG);
        p.setBorder(BorderFactory.createEmptyBorder(8, 12, 8, 12));
        p.add(DcsTheme.headerLabel("FLIGHT MONITOR — DEPARTURE BOARD"), BorderLayout.WEST);

        JPanel right = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        right.setBackground(DcsTheme.HEADER_BG);

        JButton novoBtn = DcsTheme.successButton("+ Novo Voo");
        novoBtn.addActionListener(e -> showCreateFlightDialog());
        right.add(novoBtn);

        JButton refresh = DcsTheme.primaryButton("Atualizar");
        refresh.addActionListener(e -> refresh());
        right.add(refresh);

        p.add(right, BorderLayout.EAST);
        return p;
    }

    // ── Controls (status / gate) ──────────────────────────────────────────

    private JPanel buildControls() {
        JPanel p = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 5));
        p.setBackground(DcsTheme.BG_DARK);
        p.setBorder(DcsTheme.panelBorder("Controle de Voo"));

        statusCombo = new JComboBox<>(FlightStatus.values());
        statusCombo.setBackground(DcsTheme.BG_PANEL);
        statusCombo.setForeground(DcsTheme.TEXT_MAIN);
        statusCombo.setFont(DcsTheme.FONT_LABEL);

        gateField = DcsTheme.styledField();
        gateField.setPreferredSize(new Dimension(80, 26));
        gateField.setToolTipText("Gate (ex: C12)");

        JButton apply = DcsTheme.primaryButton("Aplicar Status");
        apply.addActionListener(e -> applyStatus());

        JButton openCI = DcsTheme.successButton("Abrir Check-in");
        openCI.addActionListener(e -> changeStatus(FlightStatus.CHECK_IN_OPEN));

        JButton openBoard = DcsTheme.primaryButton("Abrir Embarque");
        openBoard.setBackground(DcsTheme.WARNING);
        openBoard.addActionListener(e -> changeStatus(FlightStatus.BOARDING));

        JButton depart = DcsTheme.dangerButton("Partida");
        depart.addActionListener(e -> changeStatus(FlightStatus.DEPARTED));

        JButton excluir = DcsTheme.dangerButton("Excluir Voo");
        excluir.addActionListener(e -> deleteSelected());

        p.add(DcsTheme.fieldLabel("Status:"));
        p.add(statusCombo);
        p.add(DcsTheme.fieldLabel("Gate:"));
        p.add(gateField);
        p.add(apply);
        p.add(Box.createHorizontalStrut(20));
        p.add(openCI);
        p.add(openBoard);
        p.add(depart);
        p.add(Box.createHorizontalStrut(20));
        p.add(excluir);
        return p;
    }

    // ── Right-click context menu ──────────────────────────────────────────

    private void installContextMenu() {
        table.addMouseListener(new MouseAdapter() {
            @Override public void mousePressed(MouseEvent e)  { maybeShowPopup(e); }
            @Override public void mouseReleased(MouseEvent e) { maybeShowPopup(e); }

            private void maybeShowPopup(MouseEvent e) {
                if (!e.isPopupTrigger()) return;
                int row = table.rowAtPoint(e.getPoint());
                if (row >= 0) table.setRowSelectionInterval(row, row);
                buildContextMenu().show(table, e.getX(), e.getY());
            }
        });
    }

    private JPopupMenu buildContextMenu() {
        JPopupMenu menu = new JPopupMenu();

        JMenuItem novo = new JMenuItem("Novo Voo...");
        novo.addActionListener(e -> showCreateFlightDialog());

        JMenuItem abrir = new JMenuItem("Abrir Check-in");
        abrir.addActionListener(e -> changeStatus(FlightStatus.CHECK_IN_OPEN));

        JMenuItem embarque = new JMenuItem("Abrir Embarque");
        embarque.addActionListener(e -> changeStatus(FlightStatus.BOARDING));

        JMenuItem partida = new JMenuItem("Registrar Partida");
        partida.addActionListener(e -> changeStatus(FlightStatus.DEPARTED));

        JMenuItem detalhes = new JMenuItem("Ver Detalhes");
        detalhes.addActionListener(e -> showDetails());

        JMenuItem excluir = new JMenuItem("Excluir Voo");
        excluir.setForeground(DcsTheme.DANGER);
        excluir.addActionListener(e -> deleteSelected());

        menu.add(novo);
        menu.addSeparator();
        menu.add(abrir);
        menu.add(embarque);
        menu.add(partida);
        menu.addSeparator();
        menu.add(detalhes);
        menu.addSeparator();
        menu.add(excluir);
        return menu;
    }

    // ── Create Flight Dialog ──────────────────────────────────────────────

    private void showCreateFlightDialog() {
        JDialog dlg = new JDialog(SwingUtilities.getWindowAncestor(this),
                "Novo Voo", Dialog.ModalityType.APPLICATION_MODAL);
        dlg.setSize(500, 480);
        dlg.setLocationRelativeTo(this);
        dlg.setBackground(DcsTheme.BG_DARK);

        JPanel form = new JPanel(new GridBagLayout());
        form.setBackground(DcsTheme.BG_DARK);
        form.setBorder(BorderFactory.createEmptyBorder(16, 20, 8, 20));
        GridBagConstraints lc = new GridBagConstraints();
        lc.anchor = GridBagConstraints.WEST;
        lc.insets = new Insets(4, 4, 4, 8);
        GridBagConstraints fc = new GridBagConstraints();
        fc.fill = GridBagConstraints.HORIZONTAL;
        fc.weightx = 1.0;
        fc.insets = new Insets(4, 0, 4, 4);
        fc.gridwidth = GridBagConstraints.REMAINDER;

        // Campos
        JTextField numField     = DcsTheme.styledField();
        JTextField airlineField = DcsTheme.styledField();
        JTextField nameField    = DcsTheme.styledField();
        JTextField origField    = DcsTheme.styledField();
        JTextField destField    = DcsTheme.styledField();
        JTextField dateField    = DcsTheme.styledField();
        JTextField gateF        = DcsTheme.styledField();

        // Aircraft combo — populated from AircraftConfigService
        List<String> acTypes = ctx.aircraftConfigService.getAll().stream()
                .map(AircraftConfig::getIataType).collect(Collectors.toList());
        acTypes.add(0, "");
        JComboBox<String> acCombo = new JComboBox<>(acTypes.toArray(new String[0]));
        acCombo.setBackground(DcsTheme.BG_PANEL);
        acCombo.setForeground(DcsTheme.TEXT_MAIN);
        acCombo.setFont(DcsTheme.FONT_LABEL);

        JTextField maxPaxField  = DcsTheme.styledField();
        JCheckBox  intlCheck    = new JCheckBox("Voo Internacional");
        intlCheck.setBackground(DcsTheme.BG_DARK);
        intlCheck.setForeground(DcsTheme.TEXT_MAIN);
        intlCheck.setFont(DcsTheme.FONT_LABEL);

        // Preenche max pax automaticamente ao escolher aeronave
        acCombo.addActionListener(e -> {
            String selected = (String) acCombo.getSelectedItem();
            if (selected != null && !selected.isEmpty()) {
                ctx.aircraftConfigService.find(selected).ifPresent(cfg ->
                        maxPaxField.setText(String.valueOf(cfg.getPhysicalCapacity())));
            }
        });

        dateField.setText(LocalDateTime.now().plusHours(3).format(INPUT_FMT));

        int row = 0;
        addFormRow(form, lc, fc, row++, "Número do Voo *:",  numField);
        addFormRow(form, lc, fc, row++, "Código CIA (IATA) *:", airlineField);
        addFormRow(form, lc, fc, row++, "Nome CIA:",          nameField);
        addFormRow(form, lc, fc, row++, "Origem (IATA) *:",   origField);
        addFormRow(form, lc, fc, row++, "Destino (IATA) *:",  destField);
        addFormRow(form, lc, fc, row++, "Partida (dd/MM/yyyy HH:mm) *:", dateField);
        addFormRow(form, lc, fc, row++, "Tipo Aeronave *:",   acCombo);
        addFormRow(form, lc, fc, row++, "Máx PAX *:",         maxPaxField);
        addFormRow(form, lc, fc, row++, "Gate:",              gateF);

        lc.gridy = row;
        fc.gridy = row;
        lc.gridx = 0;
        fc.gridx = 1;
        form.add(new JLabel(""), lc);
        form.add(intlCheck, fc);

        // Botões
        JButton ok  = DcsTheme.successButton("Criar Voo");
        JButton cancel = DcsTheme.primaryButton("Cancelar");
        cancel.addActionListener(e -> dlg.dispose());

        ok.addActionListener(e -> {
            try {
                String num     = numField.getText().trim().toUpperCase();
                String airline = airlineField.getText().trim().toUpperCase();
                String aName   = nameField.getText().trim();
                String orig    = origField.getText().trim().toUpperCase();
                String dest    = destField.getText().trim().toUpperCase();
                String dateStr = dateField.getText().trim();
                String acType  = (String) acCombo.getSelectedItem();
                String maxStr  = maxPaxField.getText().trim();
                String gate    = gateF.getText().trim();

                if (num.isEmpty() || airline.isEmpty() || orig.isEmpty() ||
                        dest.isEmpty() || dateStr.isEmpty() || acType == null || acType.isEmpty()) {
                    JOptionPane.showMessageDialog(dlg, "Preencha todos os campos obrigatórios (*).",
                            "Validação", JOptionPane.WARNING_MESSAGE);
                    return;
                }

                LocalDateTime departure;
                try {
                    departure = LocalDateTime.parse(dateStr, INPUT_FMT);
                } catch (DateTimeParseException ex) {
                    JOptionPane.showMessageDialog(dlg,
                            "Data/hora inválida. Use o formato dd/MM/yyyy HH:mm.",
                            "Validação", JOptionPane.WARNING_MESSAGE);
                    return;
                }

                int maxPax;
                try {
                    maxPax = Integer.parseInt(maxStr);
                    if (maxPax <= 0) throw new NumberFormatException();
                } catch (NumberFormatException ex) {
                    JOptionPane.showMessageDialog(dlg,
                            "Máx PAX deve ser um número inteiro positivo.",
                            "Validação", JOptionPane.WARNING_MESSAGE);
                    return;
                }

                Flight f = ctx.flightService.createFlight(num, airline, orig, dest, departure, acType, maxPax);
                if (!gate.isEmpty()) f.setGate(gate.toUpperCase());
                f.setInternational(intlCheck.isSelected());
                if (!aName.isEmpty()) f.setAirlineName(aName);

                ctx.applyAircraftAndRules(f);

                // Se nome CIA foi preenchido manualmente, sobrescreve o gerado
                if (!aName.isEmpty()) f.setAirlineName(aName);

                dlg.dispose();
                refresh();
                JOptionPane.showMessageDialog(FlightMonitorPanel.this,
                        "Voo " + num + " criado com sucesso.\n" +
                        "Aeronave: " + f.getAircraft() + "  |  Máx PAX: " + f.getTotalSeats(),
                        "Voo Criado", JOptionPane.INFORMATION_MESSAGE);
            } catch (IllegalArgumentException ex) {
                JOptionPane.showMessageDialog(dlg, ex.getMessage(), "Erro", JOptionPane.ERROR_MESSAGE);
            }
        });

        JPanel btnPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        btnPanel.setBackground(DcsTheme.BG_DARK);
        btnPanel.add(cancel);
        btnPanel.add(ok);

        dlg.setLayout(new BorderLayout());
        dlg.getContentPane().setBackground(DcsTheme.BG_DARK);
        dlg.add(form, BorderLayout.CENTER);
        dlg.add(btnPanel, BorderLayout.SOUTH);
        dlg.getRootPane().setDefaultButton(ok);
        dlg.setVisible(true);
    }

    private void addFormRow(JPanel form, GridBagConstraints lc, GridBagConstraints fc,
                            int row, String label, JComponent field) {
        lc.gridy = row; lc.gridx = 0;
        fc.gridy = row; fc.gridx = 1;
        JLabel lbl = DcsTheme.fieldLabel(label);
        form.add(lbl, lc);
        form.add(field, fc);
    }

    // ── Actions ───────────────────────────────────────────────────────────

    private void applyStatus() {
        int row = table.getSelectedRow();
        if (row < 0) { showError("Selecione um voo na tabela."); return; }
        String num  = (String) tableModel.getValueAt(row, 0);
        String gate = gateField.getText().trim();
        if (!gate.isEmpty()) ctx.flightService.setGate(num, gate);
        FlightStatus st = (FlightStatus) statusCombo.getSelectedItem();
        ctx.flightService.updateStatus(num, st);
        refresh();
    }

    private void changeStatus(FlightStatus status) {
        int row = table.getSelectedRow();
        if (row < 0) { showError("Selecione um voo na tabela."); return; }
        String num = (String) tableModel.getValueAt(row, 0);
        try {
            if (status == FlightStatus.BOARDING) {
                String gate = JOptionPane.showInputDialog(this, "Gate para embarque:", "Gate",
                        JOptionPane.PLAIN_MESSAGE);
                if (gate == null || gate.isBlank()) return;
                ctx.flightService.openBoarding(num, gate.trim().toUpperCase());
            } else if (status == FlightStatus.CHECK_IN_OPEN) {
                ctx.flightService.openCheckIn(num);
            } else if (status == FlightStatus.DEPARTED) {
                ctx.flightService.depart(num);
            }
            refresh();
        } catch (Exception ex) {
            showError(ex.getMessage());
        }
    }

    private void deleteSelected() {
        int row = table.getSelectedRow();
        if (row < 0) { showError("Selecione um voo na tabela."); return; }
        String num = (String) tableModel.getValueAt(row, 0);
        int confirm = JOptionPane.showConfirmDialog(this,
                "Excluir o voo " + num + "?\nEsta ação não pode ser desfeita.",
                "Confirmar Exclusão", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
        if (confirm != JOptionPane.YES_OPTION) return;
        try {
            ctx.flightService.deleteFlight(num);
            refresh();
        } catch (Exception ex) {
            showError(ex.getMessage());
        }
    }

    private void showDetails() {
        int row = table.getSelectedRow();
        if (row < 0) return;
        String num = (String) tableModel.getValueAt(row, 0);
        try {
            Flight f = ctx.flightService.getFlight(num);
            StringBuilder sb = new StringBuilder();
            sb.append("VÔO : ").append(f.getFlightNumber()).append("\n");
            sb.append("CIA : ").append(f.getAirlineName() != null ? f.getAirlineName() : f.getAirline()).append("\n");
            sb.append("ROTA: ").append(f.getOrigin()).append(" → ").append(f.getDestination()).append("\n");
            sb.append("DEP : ").append(f.getScheduledDeparture().format(INPUT_FMT)).append("\n");
            sb.append("GATE: ").append(f.getGate() != null ? f.getGate() : "—").append("\n");
            sb.append("ACRV: ").append(f.getAircraft()).append("\n");
            if (f.getAircraftConfig() != null)
                sb.append("TIPO: ").append(f.getAircraftConfig().getDisplayName()).append("\n");
            sb.append("PAX CI  : ").append(f.countCheckedIn()).append("\n");
            sb.append("EMBARCAD: ").append(f.countBoarded()).append("\n");
            sb.append("MÁX CIA : ").append(f.getTotalSeats()).append("\n");
            if (f.getBusinessRules() != null)
                sb.append("MÁX FIS : ").append(f.getAircraftConfig() != null
                        ? f.getAircraftConfig().getPhysicalCapacity() : "—").append("\n");
            sb.append("STATUS  : ").append(f.getStatus().getLabel()).append("\n");
            sb.append("INTL    : ").append(f.isInternational() ? "Sim" : "Não").append("\n");
            JOptionPane.showMessageDialog(this, sb.toString(), "Detalhes do Voo",
                    JOptionPane.INFORMATION_MESSAGE);
        } catch (Exception ex) {
            showError(ex.getMessage());
        }
    }

    // ── Refresh ───────────────────────────────────────────────────────────

    public void refresh() {
        tableModel.setRowCount(0);
        List<Flight> flights = ctx.flightService.getAllFlights();
        for (Flight f : flights) {
            tableModel.addRow(new Object[]{
                f.getFlightNumber(), f.getAirline(),
                f.getOrigin(), f.getDestination(),
                f.getScheduledDeparture().format(FMT),
                f.getGate() != null ? f.getGate() : "—",
                f.getAircraft(),
                f.countCheckedIn(),
                f.countBoarded(),
                f.getStatus().getLabel()
            });
        }
    }

    private void showError(String msg) {
        JOptionPane.showMessageDialog(this, msg, "Erro", JOptionPane.ERROR_MESSAGE);
    }
}
