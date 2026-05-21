package br.edu.dcs.ui.panels;

import br.edu.dcs.model.Flight;
import br.edu.dcs.model.Passenger;
import br.edu.dcs.model.anac.ComplianceResult;
import br.edu.dcs.model.anac.ComplianceResult.Status;
import br.edu.dcs.model.anac.PrmAssistance;
import br.edu.dcs.model.anac.PrmAssistance.AssistanceCode;
import br.edu.dcs.service.AppContext;
import br.edu.dcs.ui.DcsTheme;

import javax.swing.*;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.time.format.DateTimeFormatter;
import java.util.List;

public class CompliancePanel extends JPanel {
    private static final DateTimeFormatter FMT = DateTimeFormatter.ofPattern("dd/MM HH:mm");
    private final AppContext ctx;
    private DefaultTableModel complianceModel, prmModel;
    private final JLabel passCount, failCount, warnCount;
    private final JTextField flightFilterField, paxIdField;
    private JComboBox<AssistanceCode> assistanceCombo;

    public CompliancePanel(AppContext ctx) {
        this.ctx = ctx;
        setBackground(DcsTheme.BG_DARK);
        setLayout(new BorderLayout(8, 8));
        setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        JPanel header = new JPanel(new BorderLayout());
        header.setBackground(DcsTheme.HEADER_BG);
        header.setBorder(BorderFactory.createEmptyBorder(8, 12, 8, 12));
        header.add(DcsTheme.headerLabel("CONFORMIDADE ANAC — RBAC 121 | RES. 400 | RES. 280 | IS-175"), BorderLayout.WEST);
        add(header, BorderLayout.NORTH);

        passCount = makeCountLabel("PASS: 0", DcsTheme.SUCCESS);
        failCount = makeCountLabel("FAIL: 0", DcsTheme.DANGER);
        warnCount = makeCountLabel("WARN: 0", DcsTheme.WARNING);

        flightFilterField = DcsTheme.styledField(); flightFilterField.setPreferredSize(new Dimension(90, 26));
        paxIdField        = DcsTheme.styledField(); paxIdField.setPreferredSize(new Dimension(100, 26));
        assistanceCombo   = new JComboBox<>(AssistanceCode.values());
        assistanceCombo.setBackground(DcsTheme.BG_PANEL); assistanceCombo.setForeground(DcsTheme.TEXT_MAIN);

        JSplitPane split = new JSplitPane(JSplitPane.VERTICAL_SPLIT,
                buildCompliancePanel(), buildPrmPanel());
        split.setResizeWeight(0.6);
        split.setBackground(DcsTheme.BG_DARK);
        split.setBorder(null);
        add(split, BorderLayout.CENTER);
        add(buildSummaryBar(), BorderLayout.SOUTH);

        refresh();
    }

