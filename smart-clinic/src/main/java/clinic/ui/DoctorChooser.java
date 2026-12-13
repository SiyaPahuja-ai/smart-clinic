package clinic.ui;

import clinic.AppContext;
import clinic.model.Doctor;
import clinic.model.Role;
import javax.swing.*;

/** Doctor combo; DOCTOR accounts are locked to their own doctor profile. */
final class DoctorChooser {
    private DoctorChooser() {}
    static JComboBox<Doctor> create(AppContext ctx) {
        JComboBox<Doctor> box = new JComboBox<>(ctx.doctors.active().toArray(new Doctor[0]));
        var u = ctx.session.user();
        if (u != null && u.getRole() == Role.DOCTOR && u.getDoctorId() != null) {
            Doctor own = ctx.doctors.find(u.getDoctorId());
            if (own != null) { box.setModel(new DefaultComboBoxModel<>(new Doctor[]{own})); box.setEnabled(false); }
        }
        return box;
    }
    static void reload(AppContext ctx, JComboBox<Doctor> box) {
        var u = ctx.session.user();
        if (u != null && u.getRole() == Role.DOCTOR) return;
        Doctor keep = (Doctor) box.getSelectedItem();
        box.setModel(new DefaultComboBoxModel<>(ctx.doctors.active().toArray(new Doctor[0])));
        if (keep != null) box.setSelectedItem(keep);
    }
}
