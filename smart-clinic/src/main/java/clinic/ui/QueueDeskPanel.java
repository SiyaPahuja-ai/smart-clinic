package clinic.ui;

import clinic.AppContext;
import clinic.controller.PatientController;
import clinic.controller.QueueController;
import clinic.controller.QueueController.Row;
import clinic.exception.QueueEmptyException;
import clinic.exception.ValidationException;
import clinic.model.*;
import clinic.service.QueueListener;
import clinic.util.TimeUtil;
import java.awt.*;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Predicate;
import java.util.stream.Collectors;
import javax.swing.*;
import javax.swing.table.DefaultTableCellRenderer;

/** C3 + E2: the main working screen. Implements QueueListener (Observer) and refreshes on the EDT. */
public class QueueDeskPanel extends BasePanel implements QueueListener {
    private final QueueController ctl; private final PatientController pctl;
    private final JComboBox<Doctor> doctorBox;
    private final JComboBox<String> filterBox = new JComboBox<>(new String[]{"All", "Waiting only", "Emergencies only"});
    private final ListTableModel<Row> model;
    private final JTable table;
    private final JLabel nowServing = new JLabel("-"), servingSub = new JLabel(" "), estimate = new JLabel(" ");
    private final Consumer<String> navigate;
    private final Timer ticker;

