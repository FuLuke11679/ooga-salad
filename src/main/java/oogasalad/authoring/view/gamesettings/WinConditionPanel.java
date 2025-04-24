package oogasalad.authoring.view.gamesettings;

import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import oogasalad.engine.records.config.model.wincondition.WinConditionInterface;
import oogasalad.engine.utility.LanguageManager;

/**
 * UI panel for editing win conditions.
 * Provides specialized behavior for win condition types.
 * @author Angela Predolac
 */
public class WinConditionPanel extends ConditionPanel {

    private final ConditionFactory conditionFactory;

    /**
     * Creates a win condition panel with the given registry
     */
    public WinConditionPanel(ConditionClassRegistry registry) {
        super(registry);
        this.conditionFactory = new ConditionFactory(registry);
    }

    @Override
    protected void createUIComponents() {
        // Create win condition type dropdown
        conditionTypeComboBox = new ComboBox<>();
        initTypeComboBox(conditionTypeComboBox, registry.getWinConditionTypes());

        // Create win condition value field and label
        conditionValueField = new TextField();
        conditionValueLabel = new Label();
        initValueComponents(conditionValueField, conditionValueLabel);

        // Set initial label
        updateValueLabel();
    }

    @Override
    protected void updateValueLabel() {
        String selectedType = getSelectedType();
        if (selectedType != null) {
            String label = registry.getWinConditionLabel(selectedType);
            conditionValueLabel.setText(label);
        }
    }

    /**
     * Extract win condition type from a condition object
     */
    public void setFromCondition(WinConditionInterface condition) {
        if (condition == null) {
            return;
        }

        // Extract type and value
        String type = ConditionMetadataExtractor.extractConditionType(condition);
        String value = ConditionValueExtractor.extractValue(condition, 0);

        // Update UI
        setType(type);
        setValue(value);
    }

    /**
     * Create a win condition from the current UI values
     */
    public WinConditionInterface createCondition() {
        String type = getSelectedType();
        String value = getValue();

        return conditionFactory.createWinCondition(type, value);
    }
}
