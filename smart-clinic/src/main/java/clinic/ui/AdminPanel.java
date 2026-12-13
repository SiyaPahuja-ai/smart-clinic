package clinic.ui;

import clinic.AppContext;
import clinic.exception.ClinicException;
import clinic.exception.ValidationException;
import clinic.model.*;
import clinic.service.BillingService;
import java.awt.*;
import java.time.LocalTime;
import java.util.Arrays;
import javax.swing.*;

/** E1 + E5 + E6: doctor management, user accounts and fee-policy switches. */
public class AdminPanel extends BasePanel {
    private final ListTableModel<Doctor> docModel = new ListTableModel<>(
        new String[]{"ID", "Name", "Code", "Specialisation", "Fee", "Shift", "Slot", "Active"},
        d -> d.getId(), Doctor::getName, Doctor::getCode, Doctor::getSpecialization, d -> String.format("%.2f", d.getFee()),
        d -> d.getShiftStart() + "-" + d.getShiftEnd(), d -> d.getSlotMinutes() + " min", d -> d.isActive() ? "yes" : "ON LEAVE");
    private final JTable docTable = new JTable(docModel);
    private final ListTableModel<User> userModel = new ListTableModel<>(new String[]{"ID", "Username", "Role", "Doctor", "Must change pw"},
        u -> u.getId(), User::getUsername, u -> u.getRole().name(), u -> u.getDoctorId() == null ? "-" : String.valueOf(u.getDoctorId()), u -> u.isMustChange() ? "yes" : "");
    private final JTable userTable = new JTable(userModel);

    public AdminPanel(AppContext ctx) {
        super(ctx);
        UiTheme.style(docTable); UiTheme.style(userTable);
        JTabbedPane tabs = new JTabbedPane();
        tabs.add("Doctors", doctorsTab()); tabs.add("Users", usersTab()); tabs.add("Fee policies", policiesTab());
        add(UiTheme.title("Administration"), BorderLayout.NORTH); add(tabs, BorderLayout.CENTER);
        reload();
    }
    @Override public void onShow() { reload(); }
    private void reload() {
        docModel.setRows(ctx.doctors.all());
        guard(() -> userModel.setRows(ctx.auth.list()));
    }
    private JPanel doctorsTab() {
        JPanel p = new JPanel(new BorderLayout(6, 6));
        p.add(UiTheme.flow(UiTheme.primary("+ Add doctor", e -> editDoctor(null)), UiTheme.button("Edit", e -> editDoctor(docModel.getRow(docTable.getSelectedRow()))),
            UiTheme.button("Toggle leave / active", e -> guard(() -> {
                Doctor d = docModel.getRow(docTable.getSelectedRow());
                if (d == null) throw new ValidationException("doctor", "select a doctor");
                ctx.doctors.setActive(d.getId(), !d.isActive()); reload();
            }))), BorderLayout.NORTH);
        p.add(new JScrollPane(docTable), BorderLayout.CENTER);
        p.add(new JLabel("  Doctors with history are deactivated, never deleted."), BorderLayout.SOUTH);
        return p;
    }
    private void editDoctor(Doctor existing) {
        JTextField name = new JTextField(existing == null ? "Dr. " : existing.getName(), 16), code = new JTextField(existing == null ? "" : existing.getCode(), 6),
            fee = new JTextField(existing == null ? "300" : String.valueOf(existing.getFee()), 8);
        JComboBox<String> spec = new JComboBox<>(ctx.doctors.specializations().toArray(new String[0])); spec.setEditable(true);
        spec.setSelectedItem(existing == null ? "General Medicine" : existing.getSpecialization());
        TimeField start = new TimeField(existing == null ? LocalTime.of(9, 0) : existing.getShiftStart()), end = new TimeField(existing == null ? LocalTime.of(17, 0) : existing.getShiftEnd());
        JSpinner slot = new JSpinner(new SpinnerNumberModel(existing == null ? 15 : existing.getSlotMinutes(), 5, 120, 5));
        JPanel f = new JPanel(new GridLayout(0, 2, 6, 6));
        f.add(new JLabel("Name")); f.add(name); f.add(new JLabel("Code (2-5 capitals)")); f.add(code); f.add(new JLabel("Specialisation")); f.add(spec);
        f.add(new JLabel("Fee (Rs)")); f.add(fee); f.add(new JLabel("Shift start")); f.add(start); f.add(new JLabel("Shift end")); f.add(end); f.add(new JLabel("Slot minutes")); f.add(slot);
        if (JOptionPane.showConfirmDialog(this, f, existing == null ? "Add doctor" : "Edit doctor", JOptionPane.OK_CANCEL_OPTION) != JOptionPane.OK_OPTION) return;
        guard(() -> {
            double fv; try { fv = Double.parseDouble(fee.getText().trim()); } catch (NumberFormatException e) { throw new ValidationException("fee", "must be a number"); }
            if (existing == null) {
                ctx.doctors.add(new Doctor(0, name.getText().trim(), code.getText().trim().toUpperCase(), String.valueOf(spec.getSelectedItem()).trim(), fv,
                    start.getTime(), end.getTime(), (Integer) slot.getValue()));
            } else {
                existing.setName(name.getText().trim()); existing.setCode(code.getText().trim().toUpperCase()); existing.setSpecialization(String.valueOf(spec.getSelectedItem()).trim());
                existing.setFee(fv); existing.setShiftStart(start.getTime()); existing.setShiftEnd(end.getTime()); existing.setSlotMinutes((Integer) slot.getValue());
                ctx.doctors.update(existing);
            }
            ctx.scheduler.invalidate(); reload();
        });
    }
    private JPanel usersTab() {
        JPanel p = new JPanel(new BorderLayout(6, 6));
        p.add(UiTheme.flow(UiTheme.primary("+ Create user", e -> createUser())), BorderLayout.NORTH);
        p.add(new JScrollPane(userTable), BorderLayout.CENTER);
        return p;
    }
    private void createUser() {
        JTextField user = new JTextField(14); JPasswordField pw = new JPasswordField(14);
        JComboBox<Role> role = new JComboBox<>(Role.values());
        JComboBox<Doctor> doc = new JComboBox<>(ctx.doctors.all().toArray(new Doctor[0]));
        JPanel f = new JPanel(new GridLayout(0, 2, 6, 6));
        f.add(new JLabel("Username")); f.add(user); f.add(new JLabel("Password (min 6)")); f.add(pw); f.add(new JLabel("Role")); f.add(role); f.add(new JLabel("Doctor (for DOCTOR role)")); f.add(doc);
        if (JOptionPane.showConfirmDialog(this, f, "Create user", JOptionPane.OK_CANCEL_OPTION) != JOptionPane.OK_OPTION) { Arrays.fill(pw.getPassword(), '\0'); return; }
        guard(() -> {
            Doctor d = (Doctor) doc.getSelectedItem();
            ctx.auth.createUser(user.getText(), pw.getPassword(), (Role) role.getSelectedItem(), d == null ? null : d.getId(), false);
            ctx.audit.log("USER_CREATE", "user", 0); reload();
        });
    }
    private JPanel policiesTab() {
        JPanel p = new JPanel(); p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS)); p.setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));
        p.add(new JLabel("Policies are applied in this order (order matters):")); p.add(Box.createVerticalStrut(8));
        int i = 1;
        for (BillingService.NamedPolicy np : ctx.billing.policies()) {
            JCheckBox cb = new JCheckBox(i++ + ".  " + np.name, np.enabled);
            cb.addActionListener(e -> ctx.billing.setEnabled(np.name, cb.isSelected()));
            p.add(cb);
        }
        return p;
    }
}
