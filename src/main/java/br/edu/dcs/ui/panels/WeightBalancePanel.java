package br.edu.dcs.ui.panels;

import br.edu.dcs.model.anac.WeightBalance;
import br.edu.dcs.service.AppContext;
import br.edu.dcs.ui.DcsTheme;

import javax.swing.*;
import java.awt.*;

public class WeightBalancePanel extends JPanel {
    private final AppContext ctx;
    private final JTextField flightField, fuelField, cgField;
    private final JTextArea resultArea;
    private final JProgressBar loadFactorBar;

    public WeightBalancePanel(AppContext ctx) {
        this.ctx = ctx;
        setBackground(DcsTheme.BG_DARK);
        setLayout(new BorderLayout(8, 8));
        setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        JPanel header = new JPanel(new BorderLayout());
        header.setBackground(DcsTheme.HEADER_BG);
        header.setBorder(BorderFactory.createEmptyBorder(8, 12, 8, 12));
        header.add(DcsTheme.headerLabel("PESO & BALANCEAMENTO  |  RBAC 121 §121.693-707"), BorderLayout.WEST);
        add(header, BorderLayout.NORTH);

        flightField = DcsTheme.styledField(); flightField.setPreferredSize(new Dimension(100, 26));
        fuelField   = DcsTheme.styledField(); fuelField.setPreferredSize(new Dimension(100, 26)); fuelField.setText("8000");
        cgField     = DcsTheme.styledField(); cgField.setPreferredSize(new Dimension(80, 26));   cgField.setText("25.0");

        resultArea = new JTextArea(20, 50);
        resultArea.setEditable(false);
        resultArea.setFont(DcsTheme.FONT_MONO);
        resultArea.setBackground(DcsTheme.BG_DARK);
        resultArea.setForeground(DcsTheme.TEXT_MAIN);
        resultArea.setBorder(BorderFactory.createEmptyBorder(8, 12, 8, 12));

        loadFactorBar = new JProgressBar(0, 100);
        loadFactorBar.setStringPainted(true);
        loadFactorBar.setBackground(DcsTheme.BG_PANEL);
        loadFactorBar.setForeground(DcsTheme.SUCCESS);
        loadFactorBar.setFont(DcsTheme.FONT_BOLD);
        loadFactorBar.setPreferredSize(new Dimension(0, 24));

        add(buildInputPanel(), BorderLayout.WEST);
        add(buildResultPanel(), BorderLayout.CENTER);
    }

