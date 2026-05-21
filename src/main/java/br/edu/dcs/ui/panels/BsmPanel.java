package br.edu.dcs.ui.panels;

import br.edu.dcs.model.bsm.BaggageScanEvent;
import br.edu.dcs.model.bsm.BaggageScanPoint;
import br.edu.dcs.model.bsm.BsmMessage;
import br.edu.dcs.model.bsm.BsmMessageType;
import br.edu.dcs.service.AppContext;
import br.edu.dcs.ui.DcsTheme;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;

public class BsmPanel extends JPanel {
    private static final DateTimeFormatter FMT = DateTimeFormatter.ofPattern("dd/MM HH:mm:ss");
    private final AppContext ctx;
    private DefaultTableModel bsmTableModel, scanTableModel;
    private final JTextArea rawMessageArea, trackingArea;
    private final JTextField tagFilterField, flightFilterField, tagScanField, flightScanField;
    private JComboBox<BaggageScanPoint> scanPointCombo;

    public BsmPanel(AppContext ctx) {
        this.ctx = ctx;
        setBackground(DcsTheme.BG_DARK);
        setLayout(new BorderLayout(8, 8));
        setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        JPanel header = new JPanel(new BorderLayout());
        header.setBackground(DcsTheme.HEADER_BG);
        header.setBorder(BorderFactory.createEmptyBorder(8, 12, 8, 12));
        header.add(DcsTheme.headerLabel("BSM — BAGGAGE SOURCE MESSAGE  |  IATA Resolution 753"), BorderLayout.WEST);
        add(header, BorderLayout.NORTH);

        tagFilterField    = DcsTheme.styledField(); tagFilterField.setPreferredSize(new Dimension(120, 26));
        flightFilterField = DcsTheme.styledField(); flightFilterField.setPreferredSize(new Dimension(90, 26));
        tagScanField      = DcsTheme.styledField(); tagScanField.setPreferredSize(new Dimension(130, 26));
        flightScanField   = DcsTheme.styledField(); flightScanField.setPreferredSize(new Dimension(90, 26));

        rawMessageArea = new JTextArea();
        rawMessageArea.setFont(DcsTheme.FONT_MONO);
        rawMessageArea.setBackground(DcsTheme.BG_DARK);
        rawMessageArea.setForeground(new Color(0x00FF88));
        rawMessageArea.setEditable(false);
        rawMessageArea.setBorder(BorderFactory.createEmptyBorder(4, 8, 4, 8));

        trackingArea = new JTextArea();
        trackingArea.setFont(DcsTheme.FONT_MONO);
        trackingArea.setBackground(DcsTheme.BG_DARK);
        trackingArea.setForeground(DcsTheme.ACCENT2);
        trackingArea.setEditable(false);
        trackingArea.setBorder(BorderFactory.createEmptyBorder(4, 8, 4, 8));

        JSplitPane mainSplit = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT,
                buildLeftPanel(), buildRightPanel());
        mainSplit.setDividerLocation(700);
        mainSplit.setBackground(DcsTheme.BG_DARK);
        mainSplit.setBorder(null);
        add(mainSplit, BorderLayout.CENTER);

