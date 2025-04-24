package oogasalad.authoring.view;

import javafx.collections.FXCollections;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.*;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.stage.Modality;
import javafx.stage.Stage;
import oogasalad.authoring.controller.AuthoringController;
import oogasalad.engine.records.config.model.SettingsRecord;
import oogasalad.engine.records.config.model.losecondition.LivesBasedConditionRecord;
import oogasalad.engine.records.config.model.losecondition.LoseConditionInterface;
import oogasalad.engine.records.config.model.wincondition.EntityBasedConditionRecord;
import oogasalad.engine.records.config.model.wincondition.SurviveForTimeConditionRecord;
import oogasalad.engine.records.config.model.wincondition.WinConditionInterface;
import oogasalad.engine.utility.FileUtility;
import oogasalad.engine.utility.LanguageManager;
import oogasalad.engine.utility.LoggingManager;

import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.HashMap;
import java.util.List;
import java.util.Map;


/**
 * GameSettingsView provides a compact form for editing game settings.
 * Designed to fit at the bottom of the screen as shown in the wireframe.
 *
 * @author Angela Predolac, Ishan Madan
 */
public class GameSettingsView {

  // Package path constants
  private static final String WIN_CONDITION_PACKAGE = "oogasalad.engine.records.config.model.wincondition";
  private static final String LOSE_CONDITION_PACKAGE = "oogasalad.engine.records.config.model.losecondition";
  private static final String RECORD_SUFFIX = "Record";

  // Maps to store condition information
  private final Map<String, Class<?>> winConditionClasses = new HashMap<>();
  private final Map<String, Class<?>> loseConditionClasses = new HashMap<>();
  private final Map<String, String> winConditionLabels = new HashMap<>();
  private final Map<String, String> loseConditionLabels = new HashMap<>();
  private final Map<String, Class<?>[]> winConditionParamTypes = new HashMap<>();
  private final Map<String, Class<?>[]> loseConditionParamTypes = new HashMap<>();

  private final AuthoringController controller;
  private SettingsRecord gameSettings;
  private final HBox rootNode;

  // UI Components
  private TextField gameTitleField;
  private TextField authorField;
  private TextField descriptionField;
  private Spinner<Double> gameSpeedSpinner;
  private Spinner<Integer> startingLivesSpinner;
  private Spinner<Integer> initialScoreSpinner;
  private ComboBox<String> winConditionTypeComboBox;
  private TextField winConditionValueField;
  private Label winConditionValueLabel;
  private ComboBox<String> loseConditionTypeComboBox;
  private TextField loseConditionValueField;
  private Label loseConditionValueLabel;

  /**
   * Constructor initializes the view with the given controller
   */
  public GameSettingsView(AuthoringController controller) {
    this.controller = controller;
    this.gameSettings = controller.getModel().getDefaultSettings();
    this.rootNode = new HBox();

    loadConditionClasses();
    setupUI();
    bindToModel();
  }

  /**
   * Returns the JavaFX node that represents this view
   */
  public Node getNode() {
    return rootNode;
  }

  /**
   * Set a specific preferred height for the view
   */
  public void setPreferredHeight(double height) {
    rootNode.setPrefHeight(height);
  }

  /**
   * Set a specific minimum height for the view
   */
  public void setMinimumHeight(double height) {
    rootNode.setMinHeight(height);
  }

  /**
   * Update the view based on the current model
   */
  public void updateFromModel() {
    // Get the latest settings from the model
    this.gameSettings = controller.getModel().getDefaultSettings();

    // Update metadata fields with model values
    gameTitleField.setText(controller.getModel().getGameTitle());
    authorField.setText(controller.getModel().getAuthor());
    descriptionField.setText(controller.getModel().getGameDescription());

    // Update UI elements with model values
    gameSpeedSpinner.getValueFactory().setValue(gameSettings.gameSpeed());
    startingLivesSpinner.getValueFactory().setValue(gameSettings.startingLives());
    initialScoreSpinner.getValueFactory().setValue(gameSettings.initialScore());

    // Update win condition fields
    winConditionTypeComboBox.setValue(ConditionUtils.getConditionType(gameSettings.winCondition()));
    winConditionValueField.setText(ConditionUtils.getConditionValue(gameSettings.winCondition(), gameSettings));
    updateWinConditionValueLabel();

    // Update lose condition fields
    loseConditionTypeComboBox.setValue(ConditionUtils.getConditionType(gameSettings.loseCondition()));
    loseConditionValueField.setText(ConditionUtils.getConditionValue(gameSettings.loseCondition(), gameSettings));
    updateLoseConditionValueLabel();
  }

