package clinic.ui;

import clinic.AppContext;
import java.awt.*;
import java.util.List;
import javax.swing.*;

/** E3: live Thread.getState() table, simulation controls and log tail. */
public class MonitorPanel extends BasePanel {
    private final ListTableModel<String[]> model = new ListTableModel<>(new String[]{"Thread", "Type", "State", "Priority"},
        r -> r[0], r -> r[1], r -> r[2], r -> r[3]);
    private final JTable table = new JTable(model);
    private final JLabel stats = new JLabel(" ");
    private final JTextArea log = monoArea(10, 80);
    private final JSpinner producers = new JSpinner(new SpinnerNumberModel(2, 1, 8, 1));
    private final Timer timer;

    public MonitorPanel(AppContext ctx) {
        super(ctx);
        UiTheme.style(table);
        JButton start = UiTheme.primary("Start simulation", e -> { ctx.simulation.start((Integer) producers.getValue()); refresh(); });
        JButton stop = UiTheme.button("Stop simulation", e -> { stop(); });
        JPanel top = new JPanel(new BorderLayout());
        top.add(UiTheme.title("System Monitor"), BorderLayout.NORTH);
        top.add(UiTheme.flow(new JLabel("Arrival threads:"), producers, start, stop, stats), BorderLayout.CENTER);
        JScrollPane lp = new JScrollPane(log); lp.setBorder(BorderFactory.createTitledBorder("Log tail (logs/clinic.log)"));
        JSplitPane split = new JSplitPane(JSplitPane.VERTICAL_SPLIT, new JScrollPane(table), lp); split.setResizeWeight(0.5);
        add(top, BorderLayout.NORTH); add(split, BorderLayout.CENTER);
        timer = new Timer(1000, e -> refresh()); timer.start();
        refresh();
    }
    private void stop() {
        // join() can take a moment: keep it off the EDT
        background(() -> { ctx.simulation.stop(); return Boolean.TRUE; }, ok -> refresh());
    }
    @Override public void dispose() { timer.stop(); }
    @Override public void onShow() { refresh(); }

    private void refresh() {
        model.setRows(ctx.monitor.snapshot());
        var s = ctx.simulation;
        stats.setText(s.isRunning() ? "  RUNNING  arrived " + s.produced + "  checked-in " + s.checkedIn + "  served " + s.served + "  buffer " + s.bufferSize() + "/" + s.bufferCapacity()
                : "  stopped (last run: arrived " + s.produced + ", served " + s.served + ")");
        List<String> lines = clinic.io.FileLogger.get().tail(60);
        log.setText(String.join("\n", lines)); log.setCaretPosition(log.getDocument().getLength());
    }
}
