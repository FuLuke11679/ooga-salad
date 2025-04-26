package oogasalad.authoring.view.gamesettings;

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
import oogasalad.authoring.view.CollisionRuleEditorView;
import oogasalad.authoring.view.gamesettings.util.ConditionUtils;
import oogasalad.authoring.view.gamesettings.util.ReflectionUtils;
import oogasalad.authoring.view.gamesettings.util.UIFactory;
import oogasalad.engine.records.config.model.SettingsRecord;
import oogasalad.engine.records.config.model.losecondition.LivesBasedConditionRecord;
import oogasalad.engine.records.config.model.losecondition.LoseConditionInterface;
import oogasalad.engine.records.config.model.wincondition.SurviveForTimeConditionRecord;
import oogasalad.engine.records.config.model.wincondition.WinConditionInterface;
import oogasalad.engine.utility.LanguageManager;
import oogasalad.engine.utility.LoggingManager;

import java.util.HashMap;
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

  // Condition type constants
  private static final String SURVIVE_FOR_TIME_TYPE = "SurviveForTime";
  private static final String ENTITY_BASED_TYPE = "EntityBased";
  private static final String LIVES_BASED_TYPE = "LivesBased";

  // Message key constants
  private static final String SURVIVE_TIME_MESSAGE_KEY = "SURVIVE_TIME_SECONDS";
  private static final String ENTITY_TYPE_MESSAGE_KEY = "ENTITY_TYPE";
  private static final String LIVES_REMAINING_MESSAGE_KEY = "LIVES_REMAINING";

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
    applyDefaultLabelIfMissing(conditionLabels, SURVIVE_FOR_TIME_TYPE , SURVIVE_TIME_MESSAGE_KEY);
    applyDefaultLabelIfMissing(conditionLabels, ENTITY_BASED_TYPE, ENTITY_TYPE_MESSAGE_KEY);
    applyDefaultLabelIfMissing(conditionLabels, LIVES_BASED_TYPE, LIVES_REMAINING_MESSAGE_KEY);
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

      winConditionClasses.put(SURVIVE_FOR_TIME_TYPE, surviveForTimeClass);
      winConditionClasses.put(ENTITY_BASED_TYPE, entityBasedClass);

      // Setup parameter types
      winConditionParamTypes.put(SURVIVE_FOR_TIME_TYPE, new Class<?>[] { int.class });
      winConditionParamTypes.put(ENTITY_BASED_TYPE, new Class<?>[] { String.class });

      // Setup labels
      winConditionLabels.put(SURVIVE_FOR_TIME_TYPE, LanguageManager.getMessage(SURVIVE_TIME_MESSAGE_KEY));
      winConditionLabels.put(ENTITY_BASED_TYPE, LanguageManager.getMessage(ENTITY_TYPE_MESSAGE_KEY));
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
      loseConditionClasses.put(LIVES_BASED_TYPE, livesBasedClass);

      // Setup parameter types
      loseConditionParamTypes.put(LIVES_BASED_TYPE, new Class<?>[] {});

      // Setup labels
      loseConditionLabels.put(LIVES_BASED_TYPE, LanguageManager.getMessage(LIVES_REMAINING_MESSAGE_KEY));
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