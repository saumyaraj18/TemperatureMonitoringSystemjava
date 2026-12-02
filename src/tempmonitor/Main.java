package tempmonitor;

import javax.swing.SwingUtilities;
import javax.swing.UIManager;

/**
 * Main - entry point of the program.
 * Project : Multi-threaded Temperature Monitoring System (Batch-13)
 * Subject : Programming with Core Java Lab (PCS-202)
 * Guide   : Mr. Arun Pratap Singh
 */
public class Main {
    public static void main(String[] args) {
        MonitorController controller = new MonitorController();

        // Default sensors (each one runs on its own thread)
        controller.addSensor("Server Room", "Block A", 34.0);
        controller.addSensor("Boiler", "Plant-1", 37.0);
        controller.addSensor("Cold Storage", "Warehouse", 18.0);
        controller.addSensor("Lab Room", "Block C", 27.0);
        controller.addSensor("Engine Bay", "Workshop", 36.0);

        SwingUtilities.invokeLater(() -> {
            try {
                UIManager.setLookAndFeel(UIManager.getCrossPlatformLookAndFeelClassName());
            } catch (Exception ignored) { }
            MonitorGUI gui = new MonitorGUI(controller);
            gui.setVisible(true);
            if (args.length == 0 || !args[0].equals("--no-autostart")) {
                controller.startAll();   // start monitoring as soon as the app opens
            }
        });
    }
}
