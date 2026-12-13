package clinic.ui;

import clinic.AppContext;
import clinic.exception.ClinicException;
import clinic.exception.ValidationException;
import clinic.io.FileLogger;
import java.awt.BorderLayout;
import java.awt.Component;
import java.util.concurrent.Callable;
import java.util.function.Consumer;
import javax.swing.*;

/** Common base: error handling in one place (the only place that decides what the user sees) and SwingWorker helper. */
public abstract class BasePanel extends JPanel {
    protected final AppContext ctx;
    @FunctionalInterface public interface Action { void run() throws Exception; }

    protected BasePanel(AppContext ctx) { this.ctx = ctx; setLayout(new BorderLayout(8, 8)); setBorder(BorderFactory.createEmptyBorder(12, 14, 12, 14)); }
    /** Called by MainFrame every time the screen becomes visible. */
    public void onShow() { }
    /** Called on logout: unregister listeners and stop timers. */
    public void dispose() { }

    protected void guard(Action a) { try { a.run(); } catch (Exception e) { report(this, e); } }

    public static void report(Component parent, Exception e) {
        if (e instanceof ValidationException) {
            JOptionPane.showMessageDialog(parent, e.getMessage(), "Please check your input", JOptionPane.WARNING_MESSAGE);
        } else if (e instanceof ClinicException) {
            FileLogger.get().error("UI error", e);
            JOptionPane.showMessageDialog(parent, e.getMessage(), "Cannot complete action", JOptionPane.ERROR_MESSAGE);
        } else {
            FileLogger.get().error("Unexpected error", e);
            JOptionPane.showMessageDialog(parent, "Unexpected error: " + e, "Error", JOptionPane.ERROR_MESSAGE);
        }
    }
    /** Long work off the EDT: doInBackground does the work, done() updates the UI. */
    protected <T> void background(Callable<T> work, Consumer<T> done) {
        new SwingWorker<T, Void>() {
            @Override protected T doInBackground() throws Exception { return work.call(); }
            @Override protected void done() {
                try { done.accept(get()); }
                catch (java.util.concurrent.ExecutionException ex) { report(BasePanel.this, ex.getCause() instanceof Exception ? (Exception) ex.getCause() : ex); }
                catch (InterruptedException ex) { Thread.currentThread().interrupt(); }
            }
        }.execute();
    }
    protected static JTextArea monoArea(int rows, int cols) {
        JTextArea t = new JTextArea(rows, cols); t.setFont(UiTheme.MONO); t.setEditable(false); return t;
    }
}