    public QueueDeskPanel(AppContext ctx, Consumer<String> navigate) {
        super(ctx);
        this.navigate = navigate;
        ctl = new QueueController(ctx); pctl = new PatientController(ctx);
        doctorBox = DoctorChooser.create(ctx);
        model = new ListTableModel<>(new String[]{"Token", "Patient", "Priority", "Status", "Waited"},
            r -> r.token(), r -> r.patient(),
            r -> r.appt().getPriority() + (r.appt().getPromotions() > 0 ? "  \u2191" : ""),     // arrow = promoted by aging
            r -> r.serving() ? "IN_CONSULT" : r.appt().getStatus().name(),
            r -> r.serving() ? "--" : String.format("%02dm", minutesWaiting(r.appt())));
        table = new JTable(model); UiTheme.style(table);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.setDefaultRenderer(Object.class, new PriorityRowRenderer());

        boolean doctorRole = ctx.session.user() != null && ctx.session.user().getRole() == Role.DOCTOR;
        JButton call = UiTheme.primary("Call Next (Alt+C)", e -> guard(this::callNext));
        JButton complete = UiTheme.button("Complete Visit", e -> navigate.accept("consultation"));
        JButton skip = UiTheme.button("Skip / No-show", e -> guard(this::skip));
        JButton checkIn = UiTheme.button("Check in appointment", e -> guard(() -> checkIn()));
        JButton walk = UiTheme.button("+ Walk-in", e -> guard(() -> walkIn(false)));
        JButton emerg = UiTheme.button("+ Emergency Walk-in", e -> guard(() -> walkIn(true)));
        emerg.setForeground(new Color(0xB00020));
        complete.setEnabled(ctx.session.user() == null || ctx.session.user().getRole() != Role.RECEPTIONIST);
        if (doctorRole) { skip.setEnabled(false); checkIn.setEnabled(false); walk.setEnabled(false); emerg.setEnabled(false); }

        JPanel head = new JPanel(new BorderLayout());
        head.add(UiTheme.title("Queue Desk"), BorderLayout.NORTH);
        head.add(UiTheme.flow(new JLabel("Doctor:"), doctorBox, new JLabel("Show:"), filterBox, estimate), BorderLayout.CENTER);
        JPanel card = new JPanel(new GridLayout(3, 1)); card.setBackground(Color.WHITE);
        card.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(UiTheme.BORDER), BorderFactory.createEmptyBorder(10, 16, 10, 16)));
        JLabel cap = new JLabel("NOW SERVING"); cap.setForeground(Color.GRAY);
        nowServing.setFont(UiTheme.KPI); nowServing.setForeground(UiTheme.NAVY);
        card.add(cap); card.add(nowServing); card.add(servingSub); card.setPreferredSize(new Dimension(230, 100));
        JPanel buttons = new JPanel(new GridLayout(0, 1, 0, 6));
        for (JButton b : new JButton[]{call, complete, skip, checkIn, walk, emerg}) buttons.add(b);
        JPanel side = new JPanel(new BorderLayout(0, 10)); side.add(card, BorderLayout.NORTH); side.add(buttons, BorderLayout.CENTER);
        add(head, BorderLayout.NORTH); add(new JScrollPane(table), BorderLayout.CENTER); add(side, BorderLayout.EAST);

        getInputMap(WHEN_IN_FOCUSED_WINDOW).put(KeyStroke.getKeyStroke(java.awt.event.KeyEvent.VK_C, java.awt.event.InputEvent.ALT_DOWN_MASK), "next");
        getActionMap().put("next", new AbstractAction() { public void actionPerformed(java.awt.event.ActionEvent e) { if (call.isEnabled() && isShowing()) guard(QueueDeskPanel.this::callNext); } });

        doctorBox.addActionListener(e -> refresh());
        filterBox.addActionListener(e -> refresh());
        ctl.addListener(this);                                   // Observer registration
        ticker = new Timer(15_000, e -> refresh()); ticker.start();   // keeps "Waited" columns moving
        refresh();
    }
    @Override public void dispose() { ctl.removeListener(this); ticker.stop(); }
    @Override public void onShow() { DoctorChooser.reload(ctx, doctorBox); refresh(); }
    @Override public void onQueueChanged(int doctorId) { SwingUtilities.invokeLater(this::refresh); }

    private int doctorId() { Doctor d = (Doctor) doctorBox.getSelectedItem(); return d == null ? -1 : d.getId(); }
    private static long minutesWaiting(Appointment a) {
        return a.getCheckInTime() == null ? 0 : Duration.between(a.getCheckInTime(), LocalDateTime.now()).toMinutes();
    }
    private void refresh() {
        int id = doctorId();
        if (id < 0) { model.setRows(List.of()); return; }
        Predicate<Row> keep = switch (filterBox.getSelectedIndex()) {            // lambda predicates = quick filters
            case 1 -> r -> !r.serving();
            case 2 -> r -> r.appt().getPriority() == Priority.EMERGENCY;
            default -> r -> true;
        };
        List<Row> rows = ctl.rows(id).stream().filter(keep).collect(Collectors.toList());
        int sel = table.getSelectedRow(); Integer selId = sel >= 0 && model.getRow(sel) != null ? model.getRow(sel).appt().getId() : null;
        model.setRows(rows);
        if (selId != null) for (int i = 0; i < rows.size(); i++) if (rows.get(i).appt().getId() == selId) table.setRowSelectionInterval(i, i);
        Appointment s = ctx.queue.servingFor(id);
        nowServing.setText(s == null ? "-" : ctx.frontDesk.tokenLabel(s));
        servingSub.setText(s == null ? "no patient in room" : ctl.patientName(s.getPatientId()) + " - " + minutesWaiting0(s) + " min in room");
        estimate.setText("   Waiting: " + ctx.queue.waitingCount(id) + "   Est. wait for a newcomer: " + ctl.estimate(id) + " min");
    }
    private long minutesWaiting0(Appointment s) { return s.getStartTime() == null ? 0 : Duration.between(s.getStartTime(), LocalDateTime.now()).toMinutes(); }

    private void callNext() throws Exception {
        try { Appointment a = ctl.callNext(doctorId()); servingSub.setText("called " + ctl.patientName(a.getPatientId())); }
        catch (QueueEmptyException e) { JOptionPane.showMessageDialog(this, "No patients waiting", "Queue", JOptionPane.INFORMATION_MESSAGE); }
    }
    private void skip() throws Exception {
        Row r = model.getRow(table.getSelectedRow());
        if (r == null || r.serving()) throw new ValidationException("selection", "select a WAITING patient in the table to skip");
        if (JOptionPane.showConfirmDialog(this, "Mark " + r.patient() + " as NO_SHOW?", "Skip", JOptionPane.YES_NO_OPTION) == JOptionPane.YES_OPTION) ctl.skip(r.appt().getId());
    }
    private void checkIn() throws Exception {
        List<Appointment> list = ctl.scheduledToday(doctorId());
        if (list.isEmpty()) { JOptionPane.showMessageDialog(this, "No scheduled appointments left today for this doctor."); return; }
        DefaultListModel<Appointment> lm = new DefaultListModel<>(); list.forEach(lm::addElement);
        JList<Appointment> jl = new JList<>(lm); jl.setSelectedIndex(0);
        jl.setCellRenderer(new DefaultListCellRenderer() {
            @Override public Component getListCellRendererComponent(JList<?> l, Object v, int i, boolean s, boolean f) {
                Appointment a = (Appointment) v;
                return super.getListCellRendererComponent(l, TimeUtil.time(a.getSlotStart()) + "  " + ctl.patientName(a.getPatientId()), i, s, f);
            }
        });
        JCheckBox em = new JCheckBox("Emergency");
        JPanel p = new JPanel(new BorderLayout(4, 4)); p.add(new JScrollPane(jl), BorderLayout.CENTER); p.add(em, BorderLayout.SOUTH);
        p.setPreferredSize(new Dimension(300, 200));
        if (JOptionPane.showConfirmDialog(this, p, "Check in appointment", JOptionPane.OK_CANCEL_OPTION) != JOptionPane.OK_OPTION || jl.getSelectedValue() == null) return;
        showSlip(ctl.checkIn(jl.getSelectedValue().getId(), em.isSelected()));
    }
    private void walkIn(boolean emergency) throws Exception {
        PatientPicker picker = new PatientPicker(pctl);
        JPanel p = new JPanel(new BorderLayout()); p.add(picker, BorderLayout.CENTER);
        if (JOptionPane.showConfirmDialog(this, p, emergency ? "Emergency walk-in" : "Walk-in", JOptionPane.OK_CANCEL_OPTION) != JOptionPane.OK_OPTION) return;
        Patient pt = picker.getSelected();
        if (pt == null) throw new ValidationException("patient", "select a patient (register new patients on the Patients screen)");
        showSlip(ctl.walkIn(pt.getId(), doctorId(), emergency));
    }
    private void showSlip(Appointment a) {
        JTextArea t = monoArea(11, 36); t.setText(ctl.slip(a));
        JOptionPane.showMessageDialog(this, new JScrollPane(t), "Token slip", JOptionPane.PLAIN_MESSAGE);
    }

    /** Red row = EMERGENCY, amber = waited over the aging limit, green = in consultation. */
    private final class PriorityRowRenderer extends DefaultTableCellRenderer {
        @Override public Component getTableCellRendererComponent(JTable t, Object v, boolean sel, boolean foc, int r, int c) {
            Component comp = super.getTableCellRendererComponent(t, v, sel, foc, r, c);
            Row row = model.getRow(t.convertRowIndexToModel(r));
            if (!sel && row != null) {
                Color bg = Color.WHITE;
                if (row.serving()) bg = UiTheme.GREEN;
                else if (row.appt().getPriority() == Priority.EMERGENCY) bg = UiTheme.RED;
                else if (minutesWaiting(row.appt()) >= ctl.agingMinutes()) bg = UiTheme.AMBER;
                comp.setBackground(bg); comp.setForeground(Color.BLACK);
            }
            return comp;
        }
    }
}
