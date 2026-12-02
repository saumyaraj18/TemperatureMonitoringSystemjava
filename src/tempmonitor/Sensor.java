package tempmonitor;

import java.util.ArrayList;
import java.util.List;

/**
 * Sensor - holds the data of one temperature sensor.
 * Methods are synchronized because the sensor thread (writer)
 * and the GUI thread (reader) use this object at the same time.
 */
public class Sensor {

    public static final int MAX_HISTORY = 60;   // last 60 readings for the graph

    private final int id;
    private final String name;
    private final String location;
    private final double baseTemp;              // normal temperature

    private double currentTemp;
    private double minTemp = Double.MAX_VALUE;
    private double maxTemp = -Double.MAX_VALUE;
    private double sum = 0;
    private int readingCount = 0;
    private String status = "STOPPED";
    private String level = "NORMAL";          // NORMAL / WARNING / CRITICAL

    private final List<Double> history = new ArrayList<>();

    public Sensor(int id, String name, String location, double baseTemp) {
        this.id = id;
        this.name = name;
        this.location = location;
        this.baseTemp = baseTemp;
        this.currentTemp = baseTemp;
    }

    /** Adds a new reading (called from the sensor thread). */
    public synchronized void addReading(double temp) {
        currentTemp = temp;
        if (temp < minTemp) minTemp = temp;
        if (temp > maxTemp) maxTemp = temp;
        sum += temp;
        readingCount++;
        history.add(temp);
        if (history.size() > MAX_HISTORY) {
            history.remove(0);
        }
    }

    /** Returns a copy of the history for the graph (thread-safe). */
    public synchronized List<Double> getHistoryCopy() {
        return new ArrayList<>(history);
    }

    public synchronized double getCurrentTemp() { return currentTemp; }
    public synchronized double getMinTemp()     { return readingCount == 0 ? 0 : minTemp; }
    public synchronized double getMaxTemp()     { return readingCount == 0 ? 0 : maxTemp; }
    public synchronized double getAverage()     { return readingCount == 0 ? 0 : sum / readingCount; }
    public synchronized int getReadingCount()   { return readingCount; }
    public synchronized String getStatus()      { return status; }
    public synchronized void setStatus(String s){ status = s; }

    /** Sets the new level and returns the old level. */
    public synchronized String updateLevel(String newLevel) {
        String old = level;
        level = newLevel;
        return old;
    }

    public int getId()          { return id; }
    public String getName()     { return name; }
    public String getLocation() { return location; }
    public double getBaseTemp() { return baseTemp; }
}
