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
import java.util.concurrent.atomic.AtomicInteger;

public class CheckInPanel extends JPanel {
    private static final DateTimeFormatter FMT = DateTimeFormatter.ofPattern("dd/MM HH:mm");
    private static final AtomicInteger PAX_SEQ = new AtomicInteger(100);

    private final AppContext ctx;
    private final JTextField flightField, pnrField, docField, lastNameField, firstNameField, seatField;
    private final JComboBox<String> docTypeCombo, lookupModeCombo;
    private final JTextArea resultArea;
    private DefaultTableModel paxTableModel;
    private JTable paxTable;

    // Modos de lookup no balcão (como CIAs reais operam)
    private static final String[] LOOKUP_MODES = {
        "PNR + Sobrenome",
        "Documento + Sobrenome",
        "Ticket + Sobrenome",
        "ID Direto"
    };

    public CheckInPanel(AppContext ctx) {
        this.ctx = ctx;
        setBackground(DcsTheme.BG_DARK);
        setLayout(new BorderLayout(8, 8));
        setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        JPanel header = new JPanel(new BorderLayout());
        header.setBackground(DcsTheme.HEADER_BG);
        header.setBorder(BorderFactory.createEmptyBorder(8, 12, 8, 12));
        header.add(DcsTheme.headerLabel("CHECK-IN — PROCESSAMENTO DE PASSAGEIROS"), BorderLayout.WEST);
        add(header, BorderLayout.NORTH);

        flightField    = DcsTheme.styledField(); flightField.setPreferredSize(new Dimension(100, 26));
        pnrField       = DcsTheme.styledField(); pnrField.setPreferredSize(new Dimension(100, 26));
        pnrField.setToolTipText("PNR / Número do ticket / ID — conforme modo de busca");
        docField       = DcsTheme.styledField(); docField.setPreferredSize(new Dimension(130, 26));
        lastNameField  = DcsTheme.styledField(); lastNameField.setPreferredSize(new Dimension(130, 26));
        firstNameField = DcsTheme.styledField(); firstNameField.setPreferredSize(new Dimension(130, 26));
        seatField      = DcsTheme.styledField(); seatField.setPreferredSize(new Dimension(70, 26));
        docTypeCombo   = new JComboBox<>(new String[]{"CPF", "RG", "PASSAPORTE", "RNE", "CIE"});
        docTypeCombo.setBackground(DcsTheme.BG_PANEL);
        docTypeCombo.setForeground(DcsTheme.TEXT_MAIN);
        lookupModeCombo = new JComboBox<>(LOOKUP_MODES);
        lookupModeCombo.setBackground(DcsTheme.BG_PANEL);
        lookupModeCombo.setForeground(DcsTheme.TEXT_MAIN);
        lookupModeCombo.addActionListener(e -> updateLookupLabels());

        JSplitPane split = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, buildForm(), buildPassengerList());
        split.setDividerLocation(440);
        split.setBackground(DcsTheme.BG_DARK);
        split.setBorder(null);
        add(split, BorderLayout.CENTER);