  // ===== PRIVATE METHODS =====

  /**
   * Load available win and lose condition classes using reflection
   */
  private void loadConditionClasses() {
    try {
      Class<?> winConditionInterface = Class.forName(WIN_CONDITION_PACKAGE + ".WinConditionInterface");
      winConditionClasses.putAll(ReflectionUtils.findConditionClasses(WIN_CONDITION_PACKAGE, winConditionInterface));
      setupConditionMetadata(winConditionClasses, winConditionLabels, winConditionParamTypes);

      Class<?> loseConditionInterface = Class.forName(LOSE_CONDITION_PACKAGE + ".LoseConditionInterface");
      loseConditionClasses.putAll(ReflectionUtils.findConditionClasses(LOSE_CONDITION_PACKAGE, loseConditionInterface));
      setupConditionMetadata(loseConditionClasses, loseConditionLabels, loseConditionParamTypes);

      if (winConditionClasses.isEmpty()) {
        LoggingManager.LOGGER.warn("No win condition classes found via reflection. Using hardcoded defaults.");
        loadDefaultWinConditions();
      }

      if (loseConditionClasses.isEmpty()) {
        LoggingManager.LOGGER.warn("No lose condition classes found via reflection. Using hardcoded defaults.");
        loadDefaultLoseConditions();
      }

      LoggingManager.LOGGER.info("Loaded {} win condition classes and {} lose condition classes",
              winConditionClasses.size(), loseConditionClasses.size());

    } catch (ClassNotFoundException e) {
      LoggingManager.LOGGER.error("Error loading condition interfaces", e);
      loadDefaultConditions();
    }
  }

  /**
   * Setup metadata for condition classes by using reflection
   */
  private void setupConditionMetadata(
          Map<String, Class<?>> conditionClasses,
          Map<String, String> conditionLabels,
          Map<String, Class<?>[]> paramTypes) {

    // Process each condition class
    conditionClasses.forEach((conditionType, conditionClass) -> {
      // Set default label
      conditionLabels.put(conditionType, conditionType + " Value");

      // Find and set label metadata
      ReflectionUtils.findLabelForCondition(conditionType, conditionClass, conditionLabels);

      // Find and set parameter type metadata
      ReflectionUtils.findParameterTypesForCondition(conditionType, conditionClass, paramTypes);
    });

    // Apply default labels for known condition types
    applyDefaultLabels(conditionLabels);
  }

  /**
   * Apply default labels for known condition types if they weren't found through reflection
   */
  private void applyDefaultLabels(Map<String, String> conditionLabels) {
    applyDefaultLabelIfMissing(conditionLabels, "SurviveForTime", "SURVIVE_TIME_SECONDS");
    applyDefaultLabelIfMissing(conditionLabels, "EntityBased", "ENTITY_TYPE");
    applyDefaultLabelIfMissing(conditionLabels, "LivesBased", "LIVES_REMAINING");
  }

  /**
   * Helper method to apply a default label if it's missing
   */
  private void applyDefaultLabelIfMissing(
          Map<String, String> conditionLabels,
          String conditionType,
          String messageKey) {

    if (!conditionLabels.containsKey(conditionType)) {
      conditionLabels.put(conditionType, LanguageManager.getMessage(messageKey));
    }
  }

  /**
   * Load default conditions
   */
  private void loadDefaultConditions() {
    loadDefaultWinConditions();
    loadDefaultLoseConditions();
  }

  /**
   * Load default win condition classes when reflection fails
   */
  private void loadDefaultWinConditions() {
    try {
      Class<?> surviveForTimeClass = Class.forName(WIN_CONDITION_PACKAGE + ".SurviveForTimeConditionRecord");
      Class<?> entityBasedClass = Class.forName(WIN_CONDITION_PACKAGE + ".EntityBasedConditionRecord");

      winConditionClasses.put("SurviveForTime", surviveForTimeClass);
      winConditionClasses.put("EntityBased", entityBasedClass);

      // Setup parameter types
      winConditionParamTypes.put("SurviveForTime", new Class<?>[] { int.class });
      winConditionParamTypes.put("EntityBased", new Class<?>[] { String.class });

      // Setup labels
      winConditionLabels.put("SurviveForTime", LanguageManager.getMessage("SURVIVE_TIME_SECONDS"));
      winConditionLabels.put("EntityBased", LanguageManager.getMessage("ENTITY_TYPE"));
    } catch (ClassNotFoundException ex) {
      LoggingManager.LOGGER.error("Critical error: Could not load default win condition classes", ex);
    }
  }