    private JPanel buildCompliancePanel() {
        String[] cols = {"Norma", "Descrição", "Entidade", "ID", "Voo", "Resultado", "Detalhe", "Hora"};
        complianceModel = new DefaultTableModel(cols, 0) {
            public boolean isCellEditable(int r, int c) { return false; }
        };
        JTable table = new JTable(complianceModel);
        DcsTheme.styleTable(table);
        table.setDefaultRenderer(Object.class, new ComplianceCellRenderer());
        table.getColumnModel().getColumn(6).setPreferredWidth(300);

        JPanel controls = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 4));
        controls.setBackground(DcsTheme.BG_DARK);
        controls.add(DcsTheme.fieldLabel("Voo:"));
        controls.add(flightFilterField);

        JButton filter = DcsTheme.primaryButton("Filtrar");
        filter.addActionListener(e -> refresh());
        controls.add(filter);

        JButton checkAll = DcsTheme.primaryButton("Verificar Voo Completo");
        checkAll.setBackground(DcsTheme.WARNING);
        checkAll.addActionListener(e -> runFullCheck());
        controls.add(checkAll);

        JButton checkDgr = DcsTheme.primaryButton("Check DGR (IS-175)");
        checkDgr.addActionListener(e -> checkDgr());
        controls.add(checkDgr);

        JPanel p = new JPanel(new BorderLayout(4, 4));
        p.setBackground(DcsTheme.BG_DARK);
        p.setBorder(DcsTheme.panelBorder("Log de Conformidade ANAC"));
        p.add(controls, BorderLayout.NORTH);
        p.add(DcsTheme.styledScroll(table), BorderLayout.CENTER);
        return p;
    }

    private JPanel buildPrmPanel() {
        String[] cols = {"Passageiro", "Voo", "Código SSR", "Descrição", "Pré-Embarcado", "Equipamento", "Observações"};
        prmModel = new DefaultTableModel(cols, 0) {
            public boolean isCellEditable(int r, int c) { return false; }
        };
        JTable table = new JTable(prmModel);
        DcsTheme.styleTable(table);

        JPanel controls = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 4));
        controls.setBackground(DcsTheme.BG_DARK);
        controls.add(DcsTheme.fieldLabel("ID Passageiro:"));
        controls.add(paxIdField);
        controls.add(DcsTheme.fieldLabel("Voo:"));
        JTextField prmFlightField = DcsTheme.styledField(); prmFlightField.setPreferredSize(new Dimension(90, 26));
        controls.add(prmFlightField);
        controls.add(DcsTheme.fieldLabel("Assistência:"));
        controls.add(assistanceCombo);

        JButton addPrm = DcsTheme.primaryButton("Registrar PRM");
        addPrm.addActionListener(e -> {
            try {
                String pid    = paxIdField.getText().trim().toUpperCase();
                String flight = prmFlightField.getText().trim().toUpperCase();
                AssistanceCode code = (AssistanceCode) assistanceCombo.getSelectedItem();
                ctx.prmService.register(pid, flight, code, "");
                JOptionPane.showMessageDialog(this, "PRM registrado (Res. 280/2013).");
                refresh();
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, ex.getMessage(), "Erro", JOptionPane.ERROR_MESSAGE);
            }
        });

        JButton preBoard = DcsTheme.successButton("Pré-embarque");
        preBoard.addActionListener(e -> {
            try {
                String pid    = paxIdField.getText().trim().toUpperCase();
                String flight = prmFlightField.getText().trim().toUpperCase();
                ctx.prmService.registerPreBoarding(pid, flight, "Cadeira de rodas aeroporto");
                JOptionPane.showMessageDialog(this, "Pré-embarque registrado (Res. 280, Art. 7).");
                refresh();
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, ex.getMessage(), "Erro", JOptionPane.ERROR_MESSAGE);
            }
        });

        controls.add(addPrm);
        controls.add(preBoard);

        JPanel p = new JPanel(new BorderLayout(4, 4));
        p.setBackground(DcsTheme.BG_DARK);
        p.setBorder(DcsTheme.panelBorder("PRM — Passageiros com Mobilidade Reduzida (Res. 280/2013)"));
        p.add(controls, BorderLayout.NORTH);
        p.add(DcsTheme.styledScroll(table), BorderLayout.CENTER);
        return p;
    }

    private JPanel buildSummaryBar() {
        JPanel bar = new JPanel(new FlowLayout(FlowLayout.LEFT, 20, 6));
        bar.setBackground(DcsTheme.HEADER_BG);
        bar.setBorder(BorderFactory.createEmptyBorder(2, 10, 2, 10));
        bar.add(DcsTheme.fieldLabel("Resumo:"));
        bar.add(passCount); bar.add(failCount); bar.add(warnCount);
        JLabel ref = new JLabel("  |  Normas: RBAC 121 · Res.ANAC 400/2016 · Res.ANAC 280/2013 · ANAC IS-175.00");
        ref.setFont(DcsTheme.FONT_SMALL);
        ref.setForeground(DcsTheme.TEXT_DIM);
        bar.add(ref);
        return bar;
    }

    private void refresh() {
        complianceModel.setRowCount(0);
        prmModel.setRowCount(0);
        String flightF = flightFilterField.getText().trim().toUpperCase();

        List<ComplianceResult> results = flightF.isBlank()
                ? ctx.complianceService.getLog()
                : ctx.complianceService.getLogForFlight(flightF);

        int pass = 0, fail = 0, warn = 0;
        for (ComplianceResult r : results) {
            complianceModel.addRow(new Object[]{
                r.getRuleCode(), r.getRuleReference(), r.getEntityType(), r.getEntityId(),
                r.getFlightNumber(), r.getStatus().name(),
                r.getDetail(), r.getCheckedAt().format(FMT)
            });
            if (r.isPassed()) pass++;
            else if (r.isFailed()) fail++;
            else warn++;
        }
        passCount.setText("PASS: " + pass);
        failCount.setText("FAIL: " + fail);
        warnCount.setText("WARN: " + warn);

        for (PrmAssistance p : ctx.prmService.getAll()) {
            if (!flightF.isBlank() && !p.getFlightNumber().equalsIgnoreCase(flightF)) continue;
            prmModel.addRow(new Object[]{
                p.getPassengerId(), p.getFlightNumber(),
                p.getAssistanceCode().getCode(), p.getAssistanceCode().getDescription(),
                p.isPreBoarded() ? "Sim" : "Não",
                p.getEquipmentUsed() != null ? p.getEquipmentUsed() : "",
                p.getNotes() != null ? p.getNotes() : ""
            });
        }
    }

    private void runFullCheck() {
        String fn = flightFilterField.getText().trim().toUpperCase();
        if (fn.isBlank()) { JOptionPane.showMessageDialog(this, "Informe o número do voo."); return; }
        try {
            Flight f = ctx.flightService.getFlight(fn);
            List<Passenger> paxList = new java.util.ArrayList<>();
            ctx.checkInService.getFlightPassengerList(fn).forEach(bp ->
                ctx.passengerRepo.findById(bp.getPassengerId()).ifPresent(paxList::add));
            ctx.complianceService.runFlightCheck(f, paxList, 65000, 77000, 55000, 61000);
            refresh();
            JOptionPane.showMessageDialog(this, "Verificação completa para " + fn + " finalizada.");
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Erro", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void checkDgr() {
        String pid = paxIdField.getText().trim().toUpperCase();
        String fn  = flightFilterField.getText().trim().toUpperCase();
        if (pid.isBlank() || fn.isBlank()) {
            JOptionPane.showMessageDialog(this, "Informe ID Passageiro e Voo."); return;
        }
        try {
            Passenger p = ctx.passengerRepo.findById(pid)
                    .orElseThrow(() -> new IllegalArgumentException("Passageiro não encontrado."));
            Flight f = ctx.flightService.getFlight(fn);
            // Por padrão registra como "não declarado" — agente deve confirmar
            ctx.complianceService.checkDangerousGoodsDeclaration(p, f, false, false);
            refresh();
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Erro", JOptionPane.ERROR_MESSAGE);
        }
    }

    private JLabel makeCountLabel(String text, Color color) {
        JLabel l = new JLabel(text);
        l.setFont(DcsTheme.FONT_BOLD);
        l.setForeground(color);
        return l;
    }

    private static class ComplianceCellRenderer extends DefaultTableCellRenderer {
        @Override
        public Component getTableCellRendererComponent(JTable table, Object value,
                boolean selected, boolean focus, int row, int col) {
            Component c = super.getTableCellRendererComponent(table, value, selected, focus, row, col);
            c.setBackground(selected ? DcsTheme.ACCENT : DcsTheme.BG_PANEL);
            if (!selected && col == 5 && value != null) {
                String v = value.toString();
                c.setForeground("FAIL".equals(v)    ? DcsTheme.DANGER
                             : "WARNING".equals(v)  ? DcsTheme.WARNING
                             : DcsTheme.SUCCESS);
            } else if (!selected) {
                c.setForeground(DcsTheme.TEXT_MAIN);
            }
            return c;
        }
    }
}
