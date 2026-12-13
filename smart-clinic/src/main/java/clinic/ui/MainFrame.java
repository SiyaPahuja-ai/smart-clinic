package clinic.ui;

import clinic.AppContext;
import clinic.model.Role;
import clinic.model.User;
import clinic.util.TimeUtil;
import java.awt.*;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.util.LinkedHashMap;
import java.util.Map;
import javax.swing.*;

/** Shell: header, role-based sidebar (Map + lambdas), CardLayout content, status bar with live thread states. */
public class MainFrame extends JFrame {
    private final AppContext ctx;
    private final CardLayout cards = new CardLayout();
    private final JPanel content = new JPanel(cards);
    private final Map<String, BasePanel> panels = new LinkedHashMap<>();
    private final JLabel status = new JLabel(" ");
    private final Timer statusTimer;

    public MainFrame(AppContext ctx, User user) {
        super("Smart Clinic Visit Tracker+");
        this.ctx = ctx;
        setDefaultCloseOperation(DO_NOTHING_ON_CLOSE);
        setSize(1240, 780); setMinimumSize(new Dimension(1000, 640)); setLocationRelativeTo(null);

        Role role = user.getRole();
        for (String key : role.allowedScreens().keySet()) {
            BasePanel p = create(key);
            panels.put(key, p); content.add(p, key);
        }
        JPanel header = new JPanel(new BorderLayout()); header.setBackground(UiTheme.NAVY);
        header.setBorder(BorderFactory.createEmptyBorder(8, 14, 8, 14));
        JLabel t = new JLabel("Smart Clinic Visit Tracker+   -   Reception Desk"); t.setForeground(Color.WHITE); t.setFont(new Font("SansSerif", Font.BOLD, 16));
        JLabel who = new JLabel("logged in: " + user.getUsername() + " (" + role + ")   "); who.setForeground(Color.WHITE);
        JButton logout = UiTheme.button("Logout", e -> logout());
        JPanel right = new JPanel(new FlowLayout(FlowLayout.RIGHT, 4, 0)); right.setOpaque(false); right.add(who); right.add(logout);
        header.add(t, BorderLayout.WEST); header.add(right, BorderLayout.EAST);

        JPanel side = new JPanel(new GridLayout(0, 1, 0, 6)); side.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        role.allowedScreens().forEach((key, label) -> {                      // Map<String,String> + lambda
            JButton b = new JButton(label); b.setHorizontalAlignment(SwingConstants.LEFT);
            b.addActionListener(e -> show(key)); side.add(b);
        });
        JPanel west = new JPanel(new BorderLayout()); west.add(side, BorderLayout.NORTH); west.setBackground(UiTheme.LIGHT); side.setBackground(UiTheme.LIGHT);

        status.setBorder(BorderFactory.createEmptyBorder(4, 12, 4, 12));
        setLayout(new BorderLayout());
        add(header, BorderLayout.NORTH); add(west, BorderLayout.WEST); add(content, BorderLayout.CENTER); add(status, BorderLayout.SOUTH);

        addWindowListener(new WindowAdapter() { @Override public void windowClosing(WindowEvent e) { exit(); } });
        statusTimer = new Timer(2000, e -> updateStatus()); statusTimer.start(); updateStatus();
        show("dashboard");
    }
    private BasePanel create(String key) {
        switch (key) {
            case "dashboard": return new DashboardPanel(ctx);
            case "patients": return new PatientPanel(ctx);
            case "appointments": return new AppointmentPanel(ctx);
            case "queue": return new QueueDeskPanel(ctx, this::show);
            case "consultation": return new ConsultationPanel(ctx);
            case "history": return new HistoryPanel(ctx);
            case "reports": return new ReportPanel(ctx);
            case "importexport": return new ImportExportPanel(ctx);
            case "monitor": return new MonitorPanel(ctx);
            default: return new AdminPanel(ctx);
        }
    }
    public void show(String key) {
        BasePanel p = panels.get(key);
        if (p == null) return;
        cards.show(content, key); p.onShow();
    }
    private void updateStatus() {
        var m = ctx.monitor;
        status.setText("Threads: reminder " + m.stateOf("reminder") + "  |  autosave " + m.stateOf("autosave")
            + "  |  Storage: " + ctx.storageDescription + "  |  Last backup: " + (ctx.backup.lastBackup() == null ? "-" : ctx.backup.lastBackup().format(TimeUtil.TIME))
            + (ctx.simulation.isRunning() ? "  |  SIMULATION RUNNING" : ""));
    }
    private void releasePanels() { statusTimer.stop(); panels.values().forEach(BasePanel::dispose); }
    private void logout() {
        ctx.audit.log("LOGOUT", "user", 0);
        releasePanels(); dispose(); ctx.session.set(null);
        new LoginDialog(ctx, u -> new MainFrame(ctx, u).setVisible(true)).setVisible(true);
    }
    private void exit() {
        releasePanels();
        new Thread(() -> { ctx.shutdown(); System.exit(0); }, "shutdown").start();   // join workers off the EDT
        dispose();
    }
}
