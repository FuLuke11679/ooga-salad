package oogasalad.authoring.view.gamesettings;

import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import oogasalad.engine.records.config.model.losecondition.LoseConditionInterface;
import oogasalad.engine.utility.LanguageManager;

/**
 * UI panel for editing lose conditions.
 * Provides specialized behavior for lose condition types.
 */
public class LoseConditionPanel extends ConditionPanel {

    private final ConditionFactory conditionFactory;
    private int defaultLives;

    /**
     * Creates a lose condition panel with the given registry
     */
    public LoseConditionPanel(ConditionClassRegistry registry) {
        super(registry);
        this.conditionFactory = new ConditionFactory(registry);
        this.defaultLives = 3; // Default value
    }

    @Override
    protected void createUIComponents() {
        // Create lose condition type dropdown
        conditionTypeComboBox = new ComboBox<>();
        initTypeComboBox(conditionTypeComboBox, registry.getLoseConditionTypes());

        // Create lose condition value field and label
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
            String label = registry.getLoseConditionLabel(selectedType);
            conditionValueLabel.setText(label);
        }
    }

    /**
     * Set the default lives value for LivesBased conditions
     */
    public void setDefaultLives(int lives) {
        this.defaultLives = lives;
    }

    /**
     * Extract lose condition type from a condition object
     */
    public void setFromCondition(LoseConditionInterface condition) {
        if (condition == null) {
            return;
        }

        // Extract type and value
        String type = ConditionMetadataExtractor.extractConditionType(condition);
        String value = ConditionValueExtractor.extractValue(condition, defaultLives);

        // Update UI
        setType(type);
        setValue(value);
    }

    /**
     * Create a lose condition from the current UI values
     * @author Angela Predolac
     */
    public LoseConditionInterface createCondition() {
        String type = getSelectedType();
        String value = getValue();

        return conditionFactory.createLoseCondition(type, value);
    }
}
