package br.edu.dcs.ui.panels;

import br.edu.dcs.model.BoardingPass;
import br.edu.dcs.service.AppContext;
import br.edu.dcs.service.EmissionService.BagTagData;
import br.edu.dcs.ui.DcsTheme;

import com.google.zxing.BarcodeFormat;
import com.google.zxing.MultiFormatWriter;
import com.google.zxing.client.j2se.MatrixToImageWriter;
import com.google.zxing.common.BitMatrix;

import javax.swing.*;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.image.BufferedImage;
import java.util.List;

public class EmissionPanel extends JPanel {
    private final AppContext ctx;
    private final JTextField flightField, paxIdField;
    private final JTextArea outputArea;
    private final JLabel barcodeLabel, qrLabel;

    public EmissionPanel(AppContext ctx) {
        this.ctx = ctx;
        setBackground(DcsTheme.BG_DARK);
        setLayout(new BorderLayout(8, 8));
        setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        JPanel header = new JPanel(new BorderLayout());
        header.setBackground(DcsTheme.HEADER_BG);
        header.setBorder(BorderFactory.createEmptyBorder(8, 12, 8, 12));
        header.add(DcsTheme.headerLabel(
                "EMISSÃO — BOARDING PASS (BCBP IATA Res.792) | ETIQUETA DE BAGAGEM (IATA Res.740)"),
                BorderLayout.WEST);
        add(header, BorderLayout.NORTH);

        flightField = DcsTheme.styledField(); flightField.setPreferredSize(new Dimension(100, 26));
        paxIdField  = DcsTheme.styledField(); paxIdField.setPreferredSize(new Dimension(100, 26));

        outputArea = new JTextArea();
        outputArea.setFont(DcsTheme.FONT_MONO);
        outputArea.setBackground(DcsTheme.BG_DARK);
        outputArea.setForeground(DcsTheme.TEXT_MAIN);
        outputArea.setEditable(false);
        outputArea.setBorder(BorderFactory.createEmptyBorder(6, 10, 6, 10));

        barcodeLabel = new JLabel();
        barcodeLabel.setHorizontalAlignment(SwingConstants.CENTER);
        barcodeLabel.setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));

        qrLabel = new JLabel();
        qrLabel.setHorizontalAlignment(SwingConstants.CENTER);
        qrLabel.setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));

        add(buildControlPanel(), BorderLayout.WEST);
        add(buildOutputPanel(), BorderLayout.CENTER);
    }

    private JPanel buildControlPanel() {
        JPanel p = new JPanel(new GridBagLayout());
        p.setBackground(DcsTheme.BG_PANEL);
        p.setBorder(DcsTheme.panelBorder("Emitir Documentos"));
        p.setPreferredSize(new Dimension(280, 0));
        GridBagConstraints g = new GridBagConstraints();
        g.insets = new Insets(6, 8, 6, 8);
        g.fill = GridBagConstraints.HORIZONTAL;
        g.anchor = GridBagConstraints.WEST;

        addRow(p, g, 0, "Voo:", flightField);
        addRow(p, g, 1, "ID Passageiro:", paxIdField);

        JButton emitBP   = DcsTheme.primaryButton("Emitir Boarding Pass");
        JButton emitTag  = DcsTheme.primaryButton("Emitir Etiqueta(s) de Bagagem");
        JButton emitAll  = DcsTheme.successButton("Emitir Tudo");

        emitBP.addActionListener(e  -> emitBoardingPass());
        emitTag.addActionListener(e -> emitBagTag());
        emitAll.addActionListener(e -> { emitBoardingPass(); emitBagTag(); });

        g.gridy = 2; g.gridx = 0; g.gridwidth = 2;
        p.add(emitBP, g);
        g.gridy = 3;
        p.add(emitTag, g);
        g.gridy = 4;
        p.add(emitAll, g);

        // Legenda normas
        JTextArea ref = new JTextArea(
                "Normas aplicadas:\n" +
                "• IATA Res.792 v7 (BCBP)\n" +
                "• IATA Res.740 (Bag Tag)\n" +
                "• IATA AHM 751 (Tag Format)\n\n" +
                "BCBP: QR Code 2D\n" +
                "Bag Tag: Code128 (1D)\n\n" +
                "Prefixos IATA:\n" +
                "057 = LATAM\n" +
                "279 = GOL\n" +
                "568 = AZUL");
        ref.setEditable(false);
        ref.setFont(DcsTheme.FONT_SMALL);
        ref.setBackground(DcsTheme.BG_DARK);
        ref.setForeground(DcsTheme.TEXT_DIM);
        ref.setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));
        g.gridy = 5;
        p.add(ref, g);

        return p;
    }

    private JPanel buildOutputPanel() {
        JPanel barcodePanel = new JPanel(new GridLayout(1, 2, 10, 0));
        barcodePanel.setBackground(DcsTheme.BG_DARK);
        barcodePanel.setBorder(BorderFactory.createEmptyBorder(0, 0, 6, 0));

        JPanel qrWrap = new JPanel(new BorderLayout());
        qrWrap.setBackground(DcsTheme.BG_DARK);
        qrWrap.setBorder(DcsTheme.panelBorder("QR Code — Boarding Pass (BCBP)"));
        qrWrap.add(qrLabel, BorderLayout.CENTER);
        qrWrap.setPreferredSize(new Dimension(0, 200));

        JPanel bcWrap = new JPanel(new BorderLayout());
        bcWrap.setBackground(DcsTheme.BG_DARK);
        bcWrap.setBorder(DcsTheme.panelBorder("Code128 — License Plate (Res.740)"));
        bcWrap.add(barcodeLabel, BorderLayout.CENTER);
        bcWrap.setPreferredSize(new Dimension(0, 200));

        barcodePanel.add(qrWrap);
        barcodePanel.add(bcWrap);

        JPanel out = new JPanel(new BorderLayout(4, 4));
        out.setBackground(DcsTheme.BG_DARK);
        out.setBorder(DcsTheme.panelBorder("Documento Emitido"));
        out.add(barcodePanel, BorderLayout.NORTH);
        out.add(new JScrollPane(outputArea), BorderLayout.CENTER);
        return out;
    }

    // ── Actions ───────────────────────────────────────────────────────

    private void emitBoardingPass() {
        try {
            String fn  = flightField.getText().trim().toUpperCase();
            String pid = paxIdField.getText().trim().toUpperCase();
            if (fn.isBlank() || pid.isBlank()) { showError("Preencha Voo e ID."); return; }

            BoardingPass bp = ctx.boardingPassRepo.find(fn, pid)
                    .orElseThrow(() -> new IllegalStateException("Boarding pass não encontrado."));

            String text   = ctx.emissionService.generateBoardingPassText(bp);
            String bcbp   = ctx.emissionService.generateBcbpString(bp);
            outputArea.setForeground(DcsTheme.TEXT_MAIN);
            outputArea.setText(text + "\n\nBCBP String (IATA Res.792 v7):\n" + bcbp);

            // Gerar QR Code do BCBP
            qrLabel.setIcon(new ImageIcon(generateQR(bcbp, 180, 180)));

        } catch (Exception ex) {
            showError(ex.getMessage());
        }
    }

    private void emitBagTag() {
        try {
            String fn  = flightField.getText().trim().toUpperCase();
            String pid = paxIdField.getText().trim().toUpperCase();
            if (fn.isBlank() || pid.isBlank()) { showError("Preencha Voo e ID."); return; }

            List<BagTagData> tags = ctx.emissionService.generateAllTagsForPassenger(fn, pid);
            StringBuilder sb = new StringBuilder();
            for (BagTagData t : tags) {
                sb.append(ctx.emissionService.generateBagTagText(t)).append("\n\n");
            }
            outputArea.setForeground(DcsTheme.TEXT_MAIN);
            outputArea.setText(sb.toString());

            // Barcode da primeira etiqueta
            if (!tags.isEmpty()) {
                barcodeLabel.setIcon(new ImageIcon(
                        generateBarcode(tags.get(0).licensePlate(), 320, 80)));
            }

        } catch (Exception ex) {
            showError(ex.getMessage());
        }
    }

    // ── Barcode generation ────────────────────────────────────────────

    private BufferedImage generateQR(String content, int w, int h) {
        try {
            BitMatrix matrix = new MultiFormatWriter()
                    .encode(content, BarcodeFormat.QR_CODE, w, h);
            return MatrixToImageWriter.toBufferedImage(matrix);
        } catch (Exception e) {
            BufferedImage img = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB);
            Graphics2D g = img.createGraphics();
            g.setColor(Color.WHITE); g.fillRect(0, 0, w, h);
            g.setColor(Color.RED);   g.drawString("QR Error", 10, h/2);
            g.dispose();
            return img;
        }
    }

    private BufferedImage generateBarcode(String content, int w, int h) {
        try {
            BitMatrix matrix = new MultiFormatWriter()
                    .encode(content, BarcodeFormat.CODE_128, w, h);
            return MatrixToImageWriter.toBufferedImage(matrix);
        } catch (Exception e) {
            BufferedImage img = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB);
            Graphics2D g = img.createGraphics();
            g.setColor(Color.WHITE); g.fillRect(0, 0, w, h);
            g.setColor(Color.RED);   g.drawString("Barcode Error", 10, h/2);
            g.dispose();
            return img;
        }
    }

    private void addRow(JPanel p, GridBagConstraints g, int row, String lbl, JComponent field) {
        g.gridy = row; g.gridx = 0; g.gridwidth = 1; g.weightx = 0;
        p.add(DcsTheme.fieldLabel(lbl), g);
        g.gridx = 1; g.weightx = 1; p.add(field, g);
    }

    private void showError(String msg) {
        outputArea.setForeground(DcsTheme.DANGER);
        outputArea.setText("ERRO: " + msg);
    }
}
