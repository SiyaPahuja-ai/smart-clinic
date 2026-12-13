package clinic.ui;

import clinic.AppContext;
import clinic.controller.ConsultationController;
import clinic.exception.QueueEmptyException;
import clinic.model.Appointment;
import clinic.model.Doctor;
import clinic.service.QueueListener;
import java.awt.*;
import java.time.LocalDate;
import javax.swing.*;

/** C4: doctor screen. Shows the patient called by Call Next and records the outcome in one transaction. */
public class ConsultationPanel extends BasePanel implements QueueListener {
    private final ConsultationController ctl;
    private final JComboBox<Doctor> doctorBox;
    private final JTextArea summary = monoArea(8, 40);
    private final JTextField diagnosis = new JTextField(30), notes = new JTextField(30);
    private final JTextArea prescription = new JTextArea(5, 30);
    private final JCheckBox followUp = new JCheckBox("Follow-up on");
    private final DateField followDate = new DateField(LocalDate.now().plusDays(7));
    private final JLabel fee = new JLabel(" "), status = new JLabel(" ");
    private final JButton callNext, complete;
    private Appointment current;

    public ConsultationPanel(AppContext ctx) {
        super(ctx);
        ctl = new ConsultationController(ctx);
        doctorBox = DoctorChooser.create(ctx);
        callNext = UiTheme.button("Call Next", e -> guard(this::callNext));
        complete = UiTheme.primary("Complete Visit", e -> guard(this::complete));
        followDate.setEnabled(false);
        followUp.addActionListener(e -> followDate.setEnabled(followUp.isSelected()));

        JPanel form = new JPanel(new GridBagLayout());
        GridBagConstraints c = new GridBagConstraints(); c.insets = new Insets(4, 4, 4, 4); c.anchor = GridBagConstraints.NORTHWEST; c.fill = GridBagConstraints.HORIZONTAL;
        int r = 0;
        r = row(form, c, r, "Diagnosis *", diagnosis);
        r = row(form, c, r, "Prescription", new JScrollPane(prescription));
        r = row(form, c, r, "Notes", notes);
        r = row(form, c, r, "", UiTheme.flow(followUp, followDate));
        r = row(form, c, r, "Fee", fee);
        row(form, c, r, "", complete);

        JPanel top = new JPanel(new BorderLayout());
        top.add(UiTheme.title("Consultation"), BorderLayout.NORTH);
        top.add(UiTheme.flow(new JLabel("Doctor:"), doctorBox, callNext, status), BorderLayout.CENTER);
        JScrollPane sp = new JScrollPane(summary); sp.setBorder(BorderFactory.createTitledBorder("Current patient"));
        JPanel body = new JPanel(new GridLayout(1, 2, 12, 0)); body.add(sp); body.add(form);
        add(top, BorderLayout.NORTH); add(body, BorderLayout.CENTER);
        doctorBox.addActionListener(e -> refresh());
        ctx.queue.addListener(this);
        refresh();
    }
    private int row(JPanel p, GridBagConstraints c, int r, String label, JComponent comp) {
        c.gridx = 0; c.gridy = r; c.weightx = 0; p.add(new JLabel(label), c); c.gridx = 1; c.weightx = 1; p.add(comp, c); return r + 1;
    }
    @Override public void dispose() { ctx.queue.removeListener(this); }
    @Override public void onShow() { DoctorChooser.reload(ctx, doctorBox); refresh(); }
    @Override public void onQueueChanged(int doctorId) { SwingUtilities.invokeLater(this::refresh); }

    private int doctorId() { Doctor d = (Doctor) doctorBox.getSelectedItem(); return d == null ? -1 : d.getId(); }
    private void refresh() {
        int id = doctorId();
        Appointment now = id < 0 ? null : ctl.current(id);
        boolean changed = now != current; current = now;
        complete.setEnabled(current != null);                          // buttons disabled when precondition is false
        callNext.setEnabled(id >= 0 && current == null && ctl.waiting(id) > 0);
        status.setText(id < 0 ? "" : "   waiting: " + ctl.waiting(id));
        if (current == null) { if (changed) { summary.setText("No patient in consultation.\nPress Call Next."); fee.setText(" "); } return; }
        if (changed) guard(() -> { summary.setText(ctl.summary(current)); fee.setText(String.format("Rs %.2f (after policies)", ctl.feePreview(current))); });
    }
    private void callNext() throws Exception {
        try { ctl.callNext(doctorId()); } catch (QueueEmptyException e) { JOptionPane.showMessageDialog(this, "No patients waiting"); }
        refresh();
    }
    private void complete() throws Exception {
        if (current == null) return;
        String receipt = ctl.complete(current, diagnosis.getText(), prescription.getText(), notes.getText(),
                followUp.isSelected() ? followDate.getDate() : null);
        diagnosis.setText(""); prescription.setText(""); notes.setText(""); followUp.setSelected(false); followDate.setEnabled(false);
        JTextArea t = monoArea(8, 36); t.setText(receipt);
        JOptionPane.showMessageDialog(this, new JScrollPane(t), "Visit completed", JOptionPane.INFORMATION_MESSAGE);
        refresh();
    }
}
