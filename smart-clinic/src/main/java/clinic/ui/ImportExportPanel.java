package clinic.ui;

import clinic.AppContext;
import clinic.io.PatientCsvService;
import java.awt.*;
import java.io.File;
import java.time.LocalDate;
import javax.swing.*;

/** E4: CSV import/export, manual backup, rejects viewer. */
public class ImportExportPanel extends BasePanel {
    private final JTextArea rejects = monoArea(14, 70);
    private final JProgressBar progress = new JProgressBar();
    private final JLabel status = new JLabel(" ");
    private final DateField from = new DateField(LocalDate.now()), to = new DateField(LocalDate.now());

    public ImportExportPanel(AppContext ctx) {
        super(ctx);
        progress.setIndeterminate(false); progress.setPreferredSize(new Dimension(160, 16));
        JPanel top = new JPanel(new GridLayout(0, 1));
        top.add(UiTheme.title("Import / Export / Backup"));
        top.add(UiTheme.flow(UiTheme.primary("Import patients CSV...", e -> chooseImport()), UiTheme.button("Export patients CSV...", e -> chooseExport(false)),
                UiTheme.button("Backup now", e -> backup()), progress));
        top.add(UiTheme.flow(new JLabel("Appointments from"), from, new JLabel("to"), to, UiTheme.button("Export appointments CSV...", e -> chooseExport(true))));
        top.add(status);
        JScrollPane sp = new JScrollPane(rejects); sp.setBorder(BorderFactory.createTitledBorder("Rejected rows (row, original line, reason)"));
        add(top, BorderLayout.NORTH); add(sp, BorderLayout.CENTER);
    }
    private void busy(boolean b) { progress.setIndeterminate(b); }

    private void chooseImport() {
        JFileChooser fc = new JFileChooser(new File(".")); fc.setDialogTitle("Choose CSV (name,age,gender,phone,address)");
        if (fc.showOpenDialog(this) != JFileChooser.APPROVE_OPTION) return;
        File f = fc.getSelectedFile(); busy(true); rejects.setText("");
        new SwingWorker<PatientCsvService.ImportResult, Void>() {
            @Override protected PatientCsvService.ImportResult doInBackground() throws Exception { return ctx.csv.importPatients(f); }
            @Override protected void done() {
                busy(false);
                try {
                    PatientCsvService.ImportResult r = get();
                    status.setText("Imported " + r.imported + " patient(s), rejected " + r.rejects.size() + (r.rejects.isEmpty() ? "" : "  -> " + r.rejectsFile.getPath()));
                    rejects.setText(String.join("\n", r.rejects));
                } catch (Exception ex) { report(ImportExportPanel.this, ex.getCause() instanceof Exception ? (Exception) ex.getCause() : ex); }
            }
        }.execute();
    }
    private void chooseExport(boolean appointments) {
        JFileChooser fc = new JFileChooser(new File(".")); fc.setSelectedFile(new File(appointments ? "appointments.csv" : "patients_export.csv"));
        if (fc.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) return;
        File f = fc.getSelectedFile(); LocalDate a = from.getDate(), b = to.getDate(); busy(true);
        background(() -> appointments ? ctx.csv.exportAppointments(f, a, b) : ctx.csv.exportPatients(f), n -> { busy(false); status.setText("Exported " + n + " row(s) to " + f.getPath()); });
    }
    private void backup() {
        busy(true);
        background(ctx.backup::snapshot, f -> { busy(false); status.setText("Backup written: " + f.getPath()); });
    }
}
