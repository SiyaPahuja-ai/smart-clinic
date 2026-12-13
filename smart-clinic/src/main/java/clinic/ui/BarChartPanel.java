package clinic.ui;

import java.awt.*;
import java.util.LinkedHashMap;
import java.util.Map;
import javax.swing.JPanel;

/** Dependency-free bar chart drawn with Graphics2D (E9). Must be updated and repainted on the EDT. */
public class BarChartPanel extends JPanel {
    private Map<String, ? extends Number> data = new LinkedHashMap<>();
    private final String title;
    public BarChartPanel(String title) { this.title = title; setBackground(Color.WHITE); setPreferredSize(new Dimension(320, 200)); }
    public void setData(Map<String, ? extends Number> d) { this.data = d; repaint(); }

    @Override protected void paintComponent(Graphics g0) {
        super.paintComponent(g0);
        Graphics2D g = (Graphics2D) g0.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setFont(UiTheme.BOLD); g.setColor(UiTheme.NAVY); g.drawString(title, 10, 18);
        double max = data.values().stream().mapToDouble(Number::doubleValue).max().orElse(0);
        if (data.isEmpty() || max <= 0) { g.setColor(Color.GRAY); g.setFont(UiTheme.BODY); g.drawString("No data yet", 10, getHeight() / 2); g.dispose(); return; }
        int n = data.size(), left = 10, top = 30, bottom = 22, w = getWidth() - 20, h = getHeight() - top - bottom;
        int slot = w / n, bar = Math.max(8, slot - 14), i = 0;
        for (Map.Entry<String, ? extends Number> e : data.entrySet()) {
            int bh = (int) (h * e.getValue().doubleValue() / max), x = left + i * slot + (slot - bar) / 2, y = top + h - bh;
            g.setColor(UiTheme.TEAL); g.fillRect(x, y, bar, bh);
            g.setColor(Color.DARK_GRAY); g.setFont(UiTheme.BODY.deriveFont(11f));
            String v = String.valueOf(e.getValue().longValue() == e.getValue().doubleValue() ? (Object) e.getValue().longValue() : e.getValue());
            g.drawString(v, x + Math.max(0, (bar - g.getFontMetrics().stringWidth(v)) / 2), y - 3);
            String label = e.getKey().length() > 9 ? e.getKey().substring(0, 9) : e.getKey();
            g.drawString(label, x + Math.max(-4, (bar - g.getFontMetrics().stringWidth(label)) / 2), getHeight() - 6);
            i++;
        }
        g.dispose();
    }
}
