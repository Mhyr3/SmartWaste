package smartwaste;

import smartwaste.view.MainFrame;

import javax.swing.SwingUtilities;
import javax.swing.UIManager;

/**
 * Titik masuk utama (Main Entry Point) aplikasi Smart Waste Collection System.
 */
public class Main {
    public static void main(String[] args) {
        if (args.length > 0 && "test".equalsIgnoreCase(args[0])) {
            TestScenarioRunner.runAllTests();
            return;
        }

        System.out.println("Menjalankan Smart Waste Collection System...");
        SwingUtilities.invokeLater(() -> {
            try {
                UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
            } catch (Exception ignored) {
            }
            MainFrame frame = new MainFrame();
            frame.setVisible(true);
        });
    }
}
