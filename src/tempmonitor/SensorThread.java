package tempmonitor;

import java.util.Random;

/**
 * SensorThread - a separate thread for every sensor.
 * Every few milliseconds it generates (simulates) a new temperature
 * reading and sends it to the MonitorController.
 *
 * Multithreading concepts used:
 *  - Runnable interface
 *  - volatile flags (running / paused)
 *  - wait() / notify() for pause & resume
 *  - Thread.sleep() for reading interval
 *  - interrupt() for safe stop
 */
public class SensorThread implements Runnable {

    private final Sensor sensor;
    private final MonitorController controller;
    private final Random random = new Random();

    private volatile boolean running = true;
    private volatile boolean paused = false;
    private volatile int intervalMs;

    private Thread thread;
    private final Object pauseLock = new Object();

    public SensorThread(Sensor sensor, MonitorController controller, int intervalMs) {
        this.sensor = sensor;
        this.controller = controller;
        this.intervalMs = intervalMs;
    }

    /** Starts the thread. */
    public void start() {
        thread = new Thread(this, "Sensor-" + sensor.getId());
        thread.setDaemon(true);
        thread.start();
    }

    @Override
    public void run() {
        sensor.setStatus("RUNNING");
        double temp = sensor.getBaseTemp();

        while (running) {
            // ---- Pause handling (wait / notify) ----
            synchronized (pauseLock) {
                while (paused && running) {
                    try {
                        pauseLock.wait();
                    } catch (InterruptedException e) {
                        Thread.currentThread().interrupt();
                        break;
                    }
                }
            }
            if (!running) break;

            // ---- Generate a new reading (random walk) ----
            temp = nextTemperature(temp);
            sensor.addReading(temp);
            controller.onNewReading(sensor, temp);

            // ---- Wait for the interval ----
            try {
                Thread.sleep(intervalMs);
            } catch (InterruptedException e) {
                // we come here when stop() is called
                break;
            }
        }
        sensor.setStatus("STOPPED");
    }

    /**
     * Realistic data like a real sensor: the temperature changes a little
     * each time, sometimes jumps suddenly (overheat) and slowly returns
     * towards the base temperature.
     */
    private double nextTemperature(double old) {
        double change = (random.nextDouble() - 0.5) * 1.6;          // -0.8 .. +0.8
        double pullBack = (sensor.getBaseTemp() - old) * 0.08;       // towards base
        double spike = 0;
        if (random.nextInt(100) < 4) {                               // 4% chance
            spike = 4 + random.nextDouble() * 6;                     // +4 .. +10
        }
        double t = old + change + pullBack + spike;
        return Math.round(t * 10.0) / 10.0;                          // 1 decimal
    }

    public void pause() {
        paused = true;
        sensor.setStatus("PAUSED");
    }

    public void resume() {
        synchronized (pauseLock) {
            paused = false;
            pauseLock.notifyAll();
        }
        sensor.setStatus("RUNNING");
    }

    public void stop() {
        running = false;
        resume();                       // wake up the thread if paused
        if (thread != null) thread.interrupt();
    }

    public void setIntervalMs(int ms) { this.intervalMs = ms; }
    public boolean isPaused()          { return paused; }
    public Sensor getSensor()          { return sensor; }
}
