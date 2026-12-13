package clinic.ui;

import java.awt.*;
import java.awt.event.ActionListener;
import javax.swing.*;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.JTableHeader;

/** Colours, fonts and small widget factories. FlatLaf is applied by reflection so the project also runs without the jar. */
public final class UiTheme {
    private UiTheme() {}
    public static final Color NAVY = new Color(0x1F3A5F), TEAL = new Color(0x0E7C86), GREEN = new Color(0xDFF3E3),
        RED = new Color(0xF8D7DA), AMBER = new Color(0xFFF0C9), LIGHT = new Color(0xF4F7FA), BORDER = new Color(0xD5DDE6);
    public static final Font BODY = new Font("SansSerif", Font.PLAIN, 13), BOLD = new Font("SansSerif", Font.BOLD, 13),
        KPI = new Font("SansSerif", Font.BOLD, 22), MONO = new Font(Font.MONOSPACED, Font.PLAIN, 13);

    public static String install() {
        try {
            Class<?> c = Class.forName("com.formdev.flatlaf.FlatLightLaf");
            c.getMethod("setup").invoke(null);
            return "FlatLaf";
        } catch (ReflectiveOperationException | LinkageError e) {
            try { UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName()); } catch (Exception ignored) { }
            return "system";
        }
    }
    public static JButton button(String text, ActionListener l) { JButton b = new JButton(text); b.addActionListener(l); return b; }
    public static JButton primary(String text, ActionListener l) {
        JButton b = button(text, l); b.setBackground(TEAL); b.setForeground(Color.WHITE); b.setFont(BOLD); b.setFocusPainted(false); return b;
    }
    public static JLabel title(String t) { JLabel l = new JLabel(t); l.setFont(new Font("SansSerif", Font.BOLD, 18)); l.setForeground(NAVY); return l; }
    public static JPanel titled(String title) {
        JPanel p = new JPanel(new BorderLayout(8, 8)); p.setBorder(BorderFactory.createEmptyBorder(12, 14, 12, 14));
        p.add(title(title), BorderLayout.NORTH); return p;
    }
    public static void style(JTable t) {
        t.setRowHeight(24); t.setFillsViewportHeight(true); t.setAutoCreateRowSorter(false);
        JTableHeader h = t.getTableHeader(); h.setReorderingAllowed(false);
    }
    public static JPanel kpiCard(String caption, JLabel value) {
        JPanel p = new JPanel(new GridLayout(2, 1)); p.setBackground(Color.WHITE);
        p.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(BORDER), BorderFactory.createEmptyBorder(10, 14, 10, 14)));
        value.setFont(KPI); value.setForeground(NAVY);
        JLabel c = new JLabel(caption); c.setForeground(Color.GRAY);
        p.add(c); p.add(value); return p;
    }
    public static JPanel flow(Component... cs) {
        JPanel p = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4)); for (Component c : cs) p.add(c); return p;
    }
    /** Right-aligns numeric-looking cells. */
    public static DefaultTableCellRenderer centered() {
        DefaultTableCellRenderer r = new DefaultTableCellRenderer(); r.setHorizontalAlignment(SwingConstants.CENTER); return r;
    }
}