        resultArea = new JTextArea(4, 40);
        resultArea.setEditable(false);
        resultArea.setBackground(DcsTheme.BG_DARK);
        resultArea.setForeground(DcsTheme.SUCCESS);
        resultArea.setFont(DcsTheme.FONT_MONO);
        resultArea.setBorder(BorderFactory.createEmptyBorder(4, 8, 4, 8));
        JScrollPane rs = new JScrollPane(resultArea);
        rs.setBorder(DcsTheme.panelBorder("Resultado"));
        rs.setPreferredSize(new Dimension(0, 100));
        add(rs, BorderLayout.SOUTH);
    }

    private JPanel buildForm() {
        JPanel p = new JPanel(new GridBagLayout());
        p.setBackground(DcsTheme.BG_PANEL);
        p.setBorder(DcsTheme.panelBorder("Dados do Passageiro"));
        GridBagConstraints g = new GridBagConstraints();
        g.insets = new Insets(4, 8, 4, 8);
        g.anchor = GridBagConstraints.WEST;
        g.fill   = GridBagConstraints.HORIZONTAL;

        int row = 0;
        addRow(p, g, row++, "Voo:", flightField);

        // Modo de busca
        g.gridy = row; g.gridx = 0; g.gridwidth = 1; g.weightx = 0;
        p.add(DcsTheme.fieldLabel("Modo Busca:"), g);
        g.gridx = 1; g.weightx = 1;
        p.add(lookupModeCombo, g);
        row++;

        addRow(p, g, row++, "Sobrenome:", lastNameField);

        // Campo dinâmico (PNR/Documento/Ticket/ID)
        final JLabel dynLabel = new JLabel("PNR:");
        dynLabel.setFont(DcsTheme.FONT_SMALL);
        dynLabel.setForeground(DcsTheme.TEXT_DIM);
        g.gridy = row; g.gridx = 0; g.gridwidth = 1; g.weightx = 0;
        p.add(dynLabel, g);
        g.gridx = 1; g.weightx = 1;
        p.add(pnrField, g);
        row++;

        // Campos para novo passageiro
        JSeparator sep = new JSeparator();
        sep.setForeground(DcsTheme.ACCENT);
        g.gridy = row++; g.gridx = 0; g.gridwidth = 2;
        p.add(sep, g);

        JLabel newPaxLabel = new JLabel("— Novo passageiro (preencha para criar) —");
        newPaxLabel.setFont(DcsTheme.FONT_SMALL);
        newPaxLabel.setForeground(DcsTheme.TEXT_DIM);
        g.gridy = row++; p.add(newPaxLabel, g);

        addRow(p, g, row++, "Nome:", firstNameField);

        g.gridy = row; g.gridx = 0; g.gridwidth = 1; g.weightx = 0;
        p.add(DcsTheme.fieldLabel("Tipo Doc:"), g);
        g.gridx = 1; g.weightx = 1;
        p.add(docTypeCombo, g);
        row++;

        addRow(p, g, row++, "Nº Documento:", docField);
        addRow(p, g, row++, "Assento:", seatField);

        // Botões
        JButton btCI    = DcsTheme.primaryButton("Fazer Check-in");
        JButton btNew   = DcsTheme.successButton("Novo Passageiro + CI");
        JButton btClear = DcsTheme.primaryButton("Limpar");
        btClear.setBackground(DcsTheme.BG_DARK);

        btCI.addActionListener(e    -> doCheckIn());
        btNew.addActionListener(e   -> doNewPassengerCheckIn());
        btClear.addActionListener(e -> clearForm());

        JPanel btPanel = new JPanel(new FlowLayout(FlowLayout.LEFT));
        btPanel.setBackground(DcsTheme.BG_PANEL);
        btPanel.add(btCI); btPanel.add(btNew); btPanel.add(btClear);

        g.gridy = row; g.gridx = 0; g.gridwidth = 2;
        p.add(btPanel, g);

        // Atualiza label do campo dinâmico
        lookupModeCombo.addActionListener(e -> {
            int mode = lookupModeCombo.getSelectedIndex();
            dynLabel.setText(switch (mode) {
                case 0 -> "PNR:";
                case 1 -> "Documento:";
                case 2 -> "Ticket:";
                default -> "ID Passageiro:";
            });
            pnrField.setToolTipText(switch (mode) {
                case 0 -> "PNR de 6 caracteres (ex: ABC123)";
                case 1 -> "Número do documento de identidade";
                case 2 -> "Número do ticket eletrônico";
                default -> "ID interno do passageiro (P001, P002, ...)";
            });
        });

        return p;
    }

    private void addRow(JPanel p, GridBagConstraints g, int row, String lbl, JComponent field) {
        g.gridy = row; g.gridx = 0; g.gridwidth = 1; g.weightx = 0;
        p.add(DcsTheme.fieldLabel(lbl), g);
        g.gridx = 1; g.weightx = 1;
        p.add(field, g);
    }

    private JPanel buildPassengerList() {
        String[] cols = {"Seq", "PNR", "Passageiro", "Voo", "Assento", "Classe", "Hora CI", "UMNR/PRM"};
        paxTableModel = new DefaultTableModel(cols, 0) {
            public boolean isCellEditable(int r, int c) { return false; }
        };
        paxTable = new JTable(paxTableModel);
        DcsTheme.styleTable(paxTable);
        installTableContextMenu(paxTable);

        JTextField filterField = DcsTheme.styledField();
        filterField.setPreferredSize(new Dimension(120, 26));
        filterField.setToolTipText("Filtrar por número de voo");

        JButton refresh = DcsTheme.primaryButton("Atualizar");
        refresh.addActionListener(e -> refreshPaxList(filterField.getText().trim()));

        JPanel top = new JPanel(new BorderLayout(6, 0));
        top.setBackground(DcsTheme.BG_DARK);
        top.setBorder(BorderFactory.createEmptyBorder(0, 0, 4, 0));
        top.add(DcsTheme.fieldLabel("Voo:"), BorderLayout.WEST);
        top.add(filterField, BorderLayout.CENTER);
        top.add(refresh, BorderLayout.EAST);

        JPanel p = new JPanel(new BorderLayout(4, 4));
        p.setBackground(DcsTheme.BG_DARK);
        p.setBorder(DcsTheme.panelBorder("Lista de Passageiros com Check-in"));
        p.add(top, BorderLayout.NORTH);
        p.add(DcsTheme.styledScroll(paxTable), BorderLayout.CENTER);

        refreshPaxList("");
        return p;
    }

    /** Menu de contexto (botão direito) na tabela de passageiros. */
    private void installTableContextMenu(JTable table) {
        table.addMouseListener(new MouseAdapter() {
            @Override public void mousePressed(MouseEvent e)  { if (e.isPopupTrigger()) showMenu(e); }
            @Override public void mouseReleased(MouseEvent e) { if (e.isPopupTrigger()) showMenu(e); }

            private void showMenu(MouseEvent e) {
                int row = table.rowAtPoint(e.getPoint());
                if (row >= 0) table.setRowSelectionInterval(row, row);

                JPopupMenu menu = new JPopupMenu();
                menu.setBackground(DcsTheme.BG_PANEL);

                JMenuItem miDetail = menuItem("Ver Detalhes do Passageiro");
                miDetail.addActionListener(ev -> showPassengerDetail(row));
                menu.add(miDetail);

                JMenuItem miPrint = menuItem("Reimprimir Boarding Pass");
                miPrint.addActionListener(ev -> reprintBoardingPass(row));
                menu.add(miPrint);

                JMenuItem miUndo = menuItem("Desfazer Check-in");
                miUndo.addActionListener(ev -> undoCheckIn(row));
                menu.add(miUndo);

                menu.addSeparator();

                JMenuItem miBaggage = menuItem("Ver Bagagens do Passageiro");
                miBaggage.addActionListener(ev -> showPassengerBaggage(row));
                menu.add(miBaggage);

                JMenuItem miSeat = menuItem("Preencher Assento no Formulário");
                miSeat.addActionListener(ev -> fillSeatFromTable(row));
                menu.add(miSeat);

                menu.show(table, e.getX(), e.getY());
            }
        });
    }

    // ── Ações de check-in ─────────────────────────────────────────────────

    private void doCheckIn() {
        try {
            String flight = flightField.getText().trim().toUpperCase();
            String lastName = lastNameField.getText().trim().toUpperCase();
            String ref    = pnrField.getText().trim().toUpperCase();
            String seat   = seatField.getText().trim().toUpperCase();
            int mode      = lookupModeCombo.getSelectedIndex();

            if (flight.isBlank() || seat.isBlank())
                throw new IllegalArgumentException("Voo e assento são obrigatórios.");

            BoardingPass bp;
            switch (mode) {
                case 0: // PNR + Sobrenome
                    bp = ctx.checkInService.checkInByLastNameAndPnr(flight, lastName, ref, seat);
                    break;
                case 1: // Documento + Sobrenome
                    bp = ctx.checkInService.checkInByLastNameAndDocument(flight, lastName, ref, seat);
                    break;
                case 2: // Ticket + Sobrenome
                    bp = ctx.checkInService.checkInByLastNameAndTicket(flight, lastName, ref, seat);
                    break;
                default: // ID direto (modo legado)
                    bp = ctx.checkInService.checkIn(flight, ref, seat);
                    break;
            }
            showBoardingPass(bp);
            clearForm();
            refreshPaxList("");
        } catch (Exception ex) {
            showError(ex.getMessage());
        }
    }

    private void doNewPassengerCheckIn() {
        try {
            String flight  = flightField.getText().trim().toUpperCase();
            String last    = lastNameField.getText().trim().toUpperCase();
            String first   = firstNameField.getText().trim().toUpperCase();
            String doc     = docField.getText().trim().toUpperCase();
            String seat    = seatField.getText().trim().toUpperCase();
            String docType = (String) docTypeCombo.getSelectedItem();

            if (last.isBlank() || first.isBlank() || doc.isBlank() || seat.isBlank() || flight.isBlank())
                throw new IllegalArgumentException("Preencha todos os campos obrigatórios.");

            String id  = "P" + PAX_SEQ.getAndIncrement();
            String pnr = generatePnr();
            String ticket = "957" + (long)(Math.random() * 9_000_000_000L + 1_000_000_000L);

            Passenger p = new Passenger(id, last, first, doc, docType, "BR", pnr, ticket);
            ctx.checkInService.addPassenger(p);

            BoardingPass bp = ctx.checkInService.checkIn(flight, id, seat);
            showBoardingPass(bp);
            clearForm();
            refreshPaxList("");
        } catch (Exception ex) {
            showError(ex.getMessage());
        }
    }

    // ── Ações do menu de contexto ─────────────────────────────────────────

    private void showPassengerDetail(int row) {
        if (row < 0 || row >= paxTableModel.getRowCount()) return;
        String pnr    = (String) paxTableModel.getValueAt(row, 1);
        String name   = (String) paxTableModel.getValueAt(row, 2);
        String flight = (String) paxTableModel.getValueAt(row, 3);
        String seat   = (String) paxTableModel.getValueAt(row, 4);
        String cls    = (String) paxTableModel.getValueAt(row, 5);
        String flags  = (String) paxTableModel.getValueAt(row, 7);

        String msg = String.format(
            "Passageiro  : %s%nPNR         : %s%nVoo         : %s%nAssento     : %s%nClasse      : %s%nFlags       : %s",
            name, pnr, flight, seat, cls, flags.isBlank() ? "—" : flags);
        JOptionPane.showMessageDialog(this, msg, "Detalhes do Passageiro", JOptionPane.INFORMATION_MESSAGE);
    }

    private void reprintBoardingPass(int row) {
        if (row < 0 || row >= paxTableModel.getRowCount()) return;
        String pnr    = (String) paxTableModel.getValueAt(row, 1);
        String flight = (String) paxTableModel.getValueAt(row, 3);
        try {
            ctx.passengerRepo.findByPnr(pnr).ifPresent(pax -> {
                ctx.boardingPassRepo.find(flight, pax.getId()).ifPresent(bp -> {
                    String text = ctx.emissionService.generateBoardingPassText(bp);
                    JTextArea ta = new JTextArea(text);
                    ta.setFont(DcsTheme.FONT_MONO);
                    ta.setEditable(false);
                    JOptionPane.showMessageDialog(this, new JScrollPane(ta),
                            "Boarding Pass — " + pax.getFullName(), JOptionPane.PLAIN_MESSAGE);
                });
            });
        } catch (Exception ex) {
            showError(ex.getMessage());
        }
    }

    private void undoCheckIn(int row) {
        if (row < 0 || row >= paxTableModel.getRowCount()) return;
        String pnr    = (String) paxTableModel.getValueAt(row, 1);
        String name   = (String) paxTableModel.getValueAt(row, 2);
        String flight = (String) paxTableModel.getValueAt(row, 3);
        int confirm = JOptionPane.showConfirmDialog(this,
                "Desfazer check-in de " + name + " no voo " + flight + "?",
                "Confirmar", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
        if (confirm != JOptionPane.YES_OPTION) return;
        try {
            ctx.passengerRepo.findByPnr(pnr).ifPresent(pax ->
                ctx.checkInService.undoCheckIn(flight, pax.getId()));
            refreshPaxList("");
            resultArea.setForeground(DcsTheme.WARNING);
            resultArea.setText("Check-in de " + name + " desfeito.");
        } catch (Exception ex) {
            showError(ex.getMessage());
        }
    }

    private void showPassengerBaggage(int row) {
        if (row < 0 || row >= paxTableModel.getRowCount()) return;
        String pnr    = (String) paxTableModel.getValueAt(row, 1);
        String flight = (String) paxTableModel.getValueAt(row, 3);
        try {
            ctx.passengerRepo.findByPnr(pnr).ifPresent(pax -> {
                var bags = ctx.baggageService.getPassengerBaggageOnFlight(pax.getId(), flight);
                if (bags.isEmpty()) {
                    JOptionPane.showMessageDialog(this,
                            "Nenhuma bagagem registrada.", "Bagagens", JOptionPane.INFORMATION_MESSAGE);
                    return;
                }
                StringBuilder sb = new StringBuilder("Bagagens de " + pax.getFullName() + " — " + flight + "\n\n");
                double total = 0;
                for (var b : bags) {
                    sb.append(String.format("  Tag: %-12s  Peso: %5.1f kg  Status: %s%n",
                            b.getTagNumber(), b.getWeightKg(), b.statusLabel()));
                    total += b.getWeightKg();
                }
                sb.append(String.format("%nTotal: %.1f kg", total));
                JOptionPane.showMessageDialog(this, sb.toString(), "Bagagens", JOptionPane.INFORMATION_MESSAGE);
            });
        } catch (Exception ex) {
            showError(ex.getMessage());
        }
    }

    private void fillSeatFromTable(int row) {
        if (row < 0 || row >= paxTableModel.getRowCount()) return;
        seatField.setText((String) paxTableModel.getValueAt(row, 4));
        flightField.setText((String) paxTableModel.getValueAt(row, 3));
    }

    // ── Helpers ───────────────────────────────────────────────────────────

    private void showBoardingPass(BoardingPass bp) {
        resultArea.setForeground(DcsTheme.SUCCESS);
        resultArea.setText(
            "=== BOARDING PASS EMITIDO ===\n" +
            String.format("%-20s  VOO: %-8s  SEQ: %s%n",
                    bp.getPassengerName(), bp.getFlightNumber(), bp.getSequenceNumber()) +
            String.format("%-4s → %-4s   ASSENTO: %-5s  CLASSE: %s%n",
                    bp.getOrigin(), bp.getDestination(), bp.getSeat(), bp.getSeatClass().getLabel()) +
            String.format("PARTIDA: %s  GATE: %s  PNR: %s%n",
                    bp.getDeparture().format(FMT),
                    bp.getGate() != null ? bp.getGate() : "—",
                    bp.getPnr())
        );
    }

    private void refreshPaxList(String filter) {
        paxTableModel.setRowCount(0);
        List<Flight> flights = ctx.flightService.getAllFlights();
        for (Flight f : flights) {
            if (!filter.isBlank() && !f.getFlightNumber().contains(filter.toUpperCase())) continue;
            for (BoardingPass bp : ctx.checkInService.getFlightPassengerList(f.getFlightNumber())) {
                // Flags UMNR/PRM
                String flags = "";
                ctx.passengerRepo.findById(bp.getPassengerId()).ifPresent(pax -> {
                    // flags não pode ser assinalado aqui diretamente, então pegamos depois
                });
                String pid = bp.getPassengerId();
                var paxOpt = ctx.passengerRepo.findById(pid);
                String flagStr = "";
                if (paxOpt.isPresent()) {
                    Passenger pax = paxOpt.get();
                    if (pax.isUmnr())   flagStr += "UMNR ";
                    if (pax.isPrm())    flagStr += pax.getPrmType() != null ? pax.getPrmType() : "PRM";
                    if (pax.isInfantLap()) flagStr += "INF";
                }
                paxTableModel.addRow(new Object[]{
                    bp.getSequenceNumber(), bp.getPnr(), bp.getPassengerName(),
                    bp.getFlightNumber(), bp.getSeat(), bp.getSeatClass().getLabel(),
                    bp.getDeparture().format(FMT), flagStr.trim()
                });
            }
        }
    }

    private void updateLookupLabels() { /* handled via listener in buildForm */ }

    private void clearForm() {
        flightField.setText(""); pnrField.setText(""); docField.setText("");
        lastNameField.setText(""); firstNameField.setText(""); seatField.setText("");
    }

    private String generatePnr() {
        String chars = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < 6; i++) sb.append(chars.charAt((int)(Math.random() * chars.length())));
        return sb.toString();
    }

    private void showError(String msg) {
        resultArea.setForeground(DcsTheme.DANGER);
        resultArea.setText("ERRO: " + msg);
    }

    private JMenuItem menuItem(String text) {
        JMenuItem mi = new JMenuItem(text);
        mi.setBackground(DcsTheme.BG_PANEL);
        mi.setForeground(DcsTheme.TEXT_MAIN);
        mi.setFont(DcsTheme.FONT_SMALL);
        return mi;
    }
}
