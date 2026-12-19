package chesscalc;

import javax.swing.SwingUtilities;
import javax.swing.UIManager;
import javax.swing.UnsupportedLookAndFeelException;

/**
 * Application entry point for ChessCalc.
 *
 * <p>This class only bootstraps the application: it configures the look and
 * feel and creates the main window on the Swing Event Dispatch Thread (EDT).
 */
public final class Main {

    /** Utility class: no instances. */
    private Main() {
    }

    /**
     * Launches ChessCalc.
     *
     * @param args command-line arguments (ignored)
     */
    public static void main(String[] args) {
        configureLookAndFeel();
        SwingUtilities.invokeLater(() -> {
            CalculatorFrame frame = new CalculatorFrame();
            frame.setVisible(true);
        });
    }

    /** Uses the operating system look and feel; falls back to Swing's default. */
    private static void configureLookAndFeel() {
        try {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        } catch (ReflectiveOperationException | UnsupportedLookAndFeelException ex) {
            // Not fatal: every component is custom painted, so the default
            // cross-platform look and feel works just as well.
            System.err.println("Could not apply system look and feel: " + ex.getMessage());
        }
    }
}