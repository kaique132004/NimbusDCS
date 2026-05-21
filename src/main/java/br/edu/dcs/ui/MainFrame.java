package br.edu.dcs.ui;

import br.edu.dcs.service.AppContext;
import br.edu.dcs.ui.panels.*;

import javax.swing.*;
import java.awt.*;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

public class MainFrame extends JFrame {
    private static final DateTimeFormatter CLOCK_FMT = DateTimeFormatter.ofPattern("dd/MM/yyyy  HH:mm:ss");
    private final AppContext ctx;
    private JButton themeBtn;

    public MainFrame(AppContext ctx) {
        this.ctx = ctx;
        setTitle("DCS — Departure Control System  |  Comercial Edition  |  ANAC · IATA Compliant");
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setSize(1520, 960);
        setMinimumSize(new Dimension(1200, 720));
        setLocationRelativeTo(null);

        getContentPane().setBackground(DcsTheme.BG_DARK);
        setLayout(new BorderLayout());

        add(buildTopBar(), BorderLayout.NORTH);

        JSplitPane centerSplit = new JSplitPane(JSplitPane.VERTICAL_SPLIT,
                buildTabs(), new LniataPanel(ctx));
        centerSplit.setResizeWeight(0.74);
        centerSplit.setDividerSize(5);
        centerSplit.setContinuousLayout(true);
        centerSplit.setBackground(DcsTheme.BG_DARK);
        add(centerSplit, BorderLayout.CENTER);

        add(buildStatusBar(), BorderLayout.SOUTH);

        ThemeManager.onChange(t -> {
            DcsTheme.applyTheme(t);
            ThemeManager.applyToAll(getContentPane());
            themeBtn.setText(t == ThemeManager.Theme.DARK ? "Light" : "Dark");
            SwingUtilities.updateComponentTreeUI(this);
            repaint();
        });

        // Encerra Kafka ao fechar a janela
        addWindowListener(new java.awt.event.WindowAdapter() {
            @Override public void windowClosing(java.awt.event.WindowEvent e) {
                ctx.kafkaProducer.shutdown();
            }
        });
    }

    private JPanel buildTopBar() {
        JPanel bar = new JPanel(new BorderLayout());
        bar.setBackground(DcsTheme.HEADER_BG);
        bar.setBorder(BorderFactory.createEmptyBorder(6, 14, 6, 14));

        JLabel logo = new JLabel("DCS  |  DEPARTURE CONTROL SYSTEM  |  Edição Comercial");
        logo.setFont(new Font("Segoe UI", Font.BOLD, 16));
        logo.setForeground(new Color(0x00A8E8));
        bar.add(logo, BorderLayout.WEST);

        JPanel right = new JPanel(new FlowLayout(FlowLayout.RIGHT, 12, 0));
        right.setBackground(DcsTheme.HEADER_BG);

        // Indicador Kafka
        JLabel kafkaStatus = new JLabel(ctx.kafkaProducer.isEnabled() ? "● Kafka: ON" : "○ Kafka: OFF");
        kafkaStatus.setFont(DcsTheme.FONT_SMALL);
        kafkaStatus.setForeground(ctx.kafkaProducer.isEnabled() ? DcsTheme.SUCCESS : DcsTheme.TEXT_DIM);
        right.add(kafkaStatus);

        JLabel dbStatus = new JLabel("● DB: In-Memory");
        dbStatus.setFont(DcsTheme.FONT_SMALL);
        dbStatus.setForeground(DcsTheme.WARNING);
        right.add(dbStatus);

        themeBtn = new JButton("Light");
        themeBtn.setFont(DcsTheme.FONT_SMALL);
        themeBtn.setBackground(DcsTheme.BG_PANEL);
        themeBtn.setForeground(DcsTheme.ACCENT2);
        themeBtn.setFocusPainted(false);
        themeBtn.setBorderPainted(false);
        themeBtn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        themeBtn.addActionListener(e -> ThemeManager.toggle());
        right.add(themeBtn);

        JLabel version = new JLabel("v3.0.0  |  RBAC 121 · Res.400 · Res.280 · IS-175 · IATA Res.753 · BSM/Kafka");
        version.setFont(DcsTheme.FONT_SMALL);
        version.setForeground(DcsTheme.TEXT_DIM);
        right.add(version);

        bar.add(right, BorderLayout.EAST);
        return bar;
    }

    private JTabbedPane buildTabs() {
        JTabbedPane tabs = new JTabbedPane();
        tabs.setBackground(DcsTheme.BG_DARK);
        tabs.setForeground(DcsTheme.TEXT_MAIN);
        tabs.setFont(DcsTheme.FONT_BOLD);

        tabs.addTab("  Monitor Voos  ",     new FlightMonitorPanel(ctx));
        tabs.addTab("  Check-in  ",         new CheckInPanel(ctx));
        tabs.addTab("  Embarque  ",         new BoardingPanel(ctx));
        tabs.addTab("  Bagagem  ",          new BaggagePanel(ctx));
        tabs.addTab("  Seat Map  ",         new SeatMapPanel(ctx));
        tabs.addTab("  UMNR  ",             new UmnrPanel(ctx));
        tabs.addTab("  BSM / Res.753  ",    new BsmPanel(ctx));
        tabs.addTab("  Conformidade ANAC  ",new CompliancePanel(ctx));
        tabs.addTab("  Peso & Balanc.  ",   new WeightBalancePanel(ctx));
        tabs.addTab("  Emissão BP/TAG  ",   new EmissionPanel(ctx));

        return tabs;
    }

    private JPanel buildStatusBar() {
        JPanel bar = new JPanel(new BorderLayout());
        bar.setBackground(new Color(0x0D1B2A));
        bar.setBorder(BorderFactory.createEmptyBorder(3, 12, 3, 12));

        String kafkaInfo = ctx.kafkaProducer.isEnabled()
                ? "KAFKA: ATIVO" : "KAFKA: desativado (kafka.enabled=false)";
        JLabel station = new JLabel(
                "ESTAÇÃO: WS001  |  AGENTE: OPERADOR  |  AEROPORTO: GRU  |  IATA Res.753  |  " + kafkaInfo);
        station.setFont(DcsTheme.FONT_SMALL);
        station.setForeground(DcsTheme.TEXT_DIM);
        bar.add(station, BorderLayout.WEST);

        JLabel clock = new JLabel(LocalDateTime.now().format(CLOCK_FMT));
        clock.setFont(DcsTheme.FONT_SMALL);
        clock.setForeground(DcsTheme.ACCENT2);
        bar.add(clock, BorderLayout.EAST);

        new Timer(1000, e -> clock.setText(LocalDateTime.now().format(CLOCK_FMT))).start();
        return bar;
    }
}
