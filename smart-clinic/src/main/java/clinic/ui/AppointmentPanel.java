package clinic.ui;

import clinic.AppContext;
import clinic.controller.AppointmentController;
import clinic.controller.PatientController;
import clinic.exception.SlotUnavailableException;
import clinic.exception.ValidationException;
import clinic.model.*;
import clinic.service.SlotGrid;
import clinic.util.TimeUtil;
import java.awt.*;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import javax.swing.*;

/** C2: booking form + slot grid (rows = doctors, columns = slots) + appointment list for the chosen day. */
public class AppointmentPanel extends BasePanel {
    private final AppointmentController ctl;
    private final PatientController pctl;
    private final PatientPicker picker;
    private final JComboBox<Doctor> doctorBox = new JComboBox<>();
    private final DateField dateField = new DateField(LocalDate.now());
    private final JTextField reason = new JTextField(18);
    private final JRadioButton normal = new JRadioButton("Normal", true), senior = new JRadioButton("Senior"), emergency = new JRadioButton("Emergency");
    private final JLabel selectedLabel = new JLabel("No slot selected");
    private final JPanel gridHost = new JPanel(new BorderLayout());
    private final JTextArea preview = monoArea(5, 60);
    private final ListTableModel<Appointment> model;
    private final JTable table;
    private ButtonGroup slotGroup = new ButtonGroup();
    private Doctor slotDoctor; private LocalDateTime slotTime;
    private boolean loading;

    public AppointmentPanel(AppContext ctx) {
        super(ctx);
        ctl = new AppointmentController(ctx); pctl = new PatientController(ctx);
        picker = new PatientPicker(pctl);
        model = new ListTableModel<>(new String[]{"ID", "Time", "Patient", "Doctor", "Status", "Priority", "Token"},
            a -> a.getId(), a -> a.getSlotStart() == null ? "walk-in" : a.getSlotStart().toLocalTime().toString(),
            a -> ctl.patientName(a.getPatientId()), a -> ctl.doctorName(a.getDoctorId()), a -> a.getStatus().name(),
            a -> a.getPriority().name(), a -> ctx.frontDesk.tokenLabel(a));
        table = new JTable(model); UiTheme.style(table);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        ButtonGroup pg = new ButtonGroup(); pg.add(normal); pg.add(senior); pg.add(emergency);

        boolean canBook = ctx.session.user() == null || ctx.session.user().getRole().canBook();
        JButton book = UiTheme.primary("Book", e -> guard(this::book)), resched = UiTheme.button("Reschedule", e -> guard(this::reschedule)),
                cancel = UiTheme.button("Cancel appt", e -> guard(this::cancel)), noShow = UiTheme.button("Mark no-show", e -> guard(this::noShow));
        for (JButton b : new JButton[]{book, resched, cancel, noShow}) b.setEnabled(canBook);

        JPanel form = new JPanel(new GridBagLayout());
        GridBagConstraints c = new GridBagConstraints(); c.insets = new Insets(3, 4, 3, 4); c.anchor = GridBagConstraints.WEST;
        int r = 0;
        r = row(form, c, r, "Patient", picker); r = row(form, c, r, "Doctor", doctorBox); r = row(form, c, r, "Date", dateField);
        r = row(form, c, r, "Reason / notes", reason);
        r = row(form, c, r, "Priority", UiTheme.flow(normal, senior, emergency));
        r = row(form, c, r, "Selected slot", selectedLabel);
        row(form, c, r, "", UiTheme.flow(book, resched, cancel, noShow));

        JPanel top = new JPanel(new BorderLayout());
        top.add(UiTheme.title("Appointments  >  Schedule / Reschedule / Cancel"), BorderLayout.NORTH);
        top.add(form, BorderLayout.CENTER);

        JPanel centre = new JPanel(new BorderLayout(6, 6));
        gridHost.setBorder(BorderFactory.createTitledBorder("Slot grid  (green = free, red = booked, grey = unavailable, teal = selected)"));
        JScrollPane gridScroll = new JScrollPane(gridHost); gridScroll.setPreferredSize(new Dimension(800, 190));
        centre.add(gridScroll, BorderLayout.NORTH);
        JScrollPane tableScroll = new JScrollPane(table); tableScroll.setBorder(BorderFactory.createTitledBorder("Appointments on the selected date"));
        centre.add(tableScroll, BorderLayout.CENTER);
        JScrollPane pv = new JScrollPane(preview); pv.setBorder(BorderFactory.createTitledBorder("Booking slip preview"));
        centre.add(pv, BorderLayout.SOUTH);
        add(top, BorderLayout.NORTH); add(centre, BorderLayout.CENTER);

        dateField.onChange(this::refreshAll);
        doctorBox.addActionListener(e -> { if (!loading) { slotDoctor = null; slotTime = null; selectedLabel.setText("No slot selected"); } });
        reloadDoctors(); refreshAll();
    }
    private int row(JPanel p, GridBagConstraints c, int r, String label, JComponent comp) {
        c.gridx = 0; c.gridy = r; p.add(new JLabel(label), c); c.gridx = 1; p.add(comp, c); return r + 1;
    }
    @Override public void onShow() { picker.refresh(); reloadDoctors(); refreshAll(); }