    private JPanel buildInputPanel() {
        JPanel p = new JPanel(new GridBagLayout());
        p.setBackground(DcsTheme.BG_PANEL);
        p.setBorder(DcsTheme.panelBorder("Dados de Entrada — RBAC 121 §121.693"));
        p.setPreferredSize(new Dimension(300, 0));
        GridBagConstraints g = new GridBagConstraints();
        g.insets = new Insets(6, 8, 6, 8);
        g.anchor = GridBagConstraints.WEST;
        g.fill = GridBagConstraints.HORIZONTAL;

        addRow(p, g, 0, "Número do Voo:", flightField);
        addRow(p, g, 1, "Combustível (kg):", fuelField);
        addRow(p, g, 2, "CG (% MAC):", cgField);

        // Referência normativa
        JTextArea ref = new JTextArea(
            "Pesos Padrão IATA/ANAC:\n" +
            "• Adulto: 84 kg (incl. 6 kg hand bag)\n" +
            "• Criança: 35 kg\n" +
            "• Bebê de colo: 10 kg\n\n" +
            "Base legal:\n" +
            "RBAC 121 §121.693 — Cálculo P&B\n" +
            "RBAC 121 §121.695 — Pesos padrão\n" +
            "RBAC 91 §91.9 — Limites MTOW");
        ref.setEditable(false);
        ref.setFont(DcsTheme.FONT_SMALL);
        ref.setBackground(DcsTheme.BG_DARK);
        ref.setForeground(DcsTheme.TEXT_DIM);
        ref.setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));
        g.gridy = 3; g.gridx = 0; g.gridwidth = 2;
        p.add(ref, g);

        JButton calc = DcsTheme.primaryButton("Calcular P&B");
        calc.setPreferredSize(new Dimension(200, 36));
        calc.addActionListener(e -> calculate());
        g.gridy = 4;
        p.add(calc, g);

        JButton approve = DcsTheme.successButton("Aprovar (Assinar)");
        approve.addActionListener(e -> JOptionPane.showMessageDialog(this,
                "P&B aprovado e assinado pelo agente.\nConforme RBAC 121 §121.693.",
                "P&B Aprovado", JOptionPane.INFORMATION_MESSAGE));
        g.gridy = 5;
        p.add(approve, g);

        return p;
    }

    private JPanel buildResultPanel() {
        JPanel p = new JPanel(new BorderLayout(4, 4));
        p.setBackground(DcsTheme.BG_DARK);
        p.setBorder(DcsTheme.panelBorder("Resultado do Cálculo"));
        p.add(loadFactorBar, BorderLayout.NORTH);
        p.add(new JScrollPane(resultArea), BorderLayout.CENTER);
        return p;
    }

    private void calculate() {
        try {
            String fn   = flightField.getText().trim().toUpperCase();
            double fuel = Double.parseDouble(fuelField.getText().trim().replace(",", "."));
            double cg   = Double.parseDouble(cgField.getText().trim().replace(",", "."));

            var flight = ctx.flightService.getFlight(fn);
            WeightBalance wb = ctx.weightBalanceService.calculate(flight, fuel, cg);

            int pct = (int) wb.getLoadFactor();
            loadFactorBar.setValue(Math.min(pct, 100));
            loadFactorBar.setString(String.format("Load Factor: %.1f%%", wb.getLoadFactor()));
            loadFactorBar.setForeground(pct > 95 ? DcsTheme.DANGER : pct > 85 ? DcsTheme.WARNING : DcsTheme.SUCCESS);

            boolean ok = wb.isWithinLimits();
            String status = ok ? "✓ APROVADO — Dentro dos limites" : "✗ EXCEDE LIMITE — NÃO AUTORIZADO";

            resultArea.setForeground(ok ? DcsTheme.SUCCESS : DcsTheme.DANGER);
            resultArea.setText(buildReport(flight.getFlightNumber(), wb, status));

            // Registrar na conformidade ANAC
            ctx.complianceService.checkWeightLimits(fn,
                    wb.getTakeoffWeight(), wb.getMaxTakeoffWeight(),
                    wb.getZeroFuelWeight(), wb.getMaxZeroFuelWeight());

        } catch (NumberFormatException ex) {
            JOptionPane.showMessageDialog(this, "Valores numéricos inválidos.", "Erro", JOptionPane.ERROR_MESSAGE);
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Erro", JOptionPane.ERROR_MESSAGE);
        }
    }

    private String buildReport(String fn, WeightBalance wb, String status) {
        return String.format(
            "═══════════════════════════════════════\n" +
            "  LOADSHEET — VOO %s\n" +
            "  RBAC 121 §121.693 — Peso e Balanceamento\n" +
            "═══════════════════════════════════════\n\n" +
            "  PAX (adultos):    %3d  ×  %.0f kg  =  %.0f kg\n" +
            "  Crianças:         %3d  ×  %.0f kg  =  %.0f kg\n" +
            "  Bebês de colo:    %3d  ×  %.0f kg  =  %.0f kg\n" +
            "  Bagagem total:                        %.1f kg\n" +
            "  Carga:                                %.1f kg\n" +
            "  Peso Operacional Vazio (OEW):         %.0f kg\n" +
            "  ─────────────────────────────────────────\n" +
            "  Zero Fuel Weight (ZFW):               %.0f kg\n" +
            "  MZFW (máximo):                        %.0f kg\n" +
            "  Margem ZFW:                           %.0f kg\n\n" +
            "  Combustível:                          %.0f kg\n" +
            "  ─────────────────────────────────────────\n" +
            "  Takeoff Weight (TOW):                 %.0f kg\n" +
            "  MTOW (máximo):                        %.0f kg\n" +
            "  Margem TOW:                           %.0f kg\n" +
            "  Load Factor:                          %.1f%%\n\n" +
            "  CG (% MAC):                           %.1f%%\n" +
            "  Limite Dianteiro:                     %.1f%%\n" +
            "  Limite Traseiro:                      %.1f%%\n\n" +
            "  STATUS: %s\n" +
            "═══════════════════════════════════════\n",
            fn,
            wb.getPaxCount(), WeightBalance.STD_ADULT_AVG, (double)wb.getPaxCount() * WeightBalance.STD_ADULT_AVG,
            wb.getChildCount(), WeightBalance.STD_CHILD, (double)wb.getChildCount() * WeightBalance.STD_CHILD,
            wb.getInfantCount(), WeightBalance.STD_INFANT, (double)wb.getInfantCount() * WeightBalance.STD_INFANT,
            wb.getTotalBagWeight(),
            wb.getCargoWeight(),
            wb.getOperatingEmptyWeight(),
            wb.getZeroFuelWeight(), wb.getMaxZeroFuelWeight(), wb.getMaxZeroFuelWeight() - wb.getZeroFuelWeight(),
            wb.getFuelWeight(),
            wb.getTakeoffWeight(), wb.getMaxTakeoffWeight(), wb.getMaxTakeoffWeight() - wb.getTakeoffWeight(),
            wb.getLoadFactor(),
            wb.getCgPercentMac(), wb.getCgForwardLimit(), wb.getCgAftLimit(),
            status
        );
    }

    private void addRow(JPanel p, GridBagConstraints g, int row, String lbl, JComponent field) {
        g.gridy = row; g.gridx = 0; g.gridwidth = 1; g.weightx = 0;
        p.add(DcsTheme.fieldLabel(lbl), g);
        g.gridx = 1; g.weightx = 1;
        p.add(field, g);
    }
}
