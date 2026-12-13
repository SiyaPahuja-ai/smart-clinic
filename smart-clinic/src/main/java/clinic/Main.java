package clinic;

import clinic.exception.ClinicException;
import clinic.io.AppConfig;
import clinic.io.FileLogger;
import clinic.ui.LoginDialog;
import clinic.ui.MainFrame;
import clinic.ui.UiTheme;
import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;

/** Bootstrap: load config, init storage, wire services, start daemon threads, show the login window. */
public final class Main {
    private Main() {}
    public static void main(String[] args) {
        AppConfig cfg = new AppConfig(args.length > 0 ? args[0] : "config.properties");   // 1. config.properties
        FileLogger.get().info("Starting Smart Clinic Visit Tracker+");
        String laf = UiTheme.install();
        FileLogger.get().info("Look and feel: " + laf);
        AppContext ctx;
        try {
            ctx = AppContext.create(cfg);                                                  // 2-4. DB, services, queue rebuild
        } catch (ClinicException e) {
            FileLogger.get().error("Start-up failed", e);
            JOptionPane.showMessageDialog(null, "Cannot start: " + e.getMessage(), "Smart Clinic", JOptionPane.ERROR_MESSAGE);
            return;
        }
        ctx.startBackground();                                                             // 5. daemon threads
        Runtime.getRuntime().addShutdownHook(new Thread(ctx::shutdown, "shutdown-hook")); // 7. interrupt + join + flush
        SwingUtilities.invokeLater(() -> new LoginDialog(ctx, u -> new MainFrame(ctx, u).setVisible(true)).setVisible(true));   // 6.
    }
}
