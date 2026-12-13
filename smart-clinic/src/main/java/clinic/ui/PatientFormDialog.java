package clinic.ui;

import clinic.controller.PatientController;
import clinic.exception.ClinicException;
import clinic.exception.ValidationException;
import clinic.model.Gender;
import clinic.model.Patient;
import clinic.service.PatientForm;
import java.awt.*;
import java.util.HashMap;
import java.util.Map;
import javax.swing.*;

/** Create / edit dialog. A ValidationException highlights the offending field and keeps the dialog open. */
public class PatientFormDialog extends JDialog {
    private final JTextField name = new JTextField(22), age = new JTextField(5), phone = new JTextField(12), address = new JTextField(22);
    private final JComboBox<Gender> gender = new JComboBox<>(Gender.values());
    private final JComboBox<String> blood = new JComboBox<>(new String[]{"", "A+", "A-", "B+", "B-", "AB+", "AB-", "O+", "O-"});
    private final Map<String, JComponent> fields = new HashMap<>();
    private final JLabel message = new JLabel(" ");
    private Patient saved;

    public PatientFormDialog(Window owner, PatientController ctl, Patient existing) {
        super(owner, existing == null ? "New patient" : "Edit patient", ModalityType.APPLICATION_MODAL);
        fields.put("name", name); fields.put("age", age); fields.put("phone", phone); fields.put("bloodGroup", blood);
        if (existing != null) {
            name.setText(existing.getName()); age.setText(String.valueOf(existing.getAge())); phone.setText(existing.getPhone());
            address.setText(existing.getAddress()); gender.setSelectedItem(existing.getGender()); blood.setSelectedItem(existing.getBloodGroup());
        }
        JPanel form = new JPanel(new GridBagLayout());
        form.setBorder(BorderFactory.createEmptyBorder(14, 14, 6, 14));
        GridBagConstraints c = new GridBagConstraints(); c.insets = new Insets(4, 4, 4, 4); c.anchor = GridBagConstraints.WEST;
        String[] labels = {"Name", "Age", "Gender", "Phone", "Address", "Blood group"};
        JComponent[] comps = {name, age, gender, phone, address, blood};
        for (int i = 0; i < labels.length; i++) {
            c.gridx = 0; c.gridy = i; form.add(new JLabel(labels[i]), c);
            c.gridx = 1; form.add(comps[i], c);
        }
        message.setForeground(new Color(0xB00020));
        JPanel south = new JPanel(new BorderLayout());
        south.add(message, BorderLayout.NORTH);
        JPanel buttons = UiTheme.flow(UiTheme.primary("Save", e -> save(ctl, existing)), UiTheme.button("Cancel", e -> dispose()));
        south.add(buttons, BorderLayout.SOUTH);
        south.setBorder(BorderFactory.createEmptyBorder(0, 14, 8, 14));
        setLayout(new BorderLayout()); add(form, BorderLayout.CENTER); add(south, BorderLayout.SOUTH);
        getRootPane().setDefaultButton((JButton) buttons.getComponent(0));
        pack(); setLocationRelativeTo(owner);
    }
    private void save(PatientController ctl, Patient existing) {
        fields.values().forEach(f -> f.setBorder(null));
        message.setText(" ");
        try {
            int a;
            try { a = Integer.parseInt(age.getText().trim()); } catch (NumberFormatException e) { throw new ValidationException("age", "must be a whole number"); }
            PatientForm f = new PatientForm(name.getText(), a, (Gender) gender.getSelectedItem(), phone.getText(), address.getText(), (String) blood.getSelectedItem());
            if (existing == null) saved = ctl.register(f); else { ctl.update(existing.getId(), f); saved = existing; }
            dispose();
        } catch (ValidationException e) {
            JComponent fc = fields.get(e.getField());
            if (fc != null) { fc.setBorder(BorderFactory.createLineBorder(Color.RED, 2)); fc.requestFocusInWindow(); }
            message.setText(e.getMessage());
        } catch (ClinicException e) {
            BasePanel.report(this, e);
        }
    }
    /** @return the saved patient or null when cancelled. */
    public Patient showDialog() { setVisible(true); return saved; }
}
