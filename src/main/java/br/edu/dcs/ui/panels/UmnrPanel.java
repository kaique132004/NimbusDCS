package br.edu.dcs.ui.panels;

import br.edu.dcs.model.*;
import br.edu.dcs.service.AppContext;
import br.edu.dcs.ui.DcsTheme;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;

/**
 * Painel de gerenciamento de Menores Desacompanhados (UMNR).
 *
 * IATA SSR UMNR | ANAC / RBAC 121 §121.539
 */
public class UmnrPanel extends JPanel {

    private final AppContext ctx;
    private DefaultTableModel tableModel;
    private JTable table;
    private final JTextArea resultArea;

    // Campos do formulário
    private final JTextField pidField, dobField, gNameOriginField, gPhoneOriginField,
            gRelOriginField, gNameDestField, gPhoneDestField, gRelDestField, notesField;
    private final JCheckBox connectingFlightCheck;

    public UmnrPanel(AppContext ctx) {
        this.ctx = ctx;
        setBackground(DcsTheme.BG_DARK);
        setLayout(new BorderLayout(8, 8));
        setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        JPanel header = new JPanel(new BorderLayout());
        header.setBackground(DcsTheme.HEADER_BG);
        header.setBorder(BorderFactory.createEmptyBorder(8, 12, 8, 12));
        header.add(DcsTheme.headerLabel("UMNR — MENOR DESACOMPANHADO  |  IATA SSR UMNR / ANAC RBAC 121"), BorderLayout.WEST);
        add(header, BorderLayout.NORTH);

        pidField          = DcsTheme.styledField(); pidField.setPreferredSize(new Dimension(120, 26));
        dobField          = DcsTheme.styledField(); dobField.setPreferredSize(new Dimension(120, 26));
        dobField.setToolTipText("Formato: AAAA-MM-DD (ex: 2016-05-10)");
        gNameOriginField  = DcsTheme.styledField(); gNameOriginField.setPreferredSize(new Dimension(160, 26));
        gPhoneOriginField = DcsTheme.styledField(); gPhoneOriginField.setPreferredSize(new Dimension(140, 26));
        gRelOriginField   = DcsTheme.styledField(); gRelOriginField.setPreferredSize(new Dimension(100, 26));
        gRelOriginField.setToolTipText("Ex: PAI, MÃE, AVÓ, TUTOR");
        gNameDestField    = DcsTheme.styledField(); gNameDestField.setPreferredSize(new Dimension(160, 26));
        gPhoneDestField   = DcsTheme.styledField(); gPhoneDestField.setPreferredSize(new Dimension(140, 26));
        gRelDestField     = DcsTheme.styledField(); gRelDestField.setPreferredSize(new Dimension(100, 26));
        notesField        = DcsTheme.styledField(); notesField.setPreferredSize(new Dimension(250, 26));
        connectingFlightCheck = new JCheckBox("Voo com conexão (escolta obrigatória)");
        connectingFlightCheck.setBackground(DcsTheme.BG_PANEL);
        connectingFlightCheck.setForeground(DcsTheme.TEXT_MAIN);
        connectingFlightCheck.setFont(DcsTheme.FONT_SMALL);

        resultArea = new JTextArea(6, 40);
        resultArea.setEditable(false);
        resultArea.setBackground(DcsTheme.BG_DARK);
        resultArea.setForeground(DcsTheme.SUCCESS);
        resultArea.setFont(DcsTheme.FONT_MONO);

        JSplitPane split = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, buildForm(), buildList());
        split.setDividerLocation(460);
        split.setBackground(DcsTheme.BG_DARK);
        split.setBorder(null);
        add(split, BorderLayout.CENTER);