        refreshBsmList();
    }

    private JPanel buildLeftPanel() {
        // BSM log table
        String[] cols = {"Tipo", "Tag", "Voo", "Passageiro", "Origem", "Destino", "Data/Hora"};
        bsmTableModel = new DefaultTableModel(cols, 0) {
            public boolean isCellEditable(int r, int c) { return false; }
        };
        JTable bsmTable = new JTable(bsmTableModel);
        DcsTheme.styleTable(bsmTable);
        bsmTable.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting() && bsmTable.getSelectedRow() >= 0) {
                int row = bsmTable.getSelectedRow();
                String tag = (String) bsmTableModel.getValueAt(row, 1);
                showRawMessage(tag);
            }
        });

        // Scan events table
        String[] scanCols = {"Tag", "Ponto de Scan (Res.753)", "Localização", "Voo", "Operador", "Hora"};
        scanTableModel = new DefaultTableModel(scanCols, 0) {
            public boolean isCellEditable(int r, int c) { return false; }
        };
        JTable scanTable = new JTable(scanTableModel);
        DcsTheme.styleTable(scanTable);

        // Controls
        JPanel filterPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 4));
        filterPanel.setBackground(DcsTheme.BG_DARK);
        filterPanel.add(DcsTheme.fieldLabel("Tag:")); filterPanel.add(tagFilterField);
        filterPanel.add(DcsTheme.fieldLabel("Voo:")); filterPanel.add(flightFilterField);
        JButton refresh = DcsTheme.primaryButton("Filtrar");
        refresh.addActionListener(e -> refreshBsmList());
        filterPanel.add(refresh);

        // Parse manual BSM
        JTextArea parseInput = new JTextArea(5, 40);
        parseInput.setFont(DcsTheme.FONT_MONO);
        parseInput.setBackground(DcsTheme.BG_DARK);
        parseInput.setForeground(DcsTheme.TEXT_MAIN);
        parseInput.setBorder(BorderFactory.createLineBorder(DcsTheme.ACCENT));
        JButton parseBtn = DcsTheme.primaryButton("Parse BSM");
        parseBtn.addActionListener(e -> {
            try {
                BsmMessage msg = ctx.bsmService.parseAndStore(parseInput.getText());
                JOptionPane.showMessageDialog(this,
                        "BSM parseado com sucesso!\nTipo: " + msg.getMessageType()
                        + "\nTag: " + msg.getTagNumber(), "OK", JOptionPane.INFORMATION_MESSAGE);
                parseInput.setText("");
                refreshBsmList();
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, "Erro: " + ex.getMessage(), "Parse Error", JOptionPane.ERROR_MESSAGE);
            }
        });

        JPanel parsePanel = new JPanel(new BorderLayout(4, 4));
        parsePanel.setBackground(DcsTheme.BG_DARK);
        parsePanel.setBorder(DcsTheme.panelBorder("Importar / Parse BSM Manual (Type-B)"));
        parsePanel.add(new JScrollPane(parseInput), BorderLayout.CENTER);
        parsePanel.add(parseBtn, BorderLayout.EAST);

        JSplitPane tablesSplit = new JSplitPane(JSplitPane.VERTICAL_SPLIT,
                wrapWithTitle(DcsTheme.styledScroll(bsmTable), "Mensagens BSM/BPM/BUM"),
                wrapWithTitle(DcsTheme.styledScroll(scanTable), "Scan Events — IATA Res. 753"));
        tablesSplit.setResizeWeight(0.55);
        tablesSplit.setBackground(DcsTheme.BG_DARK);
        tablesSplit.setBorder(null);

        JPanel left = new JPanel(new BorderLayout(4, 4));
        left.setBackground(DcsTheme.BG_DARK);
        left.add(filterPanel, BorderLayout.NORTH);
        left.add(tablesSplit, BorderLayout.CENTER);
        left.add(parsePanel, BorderLayout.SOUTH);
        return left;
    }

    private JPanel buildRightPanel() {
        JPanel right = new JPanel(new BorderLayout(4, 4));
        right.setBackground(DcsTheme.BG_DARK);

        // Raw message viewer
        JPanel rawPanel = new JPanel(new BorderLayout());
        rawPanel.setBackground(DcsTheme.BG_DARK);
        rawPanel.setBorder(DcsTheme.panelBorder("Mensagem IATA Type-B (Raw)"));
        rawPanel.add(new JScrollPane(rawMessageArea), BorderLayout.CENTER);

        // Res. 753 tracking checker
        scanPointCombo = new JComboBox<>(BaggageScanPoint.values());
        scanPointCombo.setBackground(DcsTheme.BG_PANEL);
        scanPointCombo.setForeground(DcsTheme.TEXT_MAIN);

        JButton checkTracking = DcsTheme.primaryButton("Verificar Rastreamento");
        checkTracking.addActionListener(e -> checkTracking());

        JButton registerScan = DcsTheme.successButton("Registrar Scan");
        registerScan.addActionListener(e -> registerScan());

        JPanel scanControls = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 4));
        scanControls.setBackground(DcsTheme.BG_DARK);
        scanControls.add(DcsTheme.fieldLabel("Tag:")); scanControls.add(tagScanField);
        scanControls.add(DcsTheme.fieldLabel("Voo:")); scanControls.add(flightScanField);
        scanControls.add(scanPointCombo);
        scanControls.add(registerScan);
        scanControls.add(checkTracking);

        JPanel trackPanel = new JPanel(new BorderLayout(4, 4));
        trackPanel.setBackground(DcsTheme.BG_DARK);
        trackPanel.setBorder(DcsTheme.panelBorder("IATA Res. 753 — Verificação dos 4 Pontos de Rastreamento"));
        trackPanel.add(scanControls, BorderLayout.NORTH);
        trackPanel.add(new JScrollPane(trackingArea), BorderLayout.CENTER);

        JSplitPane rightSplit = new JSplitPane(JSplitPane.VERTICAL_SPLIT, rawPanel, trackPanel);
        rightSplit.setResizeWeight(0.5);
        rightSplit.setBackground(DcsTheme.BG_DARK);
        rightSplit.setBorder(null);
        right.add(rightSplit, BorderLayout.CENTER);
        return right;
    }

    private void refreshBsmList() {
        bsmTableModel.setRowCount(0);
        scanTableModel.setRowCount(0);
        String tagF    = tagFilterField.getText().trim().toUpperCase();
        String flightF = flightFilterField.getText().trim().toUpperCase();

        List<BsmMessage> msgs = ctx.bsmService.getAllMessages();
        for (BsmMessage m : msgs) {
            if (!tagF.isBlank() && !m.getTagNumber().contains(tagF)) continue;
            if (!flightF.isBlank() && !m.getFlightNumber().toUpperCase().contains(flightF)) continue;
            bsmTableModel.addRow(new Object[]{
                m.getMessageType().name(), m.getTagNumber(), m.getFlightNumber(),
                m.getPassengerName(), m.getOrigin(), m.getDestination(),
                m.getCreatedAt() != null ? m.getCreatedAt().format(FMT) : ""
            });
        }

        for (BaggageScanEvent e : ctx.bsmService.getAllScans()) {
            if (!tagF.isBlank() && !e.getTagNumber().contains(tagF)) continue;
            scanTableModel.addRow(new Object[]{
                e.getTagNumber(), e.getEventType().getLabel(),
                e.getLocation(), e.getFlightNumber(),
                e.getOperatorName(), e.getScannedAt().format(FMT)
            });
        }
    }

    private void showRawMessage(String tag) {
        ctx.bsmService.getAllMessages().stream()
                .filter(m -> m.getTagNumber().equals(tag))
                .findFirst()
                .ifPresent(m -> rawMessageArea.setText(m.getRawMessage()));
    }

    private void checkTracking() {
        String tag = tagScanField.getText().trim();
        if (tag.isBlank()) { JOptionPane.showMessageDialog(this, "Informe a tag."); return; }
        Map<BaggageScanPoint, Boolean> status = ctx.bsmService.getTrackingStatus(tag);
        StringBuilder sb = new StringBuilder("IATA Resolution 753 — Rastreamento da Bagagem\n");
        sb.append("Tag: ").append(tag).append("\n\n");
        for (Map.Entry<BaggageScanPoint, Boolean> e : status.entrySet()) {
            sb.append(e.getValue() ? "[✓] " : "[ ] ")
              .append(e.getKey().getLabel()).append("\n")
              .append("    ").append(e.getKey().getDescription()).append("\n\n");
        }
        long done = status.values().stream().filter(Boolean::booleanValue).count();
        sb.append(String.format("\nCompleto: %d/4 pontos de rastreamento", done));
        if (done < 4) sb.append("\n⚠ Não conforme com IATA Res. 753");
        else sb.append("\n✓ Conforme com IATA Res. 753");
        trackingArea.setText(sb.toString());
    }

    private void registerScan() {
        String tag    = tagScanField.getText().trim();
        String flight = flightScanField.getText().trim().toUpperCase();
        BaggageScanPoint point = (BaggageScanPoint) scanPointCombo.getSelectedItem();
        if (tag.isBlank() || flight.isBlank()) {
            JOptionPane.showMessageDialog(this, "Informe Tag e Voo."); return;
        }
        ctx.bsmService.recordScan(tag, point, flight + "/" + point.name(), flight, "AGENTE");
        refreshBsmList();
        checkTracking();
    }

    private JPanel wrapWithTitle(JScrollPane scroll, String title) {
        JPanel p = new JPanel(new BorderLayout());
        p.setBackground(DcsTheme.BG_DARK);
        p.setBorder(DcsTheme.panelBorder(title));
        p.add(scroll, BorderLayout.CENTER);
        return p;
    }
}
