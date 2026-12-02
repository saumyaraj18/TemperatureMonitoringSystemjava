package tempmonitor;

import javax.swing.*;
import java.awt.*;
import java.util.List;

/**
 * GraphPanel - draws a live line graph of all sensors
 * (Java2D / Graphics2D, no external library).
 */
public class GraphPanel extends JPanel {

    public static final Color[] COLORS = {
            new Color(0x1E88E5), new Color(0xE53935), new Color(0x43A047),
            new Color(0xFB8C00), new Color(0x8E24AA), new Color(0x00897B),
            new Color(0x6D4C41), new Color(0xD81B60)
    };

    private final MonitorController controller;
    private static final double MIN_Y = 10, MAX_Y = 60;

    public GraphPanel(MonitorController controller) {
        this.controller = controller;
        setBackground(Color.WHITE);
        setPreferredSize(new Dimension(560, 300));
        setBorder(BorderFactory.createTitledBorder("Live Temperature Graph (last 60 readings)"));
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g;
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        Insets in = getInsets();
        int left = in.left + 45, right = getWidth() - in.right - 15;
        int top = in.top + 10, bottom = getHeight() - in.bottom - 45;
        int w = right - left, h = bottom - top;
        if (w <= 0 || h <= 0) return;

        // ---- Grid + Y axis labels ----
        g2.setFont(new Font("SansSerif", Font.PLAIN, 11));
        for (int t = (int) MIN_Y; t <= MAX_Y; t += 10) {
            int y = yPos(t, top, h);
            g2.setColor(new Color(235, 235, 235));
            g2.drawLine(left, y, right, y);
            g2.setColor(Color.DARK_GRAY);
            g2.drawString(t + "°C", left - 40, y + 4);
        }

        // ---- Threshold lines ----
        drawLimit(g2, controller.getWarningLimit(), new Color(255, 160, 0), "Warning", left, right, top, h, left + 6);
        drawLimit(g2, controller.getCriticalLimit(), new Color(220, 0, 0), "Critical", left, right, top, h, left + 130);

        // ---- Axes ----
        g2.setColor(Color.GRAY);
        g2.drawLine(left, top, left, bottom);
        g2.drawLine(left, bottom, right, bottom);

        // ---- Sensor lines ----
        List<Sensor> sensors = controller.getSensors();
        g2.setStroke(new BasicStroke(2f));
        for (int i = 0; i < sensors.size(); i++) {
            List<Double> hist = sensors.get(i).getHistoryCopy();
            g2.setColor(COLORS[i % COLORS.length]);
            int n = hist.size();
            for (int k = 1; k < n; k++) {
                int x1 = left + (int) ((Sensor.MAX_HISTORY - n + k - 1) * w / (double) (Sensor.MAX_HISTORY - 1));
                int x2 = left + (int) ((Sensor.MAX_HISTORY - n + k) * w / (double) (Sensor.MAX_HISTORY - 1));
                g2.drawLine(x1, yPos(hist.get(k - 1), top, h), x2, yPos(hist.get(k), top, h));
            }
        }

        // ---- Legend ----
        g2.setStroke(new BasicStroke(1f));
        int lx = left, ly = bottom + 25;
        for (int i = 0; i < sensors.size(); i++) {
            String label = sensors.get(i).getName();
            int tw = g2.getFontMetrics().stringWidth(label);
            if (lx + tw + 30 > right) { lx = left; ly += 14; }
            g2.setColor(COLORS[i % COLORS.length]);
            g2.fillRect(lx, ly - 9, 12, 10);
            g2.setColor(Color.DARK_GRAY);
            g2.drawString(label, lx + 16, ly);
            lx += tw + 32;
        }
    }

    private void drawLimit(Graphics2D g2, double v, Color c, String name,
                           int left, int right, int top, int h, int labelX) {
        int y = yPos(v, top, h);
        Stroke old = g2.getStroke();
        g2.setStroke(new BasicStroke(1.2f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER,
                10f, new float[]{6f, 4f}, 0f));
        g2.setColor(c);
        g2.drawLine(left, y, right, y);
        g2.setStroke(old);
        g2.drawString(name + " " + v + "°C", labelX, y - 4);
    }

    private int yPos(double t, int top, int h) {
        double clamped = Math.max(MIN_Y, Math.min(MAX_Y, t));
        return top + (int) ((MAX_Y - clamped) / (MAX_Y - MIN_Y) * h);
    }
}
