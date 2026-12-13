package clinic.ui;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;
import javax.swing.table.AbstractTableModel;

/** Generic read-only table model: one getter lambda per column (Lectures 21-24). */
public class ListTableModel<T> extends AbstractTableModel {
    private final String[] names; private final List<Function<T, Object>> getters;
    private List<T> rows = new ArrayList<>();

    @SafeVarargs
    public ListTableModel(String[] names, Function<T, Object>... getters) { this.names = names; this.getters = List.of(getters); }
    public void setRows(List<T> r) { rows = new ArrayList<>(r); fireTableDataChanged(); }
    public T getRow(int i) { return i < 0 || i >= rows.size() ? null : rows.get(i); }
    public List<T> rows() { return rows; }
    @Override public Class<?> getColumnClass(int c) {
        if (rows.isEmpty()) return Object.class;
        Object v = getters.get(c).apply(rows.get(0));
        return v == null ? Object.class : v.getClass();
    }
    @Override public int getRowCount() { return rows.size(); }
    @Override public int getColumnCount() { return names.length; }
    @Override public String getColumnName(int c) { return names[c]; }
    @Override public Object getValueAt(int r, int c) { return getters.get(c).apply(rows.get(r)); }
}
