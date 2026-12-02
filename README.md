# Multi-threaded Temperature Monitoring System (Batch-13)

Core Java Lab (PCS-202) project — Uttaranchal University, CSE-IV
Guide: Mr. Arun Pratap Singh

Har sensor ek alag Java thread me chalta hai, temperature readings generate karta hai,
aur Swing GUI unhe live table + graph me dikhata hai. Temperature limit cross hone par
alert aata hai aur `temperature_alerts.csv` me save hota hai.

## Kya chahiye
- JDK 8 ya usse naya (JDK 17 / 21 best). Check: `java -version` aur `javac -version`
- VS Code + "Extension Pack for Java" (Microsoft)

## VS Code me kaise chalaye
1. VS Code kholo → **File → Open Folder** → `TemperatureMonitoringSystem` folder select karo
2. Extension Pack for Java install karo (agar nahi hai)
3. `src/tempmonitor/Main.java` kholo
4. `main` method ke upar **Run** par click karo (ya F5 dabao)

## Terminal se chalana
- Windows: `run.bat`
- Linux/Mac: `./run.sh`
- Manual:
  ```
  javac -encoding UTF-8 -d bin src/tempmonitor/*.java
  java -cp bin tempmonitor.Main
  ```

## Files
| File | Kaam |
|---|---|
| `Main.java` | Entry point, 5 default sensors banata hai |
| `Sensor.java` | Ek sensor ka data (synchronized methods) |
| `SensorThread.java` | Har sensor ka thread (Runnable, sleep, wait/notify, interrupt) |
| `MonitorController.java` | Sensors manage, threshold check, alert, CSV logging (ExecutorService) |
| `GraphPanel.java` | Live line graph (Graphics2D) |
| `MonitorGUI.java` | Swing window: buttons, table, graph, alert log |

## GUI buttons
- **Start** – sab sensor threads start / resume
- **Pause** – threads ko wait() me bhejta hai
- **Stop** – threads band (interrupt)
- **+ Add Sensor** – naya sensor + naya thread (max 8)
- **Export Report** – sab sensors ka summary CSV me save
- **Warning / Critical °C** – alert limits badlo
- **Interval** – reading kitne second me aaye