    private void reloadDoctors() {
        loading = true;
        Doctor keep = (Doctor) doctorBox.getSelectedItem();
        doctorBox.setModel(new DefaultComboBoxModel<>(ctx.doctors.active().toArray(new Doctor[0])));
        if (keep != null) doctorBox.setSelectedItem(keep);
        loading = false;
    }
    private void refreshAll() { guard(() -> { rebuildGrid(); model.setRows(ctl.forDate(dateField.getDate())); }); }

    /** Rebuilds the JToggleButton grid from the SlotGrid (boolean[][]) for the chosen date. */
    private void rebuildGrid() throws Exception {
        LocalDate day = dateField.getDate();
        SlotGrid grid = ctl.grid(day);
        List<Doctor> rows = grid.rows();
        JPanel g = new JPanel(new GridLayout(Math.max(1, rows.size()), grid.cols() + 1, 2, 2));
        slotGroup = new ButtonGroup();
        for (Doctor d : rows) {
            TreeMap<LocalTime, Appointment> booked = ctl.daySchedule(d.getId(), day);   // sorted schedule used for tooltips
            JLabel name = new JLabel(d.getName()); name.setFont(UiTheme.BOLD); name.setPreferredSize(new Dimension(110, 26));
            g.add(name);
            for (int col = 0; col < grid.cols(); col++) {
                if (col >= d.slotCount()) { g.add(new JLabel()); continue; }
                LocalDateTime t = day.atTime(d.slotTime(col));
                JToggleButton b = new JToggleButton(d.slotTime(col).format(TimeUtil.TIME));
                b.setFont(UiTheme.BODY.deriveFont(11f)); b.setMargin(new Insets(1, 1, 1, 1)); b.setFocusPainted(false);
                int rowIdx = grid.rowOf(d.getId());
                Appointment bookedBy = booked.get(t.toLocalTime());
                if (!grid.isFree(rowIdx, col)) {
                    b.setEnabled(false); b.setBackground(UiTheme.RED);
                    b.setToolTipText(bookedBy == null ? "Booked" : "Booked: " + ctl.patientName(bookedBy.getPatientId()) + " (" + bookedBy.getStatus() + ")");
                } else if (!d.isActive() || t.isBefore(LocalDateTime.now())) {
                    b.setEnabled(false); b.setBackground(Color.LIGHT_GRAY);
                } else {
                    b.setBackground(UiTheme.GREEN);
                    b.addActionListener(e -> { slotDoctor = d; slotTime = t; selectedLabel.setText(d.getName() + " @ " + TimeUtil.dateTime(t));
                        loading = true; doctorBox.setSelectedItem(d); loading = false; });
                    if (d == slotDoctor && t.equals(slotTime)) b.setSelected(true);
                }
                slotGroup.add(b); g.add(b);
            }
        }
        gridHost.removeAll(); gridHost.add(g, BorderLayout.NORTH); gridHost.revalidate(); gridHost.repaint();
    }
    private Priority chosenPriority() { return emergency.isSelected() ? Priority.EMERGENCY : senior.isSelected() ? Priority.SENIOR : null; }

    private void book() throws Exception {
        Patient p = picker.getSelected();
        if (p == null) throw new ValidationException("patient", "select a patient");
        if (slotTime == null) throw new ValidationException("slot", "click a free slot in the grid first");
        try {
            Appointment a = ctl.book(p.getId(), slotDoctor.getId(), slotTime, chosenPriority(), reason.getText().trim());
            preview.setText(ctl.bookingSlip(a));
            slotTime = null; slotDoctor = null; selectedLabel.setText("No slot selected");
        } catch (SlotUnavailableException e) {
            JOptionPane.showMessageDialog(this, e.getMessage(), "Slot taken", JOptionPane.WARNING_MESSAGE);
        }
        refreshAll();
    }
    private Appointment selectedAppt() throws ValidationException {
        Appointment a = model.getRow(table.getSelectedRow());
        if (a == null) throw new ValidationException("appointment", "select a row in the table first");
        return a;
    }
    private void reschedule() throws Exception {
        Appointment a = selectedAppt();
        if (slotTime == null) throw new ValidationException("slot", "click the NEW free slot in the grid");
        if (slotDoctor.getId() != a.getDoctorId()) throw new ValidationException("doctor", "rescheduling keeps the same doctor");
        try { ctl.reschedule(a.getId(), slotTime); preview.setText("Rescheduled to " + TimeUtil.dateTime(slotTime)); slotTime = null; selectedLabel.setText("No slot selected"); }
        catch (SlotUnavailableException e) { JOptionPane.showMessageDialog(this, e.getMessage(), "Slot taken", JOptionPane.WARNING_MESSAGE); }
        refreshAll();
    }
    private void cancel() throws Exception {
        Appointment a = selectedAppt();
        if (JOptionPane.showConfirmDialog(this, "Cancel the appointment of " + ctl.patientName(a.getPatientId()) + "?", "Confirm", JOptionPane.YES_NO_OPTION) == JOptionPane.YES_OPTION) {
            ctl.cancel(a.getId()); refreshAll();
        }
    }
    private void noShow() throws Exception { ctl.noShow(selectedAppt().getId()); refreshAll(); }
}
