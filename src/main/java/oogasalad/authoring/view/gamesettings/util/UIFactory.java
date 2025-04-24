package oogasalad.authoring.view.gamesettings.util;

import javafx.scene.control.Spinner;
import javafx.scene.control.SpinnerValueFactory;

/**
 * Utility class for UI component creation and manipulation
 *
 * @author Angela Predolac
 */
public class UIFactory {
    /**
     * Create a compact spinner for double values
     *
     * @param min The minimum value
     * @param max The maximum value
     * @param step The step size
     * @param initial The initial value
     * @return A configured Spinner
     */
    public static Spinner<Double> createDoubleSpinner(double min, double max, double step, double initial) {
        SpinnerValueFactory.DoubleSpinnerValueFactory factory =
                new SpinnerValueFactory.DoubleSpinnerValueFactory(min, max, initial, step);

        Spinner<Double> spinner = new Spinner<>(factory);
        spinner.setEditable(true);
        spinner.setPrefWidth(80);
        spinner.getStyleClass().add("compact-spinner");

        return spinner;
    }

    /**
     * Create a compact spinner for integer values
     *
     * @param min The minimum value
     * @param max The maximum value
     * @param step The step size
     * @param initial The initial value
     * @return A configured Spinner
     */
    public static Spinner<Integer> createIntegerSpinner(int min, int max, int step, int initial) {
        SpinnerValueFactory.IntegerSpinnerValueFactory factory =
                new SpinnerValueFactory.IntegerSpinnerValueFactory(min, max, initial, step);

        Spinner<Integer> spinner = new Spinner<>(factory);
        spinner.setEditable(true);
        spinner.setPrefWidth(80);
        spinner.getStyleClass().add("compact-spinner");

        return spinner;
    }

    /**
     * Helper method to commit values from multiple spinners
     *
     * @param gameSpeedSpinner The game speed spinner
     * @param startingLivesSpinner The starting lives spinner
     * @param initialScoreSpinner The initial score spinner
     */
    public static void commitSpinnerValues(
            Spinner<Double> gameSpeedSpinner,
            Spinner<Integer> startingLivesSpinner,
            Spinner<Integer> initialScoreSpinner) {

        commitDoubleSpinnerValue(gameSpeedSpinner, 0.5);
        commitIntegerSpinnerValue(startingLivesSpinner, 1);
        commitIntegerSpinnerValue(initialScoreSpinner, 0);
    }

    /**
     * Helper method to safely commit a double spinner value
     *
     * @param spinner The spinner to commit
     * @param defaultValue The default value if parsing fails
     */
    private static void commitDoubleSpinnerValue(Spinner<Double> spinner, double defaultValue) {
        if (!spinner.isEditable()) {
            return;
        }

        try {
            String text = spinner.getEditor().getText();
            double value = Double.parseDouble(text);
            SpinnerValueFactory<Double> factory = spinner.getValueFactory();

            double min = ((SpinnerValueFactory.DoubleSpinnerValueFactory) factory).getMin();
            double max = ((SpinnerValueFactory.DoubleSpinnerValueFactory) factory).getMax();
            value = Math.max(min, Math.min(max, value));

            factory.setValue(value);
        } catch (NumberFormatException e) {
            spinner.getValueFactory().setValue(defaultValue);
        }
    }

    /**
     * Helper method to safely commit an integer spinner value
     *
     * @param spinner The spinner to commit
     * @param defaultValue The default value if parsing fails
     */
    private static void commitIntegerSpinnerValue(Spinner<Integer> spinner, int defaultValue) {
        if (!spinner.isEditable()) {
            return;
        }

        try {
            String text = spinner.getEditor().getText();
            int value = Integer.parseInt(text);
            SpinnerValueFactory<Integer> factory = spinner.getValueFactory();

            int min = ((SpinnerValueFactory.IntegerSpinnerValueFactory) factory).getMin();
            int max = ((SpinnerValueFactory.IntegerSpinnerValueFactory) factory).getMax();
            value = Math.max(min, Math.min(max, value));

            factory.setValue(value);
        } catch (NumberFormatException e) {
            spinner.getValueFactory().setValue(defaultValue);
        }
    }
}
