package clinic.ui;

import clinic.controller.PatientController;
import clinic.model.Patient;
import java.awt.FlowLayout;
import java.util.List;
import javax.swing.*;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;

/** Search box + combo: type a name or phone, pick from the (max 100) matches. */
public class PatientPicker extends JPanel {
    private final PatientController ctl;
    private final JTextField search = new JTextField(12);
    private final JComboBox<Patient> combo = new JComboBox<>();

    public PatientPicker(PatientController ctl) {
        super(new FlowLayout(FlowLayout.LEFT, 6, 0));
        this.ctl = ctl;
        combo.setPrototypeDisplayValue(new Patient(0, "Xxxxxxxxxxxxxxxxxxxxxx", 1, "9999999999"));
        search.setToolTipText("Type name or phone");
        search.getDocument().addDocumentListener(new DocumentListener() {
            public void insertUpdate(DocumentEvent e) { refresh(); }
            public void removeUpdate(DocumentEvent e) { refresh(); }
            public void changedUpdate(DocumentEvent e) { refresh(); }
        });
        add(new JLabel("Find:")); add(search); add(combo);
        refresh();
    }
    public void refresh() {
        Patient keep = getSelected();
        List<Patient> list = ctl.search(search.getText());
        combo.setModel(new DefaultComboBoxModel<>(list.toArray(new Patient[0])));
        if (keep != null) combo.setSelectedItem(keep);
    }
    public Patient getSelected() { return (Patient) combo.getSelectedItem(); }
    public void select(Patient p) { search.setText(""); refresh(); combo.setSelectedItem(p); }
    @Override public void setEnabled(boolean e) { super.setEnabled(e); search.setEnabled(e); combo.setEnabled(e); }
}
