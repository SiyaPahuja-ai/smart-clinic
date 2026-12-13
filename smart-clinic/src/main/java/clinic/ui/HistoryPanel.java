package clinic.ui;

import clinic.AppContext;
import clinic.controller.ConsultationController;
import clinic.controller.PatientController;
import clinic.exception.ValidationException;
import clinic.model.Patient;
import clinic.model.Role;
import clinic.model.Visit;
import clinic.util.TimeUtil;
import java.awt.*;
import java.util.List;
import java.util.ListIterator;
import javax.swing.*;

/** C4: previous visits. Older / Newer buttons walk a ListIterator over the newest-first LinkedList. */
public class HistoryPanel extends BasePanel {
    private final ConsultationController ctl; private final PatientPicker picker;
    private final DefaultListModel<String> listModel = new DefaultListModel<>();
    private final JList<String> list = new JList<>(listModel);
    private final JTextArea detail = monoArea(12, 40);
    private final boolean clinical;
    private List<Visit> visits = List.of();
    private ListIterator<Visit> it;
    private Visit cur;
    private boolean syncing;

    public HistoryPanel(AppContext ctx) {
        super(ctx);
        ctl = new ConsultationController(ctx);
        picker = new PatientPicker(new PatientController(ctx));
        clinical = ctx.session.user() == null || ctx.session.user().getRole().canSeeClinicalDetails();
        JButton older = UiTheme.button("<< Older", e -> show(older())), newer = UiTheme.button("Newer >>", e -> show(newer()));
        JPanel top = new JPanel(new BorderLayout());
        top.add(UiTheme.title("Visit history" + (clinical ? "" : "  (limited view)")), BorderLayout.NORTH);
        top.add(UiTheme.flow(picker, UiTheme.primary("Load", e -> guard(this::load)), older, newer), BorderLayout.CENTER);
        JScrollPane lp = new JScrollPane(list); lp.setBorder(BorderFactory.createTitledBorder("Visits (newest first)"));
        JScrollPane dp = new JScrollPane(detail); dp.setBorder(BorderFactory.createTitledBorder("Details"));
        JPanel body = new JPanel(new GridLayout(1, 2, 12, 0)); body.add(lp); body.add(dp);
        add(top, BorderLayout.NORTH); add(body, BorderLayout.CENTER);
        list.addListSelectionListener(e -> {
            int i = list.getSelectedIndex();
            if (e.getValueIsAdjusting() || syncing || i < 0 || i >= visits.size()) return;
            cur = visits.get(i); it = visits.listIterator(i + 1);        // reposition the iterator just after the chosen visit
            showDetail(cur);
        });
    }
    @Override public void onShow() { picker.refresh(); }

    private void load() throws Exception {
        Patient p = picker.getSelected();
        if (p == null) throw new ValidationException("patient", "select a patient");
        visits = ctl.history(p.getId());
        it = visits.listIterator(); cur = null;
        listModel.clear();
        for (Visit v : visits) listModel.addElement(v.getDate().format(TimeUtil.DATE) + "  " + (clinical ? v.getDiagnosis() : ctl.doctorName(v.getDoctorId())));
        if (visits.isEmpty()) detail.setText("No previous visits."); else show(older());
    }
    /** ListIterator direction changes return the same element twice, so skip the repeat. */
    private Visit older() {
        if (it == null || !it.hasNext()) return null;
        Visit v = it.next();
        if (v == cur) { if (!it.hasNext()) return null; v = it.next(); }
        return v;
    }
    private Visit newer() {
        if (it == null || !it.hasPrevious()) return null;
        Visit v = it.previous();
        if (v == cur) { if (!it.hasPrevious()) return null; v = it.previous(); }
        return v;
    }
    private void show(Visit v) {
        if (v == null) return;                                           // bounds respected: stay where we are
        cur = v; syncing = true; list.setSelectedIndex(visits.indexOf(v)); syncing = false;
        showDetail(v);
    }
    private void showDetail(Visit v) {
        StringBuilder sb = new StringBuilder();
        sb.append("Date      : ").append(v.getDate().format(TimeUtil.DATE)).append('\n');
        sb.append("Doctor    : ").append(ctl.doctorName(v.getDoctorId())).append('\n');
        if (clinical) {
            sb.append("Diagnosis : ").append(v.getDiagnosis()).append('\n');
            sb.append("Rx        : ").append(v.getPrescription()).append('\n');
            sb.append("Notes     : ").append(v.getNotes()).append('\n');
            sb.append("Follow-up : ").append(v.getFollowUpDate() == null ? "-" : v.getFollowUpDate().format(TimeUtil.DATE)).append('\n');
        } else sb.append("(clinical details are visible to doctors and admins only)\n");
        sb.append(String.format("Fee       : Rs %.2f%n", v.getFeeCharged()));
        detail.setText(sb.toString());
    }
}