  /**
   * Load default lose condition classes when reflection fails
   */
  private void loadDefaultLoseConditions() {
    try {
      Class<?> livesBasedClass = Class.forName(LOSE_CONDITION_PACKAGE + ".LivesBasedConditionRecord");
      loseConditionClasses.put("LivesBased", livesBasedClass);

      // Setup parameter types
      loseConditionParamTypes.put("LivesBased", new Class<?>[] {});

      // Setup labels
      loseConditionLabels.put("LivesBased", LanguageManager.getMessage("LIVES_REMAINING"));
    } catch (ClassNotFoundException ex) {
      LoggingManager.LOGGER.error("Critical error: Could not load default lose condition classes", ex);
    }
  }

  /**
   * Set up the UI components in a compact layout making sure buttons are visible
   */
  private void setupUI() {
    // Set up the root container
    rootNode.setSpacing(15);
    rootNode.setPadding(new Insets(15));
    rootNode.setAlignment(Pos.CENTER_LEFT);
    rootNode.getStyleClass().add("game-settings-view");

    // Create scrollable container for all content
    ScrollPane scrollPane = new ScrollPane();
    scrollPane.setFitToWidth(true);
    scrollPane.setPrefHeight(150);
    scrollPane.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
    scrollPane.setVbarPolicy(ScrollPane.ScrollBarPolicy.AS_NEEDED);

    VBox contentBox = new VBox(10);
    contentBox.setPadding(new Insets(5));

    // Create "Game Settings" label
    Label titleLabel = new Label(LanguageManager.getMessage("GAME_SETTINGS"));
    titleLabel.getStyleClass().add("settings-title");
    titleLabel.setPrefWidth(120);

    // Create compact grid layout for settings
    GridPane settingsGrid = createSettingsGrid();

    // Add buttons
    HBox buttonBox = createButtonBox();

    // Add everything to the content box
    contentBox.getChildren().addAll(titleLabel, settingsGrid, buttonBox);

    // Set content to scroll pane
    scrollPane.setContent(contentBox);

    // Add scroll pane to root
    rootNode.getChildren().add(scrollPane);
  }

  /**
   * Creates the grid layout for settings
   */
  private GridPane createSettingsGrid() {
    GridPane settingsGrid = new GridPane();
    settingsGrid.setHgap(10);
    settingsGrid.setVgap(8);
    settingsGrid.setPadding(new Insets(0));

    // Create text fields
    createTextFields();

    // Create spinners
    createSpinners();

    // Create condition components
    createWinConditionComponents();
    createLoseConditionComponents();

    // Add metadata fields
    settingsGrid.add(new Label(LanguageManager.getMessage("GAME_TITLE")), 0, 0);
    settingsGrid.add(gameTitleField, 1, 0);
    settingsGrid.add(new Label(LanguageManager.getMessage("AUTHOR")), 2, 0);
    settingsGrid.add(authorField, 3, 0);

    settingsGrid.add(new Label(LanguageManager.getMessage("DESCRIPTION")), 0, 1);
    settingsGrid.add(descriptionField, 1, 1, 3, 1);

    // Add game settings fields
    settingsGrid.add(new Label(LanguageManager.getMessage("GAME_SPEED")), 0, 2);
    settingsGrid.add(gameSpeedSpinner, 1, 2);
    settingsGrid.add(new Label(LanguageManager.getMessage("STARTING_LIVES")), 2, 2);
    settingsGrid.add(startingLivesSpinner, 3, 2);

    // Add more game settings
    settingsGrid.add(new Label(LanguageManager.getMessage("INITIAL_SCORE")), 0, 3);
    settingsGrid.add(initialScoreSpinner, 1, 3);
    settingsGrid.add(new Label(LanguageManager.getMessage("SCORE_STRATEGY")), 2, 3);

    // Add win condition fields
    settingsGrid.add(new Label(LanguageManager.getMessage("WIN_CONDITION_TYPE")), 0, 4);
    settingsGrid.add(winConditionTypeComboBox, 1, 4);
    settingsGrid.add(winConditionValueLabel, 2, 4);
    settingsGrid.add(winConditionValueField, 3, 4);

    // Add lose condition fields
    settingsGrid.add(new Label(LanguageManager.getMessage("LOSE_CONDITION_TYPE")), 0, 5);
    settingsGrid.add(loseConditionTypeComboBox, 1, 5);
    settingsGrid.add(loseConditionValueLabel, 2, 5);
    settingsGrid.add(loseConditionValueField, 3, 5);

    return settingsGrid;
  }

