package clinic.ui;

import clinic.AppContext;
import clinic.controller.PatientController;
import clinic.model.Patient;
import java.awt.*;
import java.awt.event.KeyEvent;
import java.util.List;
import java.util.regex.Pattern;
import javax.swing.*;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.TableRowSorter;

/** C1 + E7: patient list with live filter, header sorting, recent list and visit info. */
public class PatientPanel extends BasePanel {
    private final PatientController ctl;
    private final ListTableModel<Patient> model = new ListTableModel<>(
        new String[]{"ID", "Name", "Age", "Gender", "Phone", "Blood", "Registered", "Address"},
        p -> p.getId(), Patient::getName, Patient::getAge, p -> p.getGender().toString(), Patient::getPhone,
        Patient::getBloodGroup, p -> p.getRegisteredOn().toString(), Patient::getAddress);
    private final JTable table = new JTable(model);
    private final TableRowSorter<ListTableModel<Patient>> sorter = new TableRowSorter<>(model);
    private final JTextField searchField = new JTextField(18);
    private final JCheckBox todayOnly = new JCheckBox("Registered today");
    private final JComboBox<Object> recent = new JComboBox<>();
    private final JLabel detail = new JLabel(" ");
    private boolean updatingRecent;

    public PatientPanel(AppContext ctx) {
        super(ctx);
        ctl = new PatientController(ctx);
        UiTheme.style(table); table.setRowSorter(sorter);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);

        JButton add = UiTheme.primary("+ New patient", e -> newPatient());
        JButton edit = UiTheme.button("Edit", e -> editPatient());
        boolean canEdit = ctx.session.user() == null || ctx.session.user().getRole().canEditPatients();
        add.setEnabled(canEdit); edit.setEnabled(canEdit);
        searchField.getDocument().addDocumentListener(new DocumentListener() {
            public void insertUpdate(DocumentEvent e) { applyFilter(); }
            public void removeUpdate(DocumentEvent e) { applyFilter(); }
            public void changedUpdate(DocumentEvent e) { applyFilter(); }
        });
        todayOnly.addActionListener(e -> reload());
        recent.addActionListener(e -> { if (!updatingRecent && recent.getSelectedItem() instanceof Patient) searchField.setText(((Patient) recent.getSelectedItem()).getName()); });
        table.getSelectionModel().addListSelectionListener(e -> { if (!e.getValueIsAdjusting()) showDetail(); });

        JPanel top = new JPanel(new BorderLayout());
        top.add(UiTheme.title("Patients"), BorderLayout.NORTH);
        top.add(UiTheme.flow(new JLabel("Search name/phone:"), searchField, todayOnly, new JLabel("Recent:"), recent, add, edit,
                UiTheme.button("Refresh (F5)", e -> reload())), BorderLayout.CENTER);
        add(top, BorderLayout.NORTH);
        add(new JScrollPane(table), BorderLayout.CENTER);
        detail.setFont(UiTheme.BOLD); add(detail, BorderLayout.SOUTH);

        // keyboard shortcuts: Ctrl+N new patient, F5 refresh
        getInputMap(WHEN_IN_FOCUSED_WINDOW).put(KeyStroke.getKeyStroke(KeyEvent.VK_N, java.awt.event.InputEvent.CTRL_DOWN_MASK), "new");
        getActionMap().put("new", new AbstractAction() { public void actionPerformed(java.awt.event.ActionEvent e) { if (add.isEnabled() && isShowing()) newPatient(); } });
        getInputMap(WHEN_IN_FOCUSED_WINDOW).put(KeyStroke.getKeyStroke(KeyEvent.VK_F5, 0), "refresh");
        getActionMap().put("refresh", new AbstractAction() { public void actionPerformed(java.awt.event.ActionEvent e) { if (isShowing()) reload(); } });
        reload();
    }
    @Override public void onShow() { reload(); }

    private void reload() {
        List<Patient> list = todayOnly.isSelected() ? ctl.registeredToday() : ctl.all();      // quick filter predicate
        model.setRows(list);
        updatingRecent = true;
        recent.removeAllItems(); recent.addItem("(recent)");
        ctl.recent().forEach(recent::addItem);
        updatingRecent = false;
        applyFilter();
    }
    private void applyFilter() {
        String t = searchField.getText();
        // Pattern.quote: whatever the user types is matched literally, never as a regex
        sorter.setRowFilter(t.isBlank() ? null : RowFilter.regexFilter("(?i)" + Pattern.quote(t.trim()), 1, 4));
    }
    private Patient selected() {
        int v = table.getSelectedRow();
        return v < 0 ? null : model.getRow(table.convertRowIndexToModel(v));     // keep selection correct after sorting/filtering
    }
    private void showDetail() {
        Patient p = selected();
        if (p == null) { detail.setText(" "); return; }
        ctl.touch(p);
        guard(() -> detail.setText(p.getName() + "  -  " + ctl.visitSummary(p)));
    }
    private void newPatient() {
        Patient p = new PatientFormDialog(SwingUtilities.getWindowAncestor(this), ctl, null).showDialog();
        if (p != null) { reload(); ctl.touch(p); }
    }
    private void editPatient() {
        Patient p = selected();
        if (p == null) { JOptionPane.showMessageDialog(this, "Select a patient first."); return; }
        if (new PatientFormDialog(SwingUtilities.getWindowAncestor(this), ctl, p).showDialog() != null) reload();
    }
}
