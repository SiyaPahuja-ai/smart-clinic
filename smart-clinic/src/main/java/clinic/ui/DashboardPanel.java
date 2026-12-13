package clinic.ui;

import clinic.AppContext;
import clinic.model.Role;
import clinic.service.DailyReport;
import clinic.service.QueueListener;
import java.awt.*;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import javax.swing.*;

/** E9: KPI cards + charts. Refreshes on queue events (coalesced) and every 30 s. */
public class DashboardPanel extends BasePanel implements QueueListener {
    private final JLabel total = new JLabel("-"), waiting = new JLabel("-"), avg = new JLabel("-"), done = new JLabel("-");
    private final BarChartPanel perDoctor = new BarChartPanel("Patients per doctor (completed)"), hist = new BarChartPanel("Waiting-time buckets (min)");
    private final DefaultListModel<String> notes = new DefaultListModel<>();
    private final Timer coalesce, poll;

    public DashboardPanel(AppContext ctx) {
        super(ctx);
        JPanel kpis = new JPanel(new GridLayout(1, 4, 10, 0));
        kpis.add(UiTheme.kpiCard("Today total", total)); kpis.add(UiTheme.kpiCard("Waiting now", waiting));
        kpis.add(UiTheme.kpiCard("Avg wait", avg)); kpis.add(UiTheme.kpiCard("Completed", done));
        JPanel charts = new JPanel(new GridLayout(1, 2, 10, 0)); charts.add(perDoctor); charts.add(hist);
        JList<String> nl = new JList<>(notes); JScrollPane ns = new JScrollPane(nl); ns.setBorder(BorderFactory.createTitledBorder("Notifications (reminders, aging, alerts)"));
        ns.setPreferredSize(new Dimension(100, 170));
        JPanel centre = new JPanel(new BorderLayout(0, 10)); centre.add(charts, BorderLayout.CENTER); centre.add(ns, BorderLayout.SOUTH);
        JPanel top = new JPanel(new BorderLayout(0, 10)); top.add(UiTheme.title("Dashboard"), BorderLayout.NORTH); top.add(kpis, BorderLayout.CENTER);
        add(top, BorderLayout.NORTH); add(centre, BorderLayout.CENTER);

        coalesce = new Timer(300, e -> reload()); coalesce.setRepeats(false);
        poll = new Timer(30_000, e -> reload()); poll.start();
        ctx.queue.addListener(this);
        ctx.notifications.addListener(() -> SwingUtilities.invokeLater(this::showNotes));
        reload(); showNotes();
    }
    @Override public void dispose() { ctx.queue.removeListener(this); poll.stop(); coalesce.stop(); }
    @Override public void onShow() { reload(); showNotes(); }
    /** Many queue events in a burst (simulation) collapse into one refresh. */
    @Override public void onQueueChanged(int doctorId) { SwingUtilities.invokeLater(coalesce::restart); }

    private void showNotes() { notes.clear(); ctx.notifications.recent().forEach(notes::addElement); }
    private void reload() {
        var u = ctx.session.user();
        Integer filter = u != null && u.getRole() == Role.DOCTOR ? u.getDoctorId() : null;
        background(() -> ctx.reports.build(LocalDate.now(), filter), (DailyReport r) -> {
            long active = r.status.entrySet().stream().filter(e -> e.getKey() != clinic.model.AppointmentStatus.CANCELLED).mapToLong(java.util.Map.Entry::getValue).sum();
            total.setText(String.valueOf(active));
            waiting.setText(String.valueOf(filter == null ? ctx.queue.totalWaiting() : ctx.queue.waitingCount(filter)));
            avg.setText(String.format("%.0f min", r.avgWait));
            done.setText(String.valueOf(r.seen));
            perDoctor.setData(new LinkedHashMap<String, Long>(r.perDoctor)); hist.setData(new LinkedHashMap<String, Long>(r.waitHistogram));
        });
    }
}
