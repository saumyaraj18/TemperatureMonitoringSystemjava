package tempmonitor;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.io.File;
import java.io.IOException;
import java.util.List;

/**
 * MonitorGUI - Swing based main window.
 *
 *  +-----------------------------------------------------------+
 *  | Title bar                                                  |
 *  | [Start] [Pause] [Stop] [Add Sensor] [Export]  limits ...   |
 *  +-------------------------------+---------------------------+
 *  | Sensor table                  | Live graph                |
 *  +-------------------------------+---------------------------+
 *  | Alert log                                                  |
 *  | Status bar                                                 |
 *  +-----------------------------------------------------------+
 *
 * The GUI is updated only on the Event Dispatch Thread (EDT).
 * A javax.swing.Timer refreshes the table and graph every 500 ms.
 */
public class MonitorGUI extends JFrame {

    private final MonitorController controller;

    private final DefaultTableModel tableModel;
    private final JTable table;
    private final GraphPanel graphPanel;
    private final JTextArea alertArea = new JTextArea();
    private final JLabel statusLabel = new JLabel();
    private final JLabel alertCountLabel = new JLabel();

    private final JButton btnStart = new JButton("Start");
    private final JButton btnPause = new JButton("Pause");
    private final JButton btnStop  = new JButton("Stop");
    private final JButton btnAdd   = new JButton("+ Add Sensor");
    private final JButton btnExport = new JButton("Export Report");
    private final JButton btnClear = new JButton("Clear Alerts");

    private final JSpinner warnSpinner = new JSpinner(new SpinnerNumberModel(40.0, 15.0, 80.0, 0.5));
    private final JSpinner critSpinner = new JSpinner(new SpinnerNumberModel(45.0, 15.0, 90.0, 0.5));
    private final JComboBox<String> speedBox =
            new JComboBox<>(new String[]{"0.5 sec", "1 sec", "2 sec", "3 sec"});