  /**
   * Creates text field components
   */
  private void createTextFields() {
    gameTitleField = new TextField(controller.getModel().getGameTitle());
    gameTitleField.setPrefWidth(150);

    authorField = new TextField(controller.getModel().getAuthor());
    authorField.setPrefWidth(150);

    descriptionField = new TextField(controller.getModel().getGameDescription());
    descriptionField.setPrefWidth(250);
  }

  /**
   * Creates spinner components
   */
  private void createSpinners() {
    gameSpeedSpinner = UIFactory.createDoubleSpinner(0.5, 3.0, 0.1, gameSettings.gameSpeed());
    startingLivesSpinner = UIFactory.createIntegerSpinner(1, 10, 1, gameSettings.startingLives());
    initialScoreSpinner = UIFactory.createIntegerSpinner(0, 1000, 50, gameSettings.initialScore());
  }

  /**
   * Creates UI components for win condition selection
   */
  private void createWinConditionComponents() {
    // Create win condition type dropdown
    winConditionTypeComboBox = new ComboBox<>(FXCollections.observableArrayList(
            winConditionClasses.keySet()));
    winConditionTypeComboBox.setValue(ConditionUtils.getConditionType(gameSettings.winCondition()));
    winConditionTypeComboBox.setPrefWidth(150);

    // Create win condition value field
    winConditionValueLabel = new Label(LanguageManager.getMessage("WIN_CONDITION_VALUE"));
    winConditionValueField = new TextField(ConditionUtils.getConditionValue(gameSettings.winCondition(), gameSettings));
    winConditionValueField.setPrefWidth(80);

    // Add change listener to update the label based on selected win condition type
    winConditionTypeComboBox.setOnAction(e -> updateWinConditionValueLabel());
  }

  /**
   * Creates UI components for lose condition selection
   */
  private void createLoseConditionComponents() {
    // Create lose condition type dropdown
    loseConditionTypeComboBox = new ComboBox<>(FXCollections.observableArrayList(
            loseConditionClasses.keySet()));
    loseConditionTypeComboBox.setValue(ConditionUtils.getConditionType(gameSettings.loseCondition()));
    loseConditionTypeComboBox.setPrefWidth(150);

    // Create lose condition value field
    loseConditionValueLabel = new Label(LanguageManager.getMessage("LOSE_CONDITION_VALUE"));
    loseConditionValueField = new TextField(ConditionUtils.getConditionValue(gameSettings.loseCondition(), gameSettings));
    loseConditionValueField.setPrefWidth(80);

    // Add change listener to update the label based on selected lose condition type
    loseConditionTypeComboBox.setOnAction(e -> updateLoseConditionValueLabel());
  }

  /**
   * Creates the button box for actions
   */
  private HBox createButtonBox() {
    Button saveButton = new Button(LanguageManager.getMessage("SAVE_SETTINGS"));
    saveButton.setOnAction(e -> saveSettings());

    Button collisionRulesButton = new Button(LanguageManager.getMessage("COLLISION_RULES"));
    collisionRulesButton.setOnAction(e -> showCollisionRulesPopup());

    // Create button container with more space between buttons
    HBox buttonBox = new HBox(15, saveButton, collisionRulesButton);
    buttonBox.setAlignment(Pos.CENTER_LEFT);
    return buttonBox;
  }

  /**
   * Updates the win condition value label based on selected condition type
   */
  private void updateWinConditionValueLabel() {
    String selectedType = winConditionTypeComboBox.getValue();
    String label = winConditionLabels.getOrDefault(selectedType,
            LanguageManager.getMessage("WIN_CONDITION_VALUE"));
    winConditionValueLabel.setText(label);
  }

  /**
   * Updates the lose condition value label based on selected condition type
   */
  private void updateLoseConditionValueLabel() {
    String selectedType = loseConditionTypeComboBox.getValue();
    String label = loseConditionLabels.getOrDefault(selectedType,
            LanguageManager.getMessage("LOSE_CONDITION_VALUE"));
    loseConditionValueLabel.setText(label);
  }

