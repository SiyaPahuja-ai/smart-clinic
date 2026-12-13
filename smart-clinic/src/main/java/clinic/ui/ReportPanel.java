package clinic.ui;

import clinic.AppContext;
import clinic.controller.ReportController;
import clinic.model.Role;
import clinic.service.DailyReport;
import java.awt.*;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.Map;
import javax.swing.*;

/** C5: daily report. Generation runs in a SwingWorker so the UI never freezes. */
public class ReportPanel extends BasePanel {
    private final ReportController ctl;
    private final DateField date = new DateField(LocalDate.now());
    private final JTextArea text = monoArea(20, 50);
    private final BarChartPanel perDoctor = new BarChartPanel("Patients per doctor"), histogram = new BarChartPanel("Waiting time (min)");
    private DailyReport last;

    public ReportPanel(AppContext ctx) {
        super(ctx);
        ctl = new ReportController(ctx);
        var u = ctx.session.user();
        boolean doctor = u != null && u.getRole() == Role.DOCTOR;
        boolean admin = u == null || u.getRole() == Role.ADMIN;
        JButton gen = UiTheme.primary("Generate", e -> generate()), txt = UiTheme.button("Export TXT", e -> export(false)), csv = UiTheme.button("Export CSV", e -> export(true));
        txt.setEnabled(admin || doctor || true); csv.setEnabled(admin);
        JPanel top = new JPanel(new BorderLayout());
        top.add(UiTheme.title(doctor ? "My stats" : "Reports  >  Daily summary"), BorderLayout.NORTH);
        top.add(UiTheme.flow(new JLabel("Date:"), date, gen, txt, csv), BorderLayout.CENTER);
        JPanel charts = new JPanel(new GridLayout(2, 1, 0, 8)); charts.add(perDoctor); charts.add(histogram); charts.setPreferredSize(new Dimension(360, 400));
        add(top, BorderLayout.NORTH); add(new JScrollPane(text), BorderLayout.CENTER); add(charts, BorderLayout.EAST);
        generate();
    }
    @Override public void onShow() { generate(); }

    private Integer doctorFilter() {
        var u = ctx.session.user();
        return u != null && u.getRole() == Role.DOCTOR ? u.getDoctorId() : null;
    }
    private void generate() {
        LocalDate d = date.getDate(); Integer f = doctorFilter();
        background(() -> ctl.build(d, f), r -> {
            last = r; text.setText(r.toText()); text.setCaretPosition(0);
            perDoctor.setData(new LinkedHashMap<String, Long>(r.perDoctor)); histogram.setData(new LinkedHashMap<String, Long>(r.waitHistogram));
        });
    }
    private void export(boolean csv) {
        if (last == null) return;
        DailyReport r = last;
        background(() -> csv ? ctl.exportCsv(r) : ctl.exportText(r), f -> JOptionPane.showMessageDialog(this, "Saved " + f.getPath()));
    }
}