        JScrollPane rs = new JScrollPane(resultArea);
        rs.setBorder(DcsTheme.panelBorder("Resultado / Validação UMNR"));
        rs.setPreferredSize(new Dimension(0, 130));
        add(rs, BorderLayout.SOUTH);
    }

    private JPanel buildForm() {
        JPanel p = new JPanel(new GridBagLayout());
        p.setBackground(DcsTheme.BG_PANEL);
        p.setBorder(DcsTheme.panelBorder("Cadastro UMNR"));
        GridBagConstraints g = new GridBagConstraints();
        g.insets = new Insets(4, 8, 4, 8);
        g.anchor = GridBagConstraints.WEST;
        g.fill   = GridBagConstraints.HORIZONTAL;

        int row = 0;
        addRow(p, g, row++, "ID Passageiro:", pidField);
        addRow(p, g, row++, "Data Nascimento:", dobField);

        // Separador
        addSep(p, g, row++, "RESPONSÁVEL NA ORIGEM");
        addRow(p, g, row++, "Nome:", gNameOriginField);
        addRow(p, g, row++, "Telefone:", gPhoneOriginField);
        addRow(p, g, row++, "Parentesco:", gRelOriginField);

        addSep(p, g, row++, "RESPONSÁVEL NO DESTINO");
        addRow(p, g, row++, "Nome:", gNameDestField);
        addRow(p, g, row++, "Telefone:", gPhoneDestField);
        addRow(p, g, row++, "Parentesco:", gRelDestField);

        addSep(p, g, row++, "OBSERVAÇÕES");
        addRow(p, g, row++, "Notas:", notesField);

        g.gridy = row++; g.gridx = 0; g.gridwidth = 2;
        p.add(connectingFlightCheck, g);

        JButton btRegister = DcsTheme.successButton("Registrar UMNR");
        btRegister.addActionListener(e -> registerUmnr());
        JButton btValidate = DcsTheme.primaryButton("Validar UMNR");
        btValidate.addActionListener(e -> validateUmnr());
        JButton btClear    = DcsTheme.primaryButton("Limpar");
        btClear.setBackground(DcsTheme.BG_DARK);
        btClear.addActionListener(e -> clearForm());

        JPanel btPanel = new JPanel(new FlowLayout(FlowLayout.LEFT));
        btPanel.setBackground(DcsTheme.BG_PANEL);
        btPanel.add(btRegister); btPanel.add(btValidate); btPanel.add(btClear);

        g.gridy = row;
        p.add(btPanel, g);

        return p;
    }

    private JPanel buildList() {
        String[] cols = {"ID", "Nome", "Idade", "Resp. Origem", "Tel. Origem", "Resp. Destino", "Conexão"};
        tableModel = new DefaultTableModel(cols, 0) {
            public boolean isCellEditable(int r, int c) { return false; }
        };
        table = new JTable(tableModel);
        DcsTheme.styleTable(table);
        installContextMenu(table);

        JButton refresh = DcsTheme.primaryButton("Atualizar");
        refresh.addActionListener(e -> refreshList());

        JPanel top = new JPanel(new BorderLayout());
        top.setBackground(DcsTheme.BG_DARK);
        top.add(refresh, BorderLayout.EAST);

        JPanel p = new JPanel(new BorderLayout(4, 4));
        p.setBackground(DcsTheme.BG_DARK);
        p.setBorder(DcsTheme.panelBorder("UMNRs Registrados"));
        p.add(top, BorderLayout.NORTH);
        p.add(DcsTheme.styledScroll(table), BorderLayout.CENTER);

        // Info de regulamentação
        JTextArea reg = new JTextArea(
            "Regulamentação UMNR:\n" +
            "• Mínimo 5 anos — abaixo de 5 PROIBIDO viajar desacompanhado\n" +
            "• 5–11 anos: SSR UMNR obrigatório em todo PNR\n" +
            "• 12–14 anos: SSR UMNR recomendado\n" +
            "• Pré-embarque OBRIGATÓRIO (Grupo PRE)\n" +
            "• Proibido em fileira de saída de emergência\n" +
            "• Responsável presente na origem até decolagem\n" +
            "• Responsável presente no destino para retirada\n" +
            "• Conexão: escolta entre terminais obrigatória\n" +
            "FONTE: IATA PSC Res. | ANAC/RBAC 121 §121.539"
        );
        reg.setEditable(false);
        reg.setFont(DcsTheme.FONT_SMALL);
        reg.setBackground(new Color(0x0A1929));
        reg.setForeground(new Color(0x80DEEA));
        reg.setBorder(BorderFactory.createEmptyBorder(6, 8, 6, 8));
        p.add(reg, BorderLayout.SOUTH);

        refreshList();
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
                JMenuItem mi = menuItem("Ver Confirmação UMNR");
                mi.addActionListener(ev -> showConfirmation(row));
                menu.add(mi);
                JMenuItem mi2 = menuItem("Carregar no Formulário");
                mi2.addActionListener(ev -> loadToForm(row));
                menu.add(mi2);
                menu.show(t, e.getX(), e.getY());
            }
        });
    }

    // ── Ações ─────────────────────────────────────────────────────────────

    private void registerUmnr() {
        try {
            UmnrInfo info = buildUmnrInfo();
            var result = ctx.umnrService.validateUmnr(info, null);
            ctx.umnrService.register(info);
            resultArea.setForeground(DcsTheme.SUCCESS);
            resultArea.setText(ctx.umnrService.formatUmnrConfirmation(info, null));
            refreshList();
            clearForm();
        } catch (Exception ex) {
            resultArea.setForeground(DcsTheme.DANGER);
            resultArea.setText("ERRO: " + ex.getMessage());
        }
    }

    private void validateUmnr() {
        try {
            UmnrInfo info  = buildUmnrInfo();
            var result     = ctx.umnrService.validateUmnr(info, null);
            resultArea.setForeground(result.isAllowed() ? DcsTheme.SUCCESS : DcsTheme.DANGER);
            resultArea.setText(ctx.umnrService.formatUmnrConfirmation(info, null));
        } catch (Exception ex) {
            resultArea.setForeground(DcsTheme.DANGER);
            resultArea.setText("ERRO: " + ex.getMessage());
        }
    }

    private UmnrInfo buildUmnrInfo() {
        String pid = pidField.getText().trim().toUpperCase();
        String dobStr = dobField.getText().trim();
        if (pid.isBlank() || dobStr.isBlank())
            throw new IllegalArgumentException("ID do passageiro e data de nascimento são obrigatórios.");
        LocalDate dob;
        try {
            dob = LocalDate.parse(dobStr, DateTimeFormatter.ISO_LOCAL_DATE);
        } catch (DateTimeParseException e) {
            throw new IllegalArgumentException("Data de nascimento inválida. Use formato AAAA-MM-DD.");
        }
        return new UmnrInfo(
            pid, dob,
            gNameOriginField.getText().trim(), gPhoneOriginField.getText().trim(),
            gRelOriginField.getText().trim().toUpperCase(),
            gNameDestField.getText().trim(), gPhoneDestField.getText().trim(),
            gRelDestField.getText().trim().toUpperCase(),
            connectingFlightCheck.isSelected(),
            notesField.getText().trim()
        );
    }

    private void showConfirmation(int row) {
        if (row < 0 || row >= tableModel.getRowCount()) return;
        String pid = (String) tableModel.getValueAt(row, 0);
        ctx.umnrService.findByPassenger(pid).ifPresent(info -> {
            String text = ctx.umnrService.formatUmnrConfirmation(info, null);
            JTextArea ta = new JTextArea(text);
            ta.setFont(DcsTheme.FONT_MONO);
            ta.setEditable(false);
            JOptionPane.showMessageDialog(this, new JScrollPane(ta),
                    "Confirmação UMNR", JOptionPane.INFORMATION_MESSAGE);
        });
    }

    private void loadToForm(int row) {
        if (row < 0 || row >= tableModel.getRowCount()) return;
        String pid = (String) tableModel.getValueAt(row, 0);
        ctx.umnrService.findByPassenger(pid).ifPresent(info -> {
            pidField.setText(info.getPassengerId());
            dobField.setText(info.getDateOfBirth().toString());
            gNameOriginField.setText(info.getGuardianNameOrigin());
            gPhoneOriginField.setText(info.getGuardianPhoneOrigin());
            gRelOriginField.setText(info.getGuardianRelationOrigin());
            gNameDestField.setText(info.getGuardianNameDestination());
            gPhoneDestField.setText(info.getGuardianPhoneDestination());
            gRelDestField.setText(info.getGuardianRelationDestination());
            notesField.setText(info.getNotes() != null ? info.getNotes() : "");
            connectingFlightCheck.setSelected(info.isHasConnectingFlight());
        });
    }

    private void refreshList() {
        tableModel.setRowCount(0);
        // Busca todos os passageiros UMNR registrados
        ctx.passengerRepo.findAll().stream()
                .filter(Passenger::isUmnr)
                .forEach(pax -> {
                    UmnrInfo info = pax.getUmnrInfo();
                    if (info != null) {
                        tableModel.addRow(new Object[]{
                            pax.getId(), pax.getFullName(), info.getAge() + " anos",
                            info.getGuardianNameOrigin(), info.getGuardianPhoneOrigin(),
                            info.getGuardianNameDestination(),
                            info.isHasConnectingFlight() ? "SIM ⚠" : "NÃO"
                        });
                    }
                });
    }

    private void clearForm() {
        pidField.setText(""); dobField.setText("");
        gNameOriginField.setText(""); gPhoneOriginField.setText(""); gRelOriginField.setText("");
        gNameDestField.setText(""); gPhoneDestField.setText(""); gRelDestField.setText("");
        notesField.setText(""); connectingFlightCheck.setSelected(false);
    }

    // ── Layout helpers ────────────────────────────────────────────────────

    private void addRow(JPanel p, GridBagConstraints g, int row, String lbl, JComponent field) {
        g.gridy = row; g.gridx = 0; g.gridwidth = 1; g.weightx = 0;
        p.add(DcsTheme.fieldLabel(lbl), g);
        g.gridx = 1; g.weightx = 1;
        p.add(field, g);
    }

    private void addSep(JPanel p, GridBagConstraints g, int row, String title) {
        g.gridy = row; g.gridx = 0; g.gridwidth = 2;
        JLabel l = new JLabel("── " + title + " ──");
        l.setFont(new Font("Segoe UI", Font.BOLD, 10));
        l.setForeground(DcsTheme.ACCENT2);
        p.add(l, g);
    }

    private JMenuItem menuItem(String text) {
        JMenuItem mi = new JMenuItem(text);
        mi.setBackground(DcsTheme.BG_PANEL);
        mi.setForeground(DcsTheme.TEXT_MAIN);
        mi.setFont(DcsTheme.FONT_SMALL);
        return mi;
    }
}