  /**
   * Display the CollisionRuleEditorView in a popup window
   */
  private void showCollisionRulesPopup() {
    // Create a new stage for the popup
    Stage popupStage = new Stage();
    popupStage.setTitle(LanguageManager.getMessage("COLLISION_RULES_EDITOR"));
    popupStage.initModality(Modality.APPLICATION_MODAL);

    // Create a new CollisionRuleEditorView
    CollisionRuleEditorView collisionEditor = new CollisionRuleEditorView(controller);
    collisionEditor.showAndWait().ifPresent(updatedRules -> controller.getModel().setCollisionRules(updatedRules));
  }

  /**
   * Set up listeners to update the model when UI elements change
   */
  private void bindToModel() {
    updateFromModel();
  }

  /**
   * Save the current settings to the controller
   */
  private void saveSettings() {
    // Commit any edited values in spinners
    UIFactory.commitSpinnerValues(gameSpeedSpinner, startingLivesSpinner, initialScoreSpinner);

    // Save metadata fields
    controller.getModel().setGameTitle(gameTitleField.getText());
    controller.getModel().setAuthor(authorField.getText());
    controller.getModel().setGameDescription(descriptionField.getText());

    // Create new win condition based on current UI values
    WinConditionInterface newWinCondition = createWinConditionFromUI();

    // Create new lose condition based on current UI values
    LoseConditionInterface newLoseCondition = createLoseConditionFromUI();

    // Create new settings record with updated values
    SettingsRecord updatedSettings = new SettingsRecord(
            gameSpeedSpinner.getValue(),
            startingLivesSpinner.getValue(),
            initialScoreSpinner.getValue(),
            newWinCondition,
            newLoseCondition
    );

    // Update the model with the current settings
    controller.getModel().setDefaultSettings(updatedSettings);

    // Show confirmation to user
    Alert alert = new Alert(Alert.AlertType.INFORMATION);
    alert.setTitle(LanguageManager.getMessage("SAVED"));
    alert.setHeaderText(null);
    alert.setContentText(LanguageManager.getMessage("GAME_SETTINGS_SAVED"));
    alert.showAndWait();
  }

  /**
   * Creates a win condition object based on UI field values
   */
  private WinConditionInterface createWinConditionFromUI() {
    String typeName = winConditionTypeComboBox.getValue();
    String value = winConditionValueField.getText();

    try {
      // Get the selected class from our map
      Class<?> conditionClass = winConditionClasses.get(typeName);
      if (conditionClass == null) {
        LoggingManager.LOGGER.warn("Win condition class not found for type: {}", typeName);
        return createDefaultWinCondition();
      }

      // Create the condition instance using the appropriate helper method
      return ConditionUtils.createConditionInstance(
              conditionClass, typeName, value, winConditionParamTypes);
    } catch (Exception e) {
      LoggingManager.LOGGER.error("Error creating win condition", e);
      return createDefaultWinCondition();
    }
  }

  /**
   * Creates a lose condition object based on UI field values
   */
  private LoseConditionInterface createLoseConditionFromUI() {
    String typeName = loseConditionTypeComboBox.getValue();
    String value = loseConditionValueField.getText();

    try {
      Class<?> conditionClass = loseConditionClasses.get(typeName);
      if (conditionClass == null) {
        LoggingManager.LOGGER.warn("Lose condition class not found for type: {}", typeName);
        return new LivesBasedConditionRecord();
      }

      return ConditionUtils.createConditionInstance(
              conditionClass, typeName, value, loseConditionParamTypes);
    } catch (Exception e) {
      LoggingManager.LOGGER.error("Error creating lose condition", e);
      return new LivesBasedConditionRecord();
    }
  }

  /**
   * Creates a default win condition when other methods fail
   */
  private WinConditionInterface createDefaultWinCondition() {
    return new SurviveForTimeConditionRecord(5);
  }
}

/**
 * Utility class for UI component creation and manipulation
 */
class UIFactory {
  /**
   * Create a compact spinner for double values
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

/**
 * Utility class for handling condition-related operations
 */
class ConditionUtils {
  private static final String RECORD_SUFFIX = "Record";

  /**
   * Get the condition type from a condition object
   *
   * @param condition The condition object
   * @return The simplified type name
   */
  public static String getConditionType(Object condition) {
    if (condition == null) {
      return "";
    }
    String className = condition.getClass().getSimpleName();
    // Remove "Record" suffix if present
    if (className.endsWith(RECORD_SUFFIX)) {
      className = className.substring(0, className.length() - RECORD_SUFFIX.length());
    }

    return className;
  }

