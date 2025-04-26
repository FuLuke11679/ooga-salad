package oogasalad.authoring.view.gamesettings;

import javafx.collections.FXCollections;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.layout.GridPane;
import oogasalad.engine.utility.LanguageManager;

import java.util.List;

/**
 * Base class for win and lose condition panels
 */
public abstract class ConditionPanel {

    private final ConditionClassRegistry registry;

    // UI components
    private ComboBox<String> conditionTypeComboBox;
    private TextField conditionValueField;
    private Label conditionValueLabel;

    /**
     * Creates a new condition panel with the given registry
     */
    public ConditionPanel(ConditionClassRegistry registry) {
        this.registry = registry;
        createUIComponents();
    }

    /**
     * Gets the condition class registry
     *
     * @return The condition class registry
     */
    public ConditionClassRegistry getRegistry() {
        return registry;
    }

    /**
     * Gets the condition value label
     *
     * @return The label for the condition value field
     */
    public Label getConditionValueLabel() {
        return conditionValueLabel;
    }

    /**
     * Add this panel's components to a grid at the specified position
     *
     * @param grid The grid to add components to
     * @param rowIndex The starting row index
     * @param labelText The label text for this condition type
     * @return The next available row index
     */
    public int addToGrid(GridPane grid, int rowIndex, String labelText) {
        // Add type selection
        grid.add(new Label(labelText), 0, rowIndex);
        grid.add(conditionTypeComboBox, 1, rowIndex);

        // Add value field
        grid.add(conditionValueLabel, 2, rowIndex);
        grid.add(conditionValueField, 3, rowIndex);

        return rowIndex + 1;
    }

    /**
     * Update the value label based on the selected condition type
     */
    protected abstract void updateValueLabel();

    /**
     * Get the currently selected condition type
     */
    public String getSelectedType() {
        return conditionTypeComboBox.getValue();
    }
    /**
     * Get the current value from the value field
     */
    public String getValue() {
        return conditionValueField.getText();
    }

    /**
     * Set the condition type
     */
    public void setType(String type) {
        conditionTypeComboBox.setValue(type);
        updateValueLabel();
    }

    /**
     * Set the condition value
     */
    public void setValue(String value) {
        conditionValueField.setText(value);
    }
    /**
     * Create the UI components for this panel
     */
    protected abstract void createUIComponents();

    /**
     * Initialize a type combo box with available types
     *
     * @param comboBox The combo box to initialize
     * @param types The list of available types
     */
    protected void initTypeComboBox(ComboBox<String> comboBox, List<String> types) {
        comboBox.setItems(FXCollections.observableArrayList(types));
        comboBox.setPrefWidth(150);
        comboBox.setOnAction(e -> updateValueLabel());
    }
    /**
     * Initialize a value field and label
     *
     * @param valueField The value field to initialize
     * @param valueLabel The value label to initialize
     */
    protected void initValueComponents(TextField valueField, Label valueLabel) {
        valueField.setPrefWidth(80);
        valueLabel.setText(LanguageManager.getMessage("CONDITION_VALUE"));
    }
}