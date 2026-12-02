package tempmonitor;

import java.io.FileWriter;
import java.io.IOException;
import java.io.PrintWriter;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * MonitorController - the "brain" of the system.
 *  - Manages all sensors and their threads
 *  - Checks thresholds and generates alerts
 *  - Saves alerts to a CSV log file using a separate background
 *    thread (ExecutorService) so that sensor threads are not slowed down
 */
public class MonitorController {

    /** Listener used to inform the GUI about alerts. */
    public interface AlertListener {
        void onAlert(String message, boolean critical);
    }

    private static final DateTimeFormatter TIME_FMT =
            DateTimeFormatter.ofPattern("dd-MM-yyyy HH:mm:ss");

    private final List<SensorThread> sensorThreads = new CopyOnWriteArrayList<>();
    private final List<AlertListener> listeners = new CopyOnWriteArrayList<>();
    private final ExecutorService logExecutor = Executors.newSingleThreadExecutor(r -> {
        Thread t = new Thread(r, "Log-Writer");
        t.setDaemon(true);
        return t;
    });

    private volatile double warningLimit = 40.0;
    private volatile double criticalLimit = 45.0;
    private volatile int intervalMs = 1000;
    private volatile boolean monitoring = false;

    private int alertCount = 0;
    private final String logFile = "temperature_alerts.csv";

    public MonitorController() {
        // CSV file header (if the file is new)
        logExecutor.submit(() -> {
            java.io.File f = new java.io.File(logFile);
            if (!f.exists()) {
                try (PrintWriter pw = new PrintWriter(new FileWriter(f, true))) {
                    pw.println("Date-Time,Sensor ID,Sensor Name,Location,Temperature (C),Level");
                } catch (IOException ignored) { }
            }
        });
    }

    // ------------------------------------------------------------------
    // Sensor management
    // ------------------------------------------------------------------
    public synchronized Sensor addSensor(String name, String location, double baseTemp) {
        int id = sensorThreads.size() + 1;
        Sensor s = new Sensor(id, name, location, baseTemp);
        SensorThread st = new SensorThread(s, this, intervalMs);
        sensorThreads.add(st);
        if (monitoring) st.start();
        return s;
    }

    public void startAll() {
        if (monitoring) {          // if already running, just resume
            resumeAll();
            return;
        }
        monitoring = true;
        // New thread for every sensor (so it can start again after stop)
        List<SensorThread> fresh = new ArrayList<>();
        for (SensorThread old : sensorThreads) {
            fresh.add(new SensorThread(old.getSensor(), this, intervalMs));
        }
        sensorThreads.clear();
        sensorThreads.addAll(fresh);
        for (SensorThread st : sensorThreads) st.start();
    }

    public void pauseAll()  { for (SensorThread st : sensorThreads) st.pause(); }
    public void resumeAll() { for (SensorThread st : sensorThreads) st.resume(); }

    public void stopAll() {
        monitoring = false;
        for (SensorThread st : sensorThreads) st.stop();
    }

    public void shutdown() {
        stopAll();
        logExecutor.shutdown();
    }

    // ------------------------------------------------------------------
    // Called by sensor threads (many threads at once!)
    // ------------------------------------------------------------------
    public void onNewReading(Sensor sensor, double temp) {
        String level;
        if (temp >= criticalLimit)      level = "CRITICAL";
        else if (temp >= warningLimit)  level = "WARNING";
        else                            level = "NORMAL";

        // Alert only when the level changes (goes to warning/critical or back to normal)
        String old = sensor.updateLevel(level);
        if (!level.equals(old)) {
            if (level.equals("NORMAL")) {
                raiseAlert(sensor, temp, "BACK TO NORMAL", false);
            } else {
                raiseAlert(sensor, temp, level, level.equals("CRITICAL"));
            }
        }
    }

    private void raiseAlert(Sensor s, double temp, String level, boolean critical) {
        String time = LocalDateTime.now().format(TIME_FMT);
        String msg = String.format("[%s] %s: %s (%s) = %.1f °C",
                time, level, s.getName(), s.getLocation(), temp);

        if (!level.startsWith("BACK")) {
            synchronized (this) { alertCount++; }
        }

        for (AlertListener l : listeners) l.onAlert(msg, critical);

        // Writing to the file is done by the background thread
        String line = String.format("%s,%d,%s,%s,%.1f,%s",
                time, s.getId(), s.getName(), s.getLocation(), temp, level);
        logExecutor.submit(() -> {
            try (PrintWriter pw = new PrintWriter(new FileWriter(logFile, true))) {
                pw.println(line);
            } catch (IOException e) {
                System.err.println("Log write failed: " + e.getMessage());
            }
        });
    }

    /** Exports current readings to a CSV report. */
    public void exportReport(java.io.File file) throws IOException {
        try (PrintWriter pw = new PrintWriter(new FileWriter(file))) {
            pw.println("Sensor ID,Name,Location,Current (C),Min (C),Max (C),Average (C),Readings,Status");
            for (Sensor s : getSensors()) {
                pw.printf("%d,%s,%s,%.1f,%.1f,%.1f,%.2f,%d,%s%n",
                        s.getId(), s.getName(), s.getLocation(), s.getCurrentTemp(),
                        s.getMinTemp(), s.getMaxTemp(), s.getAverage(),
                        s.getReadingCount(), s.getStatus());
            }
        }
    }

    // ------------------------------------------------------------------
    // Getters / setters
    // ------------------------------------------------------------------
    public List<Sensor> getSensors() {
        List<Sensor> list = new ArrayList<>();
        for (SensorThread st : sensorThreads) list.add(st.getSensor());
        return list;
    }

    public void addAlertListener(AlertListener l) { listeners.add(l); }

    public double getWarningLimit()  { return warningLimit; }
    public double getCriticalLimit() { return criticalLimit; }
    public void setWarningLimit(double v)  { warningLimit = v; }
    public void setCriticalLimit(double v) { criticalLimit = v; }

    public void setIntervalMs(int ms) {
        intervalMs = ms;
        for (SensorThread st : sensorThreads) st.setIntervalMs(ms);
    }

    public synchronized int getAlertCount() { return alertCount; }
    public boolean isMonitoring() { return monitoring; }
    public String getLogFile() { return logFile; }
}