  /**
   * Get value from a condition using reflection
   *
   * @param condition The condition object
   * @return The value as a string, or a default value
   */
  public static String getConditionValue(Object condition, SettingsRecord settings) {
    if (condition == null) {
      return "";
    }

    // Try different strategies in sequence
    String value = tryGetValueFromMethods(condition);
    if (!value.isEmpty()) {
      return value;
    }

    value = tryGetValueFromFields(condition);
    if (!value.isEmpty()) {
      return value;
    }

    // If all else fails, use type-specific fallbacks
    return getDefaultValueForCondition(condition, settings);
  }

  /**
   * Try to extract value from getter methods
   */
  private static String tryGetValueFromMethods(Object condition) {
    Class<?> clazz = condition.getClass();
    Method[] methods = clazz.getDeclaredMethods();

    // First try methods that look like getters
    for (Method method : methods) {
      if (isLikelyValueGetter(method)) {
        try {
          method.setAccessible(true);
          Object result = method.invoke(condition);
          if (result != null) {
            return result.toString();
          }
        } catch (Exception e) {
          // Continue to next method
        }
      }
    }

    return "";
  }

  /**
   * Try to extract value from fields
   */
  private static String tryGetValueFromFields(Object condition) {
    // Get all fields from the condition class
    Field[] fields = condition.getClass().getDeclaredFields();

    // First check fields with high-priority names
    String result = checkPriorityFields(condition, fields);
    if (!result.isEmpty()) {
      return result;
    }

    // Then check any remaining fields
    return checkRemainingFields(condition, fields);
  }

  /**
   * Check fields with names that suggest they contain primary values
   */
  private static String checkPriorityFields(Object condition, Field[] fields) {
    // Priority field names that likely contain the primary value
    String[] priorityNames = {"value", "amount", "time", "entityType", "type", "id", "name"};

    for (String priorityName : priorityNames) {
      for (Field field : fields) {
        // Skip static fields - we want instance values
        if (java.lang.reflect.Modifier.isStatic(field.getModifiers())) {
          continue;
        }

        String fieldName = field.getName().toLowerCase();
        if (fieldName.equals(priorityName) || fieldName.contains(priorityName)) {
          String value = extractFieldValue(condition, field);
          if (!value.isEmpty()) {
            return value;
          }
        }
      }
    }

    return "";
  }

  /**
   * Check any remaining fields for values
   */
  private static String checkRemainingFields(Object condition, Field[] fields) {
    for (Field field : fields) {
      // Skip static fields and collection or complex types
      if (java.lang.reflect.Modifier.isStatic(field.getModifiers()) ||
              isComplexType(field.getType())) {
        continue;
      }

      String value = extractFieldValue(condition, field);
      if (!value.isEmpty()) {
        return value;
      }
    }

    return "";
  }

  /**
   * Extract value from a field, handling exceptions
   */
  private static String extractFieldValue(Object condition, Field field) {
    try {
      field.setAccessible(true);
      Object value = field.get(condition);

      if (value != null) {
        return value.toString();
      }
    } catch (Exception e) {
      // Ignore exception and continue
    }

    return "";
  }

  /**
   * Check if a type is a complex data structure
   */
  private static boolean isComplexType(Class<?> type) {
    return java.util.Collection.class.isAssignableFrom(type) ||
            java.util.Map.class.isAssignableFrom(type) ||
            type.isArray();
  }

  /**
   * Check if a method looks like a value getter
   */
  private static boolean isLikelyValueGetter(Method method) {
    // Must have no parameters
    if (method.getParameterCount() > 0) {
      return false;
    }

    // Must return something
    if (method.getReturnType().equals(void.class)) {
      return false;
    }

    String name = method.getName();

    // Skip known non-value methods
    if (name.equals("hashCode") || name.equals("toString") || name.equals("getClass")) {
      return false;
    }

    // Prioritize methods that start with "get" or contain "value"
    return name.startsWith("get") || name.contains("value") || name.contains("Value");
  }

  /**
   * Get a default value based on condition type
   */
  private static String getDefaultValueForCondition(Object condition, SettingsRecord settings) {
    // Handle known condition types with specific defaults
    if (condition instanceof SurviveForTimeConditionRecord) {
      return "5"; // Default time
    } else if (condition instanceof EntityBasedConditionRecord) {
      return "dot"; // Default entity type
    } else if (condition instanceof LivesBasedConditionRecord) {
      return String.valueOf(settings.startingLives());
    }

    return ""; // Generic fallback
  }