    public MonitorGUI(MonitorController controller) {
        this.controller = controller;

        setTitle("Multi-threaded Temperature Monitoring System");
        setDefaultCloseOperation(JFrame.DO_NOTHING_ON_CLOSE);
        setSize(1180, 760);
        setLocationRelativeTo(null);

        // ---------------- Header ----------------
        JPanel header = new JPanel(new BorderLayout());
        header.setBackground(new Color(0x0D47A1));
        header.setBorder(new EmptyBorder(10, 16, 10, 16));
        JLabel title = new JLabel("MULTI-THREADED TEMPERATURE MONITORING SYSTEM");
        title.setForeground(Color.WHITE);
        title.setFont(new Font("SansSerif", Font.BOLD, 20));
        JLabel sub = new JLabel("Uttaranchal University  |  Core Java Lab (PCS-202)  |  Batch-13");
        sub.setForeground(new Color(0xBBDEFB));
        sub.setFont(new Font("SansSerif", Font.PLAIN, 12));
        JPanel titles = new JPanel(new GridLayout(2, 1));
        titles.setOpaque(false);
        titles.add(title);
        titles.add(sub);
        header.add(titles, BorderLayout.WEST);

        // ---------------- Control panel ----------------
        JPanel controls = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 6));
        controls.setBorder(BorderFactory.createTitledBorder("Controls"));
        styleButton(btnStart, new Color(0x2E7D32));
        styleButton(btnPause, new Color(0xF57C00));
        styleButton(btnStop, new Color(0xC62828));
        styleButton(btnAdd, new Color(0x1565C0));
        styleButton(btnExport, new Color(0x455A64));
        styleButton(btnClear, new Color(0x6D4C41));
        controls.add(btnStart);
        controls.add(btnPause);
        controls.add(btnStop);
        controls.add(btnAdd);
        controls.add(btnExport);
        controls.add(btnClear);
        controls.add(Box.createHorizontalStrut(12));
        controls.add(new JLabel("Warning °C:"));
        controls.add(warnSpinner);
        controls.add(new JLabel("Critical °C:"));
        controls.add(critSpinner);
        controls.add(new JLabel("Interval:"));
        speedBox.setSelectedIndex(1);
        controls.add(speedBox);

        JPanel north = new JPanel(new BorderLayout());
        north.add(header, BorderLayout.NORTH);
        north.add(controls, BorderLayout.SOUTH);

        // ---------------- Sensor table ----------------
        String[] cols = {"ID", "Sensor", "Location", "Now °C", "Min", "Max", "Avg", "Readings", "Status"};
        tableModel = new DefaultTableModel(cols, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        table = new JTable(tableModel);
        table.setRowHeight(26);
        table.setFont(new Font("SansSerif", Font.PLAIN, 12));
        table.getTableHeader().setFont(new Font("SansSerif", Font.BOLD, 12));
        table.setDefaultRenderer(Object.class, new TempCellRenderer());
        int[] widths = {30, 105, 85, 70, 55, 55, 60, 65, 80};
        for (int i = 0; i < widths.length; i++) {
            table.getColumnModel().getColumn(i).setPreferredWidth(widths[i]);
        }
        JScrollPane tableScroll = new JScrollPane(table);
        tableScroll.setBorder(BorderFactory.createTitledBorder("Sensor Readings (each sensor = separate thread)"));

        graphPanel = new GraphPanel(controller);

        JSplitPane center = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, tableScroll, graphPanel);
        center.setResizeWeight(0.55);
        center.setDividerLocation(620);

        // ---------------- Alert log ----------------
        alertArea.setEditable(false);
        alertArea.setFont(new Font("Monospaced", Font.PLAIN, 12));
        alertArea.setForeground(new Color(0xB71C1C));
        JScrollPane alertScroll = new JScrollPane(alertArea);
        alertScroll.setBorder(BorderFactory.createTitledBorder("Alert Log (also saved to temperature_alerts.csv)"));
        alertScroll.setPreferredSize(new Dimension(100, 170));

        JPanel statusBar = new JPanel(new BorderLayout());
        statusBar.setBorder(new EmptyBorder(4, 10, 4, 10));
        statusBar.add(statusLabel, BorderLayout.WEST);
        alertCountLabel.setFont(new Font("SansSerif", Font.BOLD, 12));
        statusBar.add(alertCountLabel, BorderLayout.EAST);

        JPanel south = new JPanel(new BorderLayout());
        south.add(alertScroll, BorderLayout.CENTER);
        south.add(statusBar, BorderLayout.SOUTH);

        JSplitPane main = new JSplitPane(JSplitPane.VERTICAL_SPLIT, center, south);
        main.setResizeWeight(0.7);

        setLayout(new BorderLayout());
        add(north, BorderLayout.NORTH);
        add(main, BorderLayout.CENTER);

        wireEvents();
        refresh();

        // Swing Timer -> refresh on the EDT every 500 ms
        new Timer(500, e -> refresh()).start();
    }

    // ------------------------------------------------------------------
    private void wireEvents() {
        btnStart.addActionListener(e -> controller.startAll());
        btnPause.addActionListener(e -> controller.pauseAll());
        btnStop.addActionListener(e -> controller.stopAll());
        btnAdd.addActionListener(e -> showAddSensorDialog());
        btnExport.addActionListener(e -> exportReport());
        btnClear.addActionListener(e -> alertArea.setText(""));

        warnSpinner.addChangeListener(e ->
                controller.setWarningLimit((Double) warnSpinner.getValue()));
        critSpinner.addChangeListener(e ->
                controller.setCriticalLimit((Double) critSpinner.getValue()));
        speedBox.addActionListener(e -> {
            int[] ms = {500, 1000, 2000, 3000};
            controller.setIntervalMs(ms[speedBox.getSelectedIndex()]);
        });

        // Alert comes from a sensor thread -> update GUI on the EDT
        controller.addAlertListener((msg, critical) ->
                SwingUtilities.invokeLater(() -> {
                    alertArea.append(msg + "\n");
                    alertArea.setCaretPosition(alertArea.getDocument().getLength());
                }));

        addWindowListener(new WindowAdapter() {
            @Override public void windowClosing(WindowEvent e) {
                int ch = JOptionPane.showConfirmDialog(MonitorGUI.this,
                        "Stop monitoring and exit?", "Exit",
                        JOptionPane.YES_NO_OPTION);
                if (ch == JOptionPane.YES_OPTION) {
                    controller.shutdown();
                    dispose();
                    System.exit(0);
                }
            }
        });
    }

    /** Updates the table, graph and status bar with the latest data. */
    private void refresh() {
        List<Sensor> sensors = controller.getSensors();
        tableModel.setRowCount(0);
        for (Sensor s : sensors) {
            tableModel.addRow(new Object[]{
                    s.getId(), s.getName(), s.getLocation(),
                    String.format("%.1f", s.getCurrentTemp()),
                    String.format("%.1f", s.getMinTemp()),
                    String.format("%.1f", s.getMaxTemp()),
                    String.format("%.2f", s.getAverage()),
                    s.getReadingCount(), s.getStatus()
            });
        }
        graphPanel.repaint();

        int active = Thread.activeCount();
        statusLabel.setText(String.format("Sensors: %d   |   Monitoring: %s   |   JVM active threads: %d",
                sensors.size(), controller.isMonitoring() ? "ON" : "OFF", active));
        alertCountLabel.setText("Total Alerts: " + controller.getAlertCount());
        alertCountLabel.setForeground(controller.getAlertCount() > 0 ? new Color(0xC62828) : new Color(0x2E7D32));
    }

    private void showAddSensorDialog() {
        JTextField name = new JTextField("Sensor-" + (controller.getSensors().size() + 1));
        JTextField loc = new JTextField("Lab");
        JSpinner base = new JSpinner(new SpinnerNumberModel(30.0, 0.0, 80.0, 0.5));
        JPanel p = new JPanel(new GridLayout(3, 2, 6, 6));
        p.add(new JLabel("Sensor Name:"));   p.add(name);
        p.add(new JLabel("Location:"));      p.add(loc);
        p.add(new JLabel("Normal Temp °C:")); p.add(base);
        int r = JOptionPane.showConfirmDialog(this, p, "Add New Sensor",
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        if (r == JOptionPane.OK_OPTION) {
            if (name.getText().trim().isEmpty()) {
                JOptionPane.showMessageDialog(this, "Sensor name cannot be empty!");
                return;
            }
            if (controller.getSensors().size() >= 8) {
                JOptionPane.showMessageDialog(this, "Maximum 8 sensors allowed.");
                return;
            }
            controller.addSensor(name.getText().trim(), loc.getText().trim(), (Double) base.getValue());
        }
    }

    private void exportReport() {
        JFileChooser fc = new JFileChooser();
        fc.setSelectedFile(new File("temperature_report.csv"));
        if (fc.showSaveDialog(this) == JFileChooser.APPROVE_OPTION) {
            try {
                controller.exportReport(fc.getSelectedFile());
                JOptionPane.showMessageDialog(this, "Report saved:\n" + fc.getSelectedFile().getAbsolutePath());
            } catch (IOException ex) {
                JOptionPane.showMessageDialog(this, "Error: " + ex.getMessage(),
                        "Export failed", JOptionPane.ERROR_MESSAGE);
            }
        }
    }

    private void styleButton(JButton b, Color c) {
        b.setBackground(c);
        b.setForeground(Color.WHITE);
        b.setFocusPainted(false);
        b.setFont(new Font("SansSerif", Font.BOLD, 12));
        b.setOpaque(true);
        b.setBorderPainted(false);
    }

    /** Colours each row by its temperature (normal / warning / critical). */
    private class TempCellRenderer extends DefaultTableCellRenderer {
        @Override
        public Component getTableCellRendererComponent(JTable t, Object v, boolean sel,
                                                       boolean focus, int row, int col) {
            Component c = super.getTableCellRendererComponent(t, v, sel, focus, row, col);
            setHorizontalAlignment(col == 1 || col == 2 ? LEFT : CENTER);
            if (sel) return c;
            double temp;
            try {
                temp = Double.parseDouble(t.getValueAt(row, 3).toString());
            } catch (Exception e) { temp = 0; }
            if (temp >= controller.getCriticalLimit()) {
                c.setBackground(new Color(0xFFCDD2));
            } else if (temp >= controller.getWarningLimit()) {
                c.setBackground(new Color(0xFFF3C4));
            } else {
                c.setBackground(new Color(0xE8F5E9));
            }
            c.setForeground(Color.BLACK);
            if (col == 0) {
                c.setForeground(GraphPanel.COLORS[row % GraphPanel.COLORS.length]);
                setFont(getFont().deriveFont(Font.BOLD));
            }
            return c;
        }
    }
}