  /**
   * Generic method to create a condition instance with reflection
   *
   * @param conditionClass The class to instantiate
   * @param typeName The type name
   * @param value The parameter value from the UI
   * @param paramTypesMap Map containing parameter type information
   * @return A condition instance
   */
  @SuppressWarnings("unchecked")
  public static <T> T createConditionInstance(
          Class<?> conditionClass,
          String typeName,
          String value,
          Map<String, Class<?>[]> paramTypesMap) throws ReflectiveOperationException {

    // Get parameter types for this condition type
    Class<?>[] paramTypes = paramTypesMap.getOrDefault(typeName, new Class<?>[0]);

    // Handle different constructor patterns
    if (paramTypes.length == 0) {
      return createNoArgInstance(conditionClass);
    } else if (paramTypes.length == 1) {
      return createSingleArgInstance(conditionClass, paramTypes[0], value);
    } else {
      LoggingManager.LOGGER.warn("Multi-argument constructor not supported for: " + typeName);
      throw new UnsupportedOperationException("Multi-argument constructors not supported");
    }
  }

  /**
   * Create an instance using a no-argument constructor
   */
  @SuppressWarnings("unchecked")
  private static <T> T createNoArgInstance(Class<?> clazz) throws ReflectiveOperationException {
    Constructor<?> constructor = clazz.getDeclaredConstructor();
    return (T) constructor.newInstance();
  }

  /**
   * Create an instance using a single-argument constructor
   */
  @SuppressWarnings("unchecked")
  private static <T> T createSingleArgInstance(
          Class<?> clazz,
          Class<?> paramType,
          String value) throws ReflectiveOperationException {

    // Get the constructor
    Constructor<?> constructor = clazz.getDeclaredConstructor(paramType);

    // Convert the value to the appropriate type
    Object parsedValue = convertStringToType(value, paramType);

    // Create the instance
    return (T) constructor.newInstance(parsedValue);
  }

  /**
   * Convert a string value to the specified type
   */
  private static Object convertStringToType(String value, Class<?> targetType) {
    // Handle primitive types and their wrapper classes
    if (targetType == int.class || targetType == Integer.class) {
      return parseIntWithDefault(value, 5);
    }

    if (targetType == double.class || targetType == Double.class) {
      return parseDoubleWithDefault(value, 1.0);
    }

    if (targetType == boolean.class || targetType == Boolean.class) {
      return Boolean.parseBoolean(value);
    }

    if (targetType == long.class || targetType == Long.class) {
      try {
        return Long.parseLong(value);
      } catch (NumberFormatException e) {
        return 0L;
      }
    }

    if (targetType == float.class || targetType == Float.class) {
      try {
        return Float.parseFloat(value);
      } catch (NumberFormatException e) {
        return 0.0f;
      }
    }

    // Handle String type with default values for empty strings
    if (targetType == String.class) {
      return value.isEmpty() ? "dot" : value;
    }

    // Default case - just return the string value
    return value;
  }

  /**
   * Parse an integer with a default value if parsing fails
   */
  private static int parseIntWithDefault(String value, int defaultValue) {
    try {
      return Integer.parseInt(value);
    } catch (NumberFormatException e) {
      return defaultValue;
    }
  }

  /**
   * Parse a double with a default value if parsing fails
   */
  private static double parseDoubleWithDefault(String value, double defaultValue) {
    try {
      return Double.parseDouble(value);
    } catch (NumberFormatException e) {
      return defaultValue;
    }
  }
}

/**
 * Utility class for reflection operations
 */
class ReflectionUtils {
  private static final String RECORD_SUFFIX = "Record";

  /**
   * Find condition classes in a package using reflection
   */
  public static Map<String, Class<?>> findConditionClasses(String packagePath, Class<?> interfaceType) {
    Map<String, Class<?>> classMap = new HashMap<>();
    try {
      // Get the directory path from the package name
      String directoryPath = getDirectoryPathForPackage(packagePath);

      // Get all class files in the directory
      List<String> classNames = getClassNamesInDirectory(directoryPath);

      // Process each class file
      processClassNames(packagePath, interfaceType, classNames, classMap);

      // Log warning if no classes found
      if (classMap.isEmpty()) {
        LoggingManager.LOGGER.warn("No condition classes found in package: {}", packagePath);
      }
    } catch (Exception e) {
      LoggingManager.LOGGER.error("Error scanning directory for condition classes", e);
    }
    return classMap;
  }

  /**
   * Gets the directory path corresponding to a package path
   */
  private static String getDirectoryPathForPackage(String packagePath) {
    // Convert package path to directory path for file system access
    String classpathRoot = System.getProperty("user.dir") + "/target/classes/";
    // Convert package dots to directory separators
    return classpathRoot + packagePath.replace('.', '/');
  }

  /**
   * Gets all class files in a directory
   */
  private static List<String> getClassNamesInDirectory(String directoryPath) {
    return FileUtility.getFileNamesInDirectory(directoryPath, ".class");
  }

  /**
   * Processes a list of class names, loading each class and checking if it's valid
   */
  private static void processClassNames(
          String packagePath,
          Class<?> interfaceType,
          List<String> classNames,
          Map<String, Class<?>> classMap) {

    for (String className : classNames) {
      try {
        Class<?> clazz = loadClass(packagePath, className);

        if (isValidConditionClass(clazz, interfaceType)) {
          String simpleName = getSimplifiedClassName(clazz);
          classMap.put(simpleName, clazz);
          LoggingManager.LOGGER.info("Found condition class: {}", simpleName);
        }
      } catch (ClassNotFoundException e) {
        LoggingManager.LOGGER.error("Error loading class: {}", className, e);
      } catch (Exception e) {
        LoggingManager.LOGGER.error("Unexpected error processing class: {}", className, e);
      }
    }
  }

  /**
   * Loads a class by name
   */
  private static Class<?> loadClass(String packagePath, String className) throws ClassNotFoundException {
    return Class.forName(packagePath + "." + className);
  }

  /**
   * Checks if a class is a valid condition class
   */
  private static boolean isValidConditionClass(Class<?> clazz, Class<?> interfaceType) {
    return interfaceType.isAssignableFrom(clazz) &&
            !clazz.isInterface() &&
            !java.lang.reflect.Modifier.isAbstract(clazz.getModifiers());
  }

  /**
   * Gets a simplified class name for display
   */
  private static String getSimplifiedClassName(Class<?> clazz) {
    String simpleName = clazz.getSimpleName();
    if (simpleName.endsWith(RECORD_SUFFIX)) {
      simpleName = simpleName.substring(0, simpleName.length() - RECORD_SUFFIX.length());
    }
    return simpleName;
  }

  /**
   * Find and set label for a condition class using reflection
   */
  public static void findLabelForCondition(
          String conditionType,
          Class<?> conditionClass,
          Map<String, String> conditionLabels) {

    try {
      // Get all declared fields that might contain label information
      Field[] labelFields = conditionClass.getDeclaredFields();

      // Find the first field that matches our label criteria
      for (Field field : labelFields) {
        // Skip non-static fields
        if (!java.lang.reflect.Modifier.isStatic(field.getModifiers())) {
          continue;
        }

        // Check if field name indicates it's a label
        String fieldName = field.getName();
        if (!fieldName.contains("LABEL")) {
          continue;
        }

        // Try to extract the string value
        field.setAccessible(true);
        Object value = field.get(null);

        // Update the map if we found a string value
        if (value instanceof String) {
          conditionLabels.put(conditionType, (String)value);
          return; // Exit once we find a match
        }
      }

      // If we get here, no label field was found - map keeps the default value
    } catch (Exception e) {
      LoggingManager.LOGGER.warn("Error finding label for condition: " + conditionType, e);
    }
  }

  /**
   * Find and set parameter types for a condition class using reflection
   */
  public static void findParameterTypesForCondition(
          String conditionType,
          Class<?> conditionClass,
          Map<String, Class<?>[]> paramTypes) {

    try {
      Class<?>[] bestParamTypes = null;
      int maxParams = -1;

      for (Constructor<?> constructor : conditionClass.getDeclaredConstructors()) {
        int paramCount = constructor.getParameterTypes().length;
        if (paramCount > maxParams) {
          maxParams = paramCount;
          bestParamTypes = constructor.getParameterTypes();
        }
      }

      if (bestParamTypes != null) {
        paramTypes.put(conditionType, bestParamTypes);
      }
    } catch (Exception e) {
      LoggingManager.LOGGER.warn("Error finding parameter types for condition: " + conditionType, e);
    }
  }
}