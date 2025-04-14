package oogasalad.authoring.view;

import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import oogasalad.authoring.controller.AuthoringController;
import oogasalad.engine.model.EntityType;

import java.util.Map;
import java.util.Optional;

import oogasalad.engine.config.ModeConfig;

/**
 * View for editing a selected EntityType.
 *
 * @author Will He, Ishan Madan, Angela Predolac
 */
public class EntityTypeEditorView {

  private final VBox root;
  private final TextField typeField;
  private final ComboBox<String> controlTypeBox;
  private final VBox modeList;
  private final AuthoringController controller;
  private EntityType current;
  private Button addModeButton;
  private Button deleteEntityButton;

  /**
   * Edit parameters for an entityType
   *
   * @param controller Wires with model
   */
  public EntityTypeEditorView(AuthoringController controller) {
    this.controller = controller;

    root = new VBox();
    root.setSpacing(10);
    root.setPadding(new Insets(10));
    root.getStyleClass().add("entity-editor-view");

    typeField = new TextField();
    controlTypeBox = new ComboBox<>();
    // TODO: Remove hardcoded values
    controlTypeBox.getItems().addAll("Keyboard", "FollowMouse", "TargetEntity", "BFS");
    modeList = new VBox(5);

    addModeButton = new Button("+ Add Mode");
    addModeButton.setOnAction(e -> openAddModeDialog());

    deleteEntityButton = createDeleteEntityButton();

    HBox headerBox = new HBox(10);
    headerBox.setAlignment(Pos.CENTER_LEFT);

    VBox typeBox = new VBox(5);
    typeBox.getChildren().addAll(new Label("Entity Type:"), typeField);

    headerBox.getChildren().addAll(typeBox, deleteEntityButton);
    HBox.setHgrow(typeBox, Priority.ALWAYS);

    root.getChildren().addAll(
            headerBox,
            new Label("Control Strategy:"), controlTypeBox,
            new Label("Modes:"), modeList,
            addModeButton
    );
  }

  /**
   * Creates a delete button with proper styling and event handling
   *
   * @return the configured delete button
   */
  private Button createDeleteEntityButton() {
    Button deleteButton = new Button("Delete Entity");
    deleteButton.getStyleClass().add("delete-button");
    // Add a distinctive style for the delete button
    deleteButton.setStyle("-fx-background-color: #ff5252; -fx-text-fill: white;");
    deleteButton.setOnAction(e -> confirmAndDeleteEntity());
    return deleteButton;
  }

  /**
   * Deletes the current entity type from the model after confirmation.
   */
  private void confirmAndDeleteEntity() {
    if (current == null) {
      return;
    }

    String entityTypeName = current.type();
    Alert confirmDialog = new Alert(Alert.AlertType.CONFIRMATION);
    confirmDialog.setTitle("Delete Entity Type");
    confirmDialog.setHeaderText("Delete Entity Type: " + entityTypeName);
    confirmDialog.setContentText("Are you sure you want to delete this entity type? " +
            "This will also remove all placed instances of this entity from all levels.");

    Optional<ButtonType> result = confirmDialog.showAndWait();
    if (result.isPresent() && result.get() == ButtonType.OK) {
      deleteCurrentEntity(entityTypeName);
    }
  }

  /**
   * Performs the actual entity type deletion.
   *
   * @param entityTypeId The ID of the entity type to delete
   */
  private void deleteCurrentEntity(String entityTypeId) {
    try {
      // Step 1: Delete from model
      boolean success = controller.getModel().removeEntityType(entityTypeId);

      if (success) {
        // Step 2: Clear our state
        current = null;
        typeField.clear();
        controlTypeBox.setValue(null);
        modeList.getChildren().clear();

        // Step 3: Force this view to be hidden - BEFORE updating other UI components
        Platform.runLater(() -> {
          root.setVisible(false);

          // Step 4: Make sure any entity placement view is visible instead
          if (root.getParent() instanceof AnchorPane parentContainer) {
            for (Node node : parentContainer.getChildren()) {
              if (node != root) {
                node.setVisible(true);
              }
            }
          }

          // Step 5: Update UI components through the controller
          controller.handleEntityTypeDeleted(entityTypeId);

          // Step 6: Print confirmation to help debugging
          System.out.println("Entity type '" + entityTypeId + "' successfully deleted and UI updated");
        });
      } else {
        Alert alert = new Alert(Alert.AlertType.ERROR,
                "Failed to delete entity type: " + entityTypeId, ButtonType.OK);
        alert.showAndWait();
      }
    } catch (Exception e) {
      System.err.println("Error during entity deletion: " + e.getMessage());
      e.printStackTrace();

      Alert alert = new Alert(Alert.AlertType.ERROR,
              "Error during deletion: " + e.getMessage(), ButtonType.OK);
      alert.showAndWait();
    }
  }

  /**
   * Clears the internal state of the view.
   */
  private void clearViewState() {
    clearEditorView();
    current = null;
  }

  /**
   * Updates the UI components after successful entity deletion.
   */
  private void updateUIAfterDeletion() {
    // Hide this view immediately
    root.setVisible(false);

    // Find and update the parent container if present
    updateParentContainer();

    // Update UI components through the controller
    controller.updateEntitySelector();
    controller.updateCanvas();
  }

  /**
   * Updates the parent container to show the appropriate views.
   */
  private void updateParentContainer() {
    Parent parent = root.getParent();
    if (parent instanceof AnchorPane) {
      Platform.runLater(() -> {
        // Show other views in the same container
        for (Node node : ((AnchorPane) parent).getChildren()) {
          if (node != root) {
            node.setVisible(true);
          }
        }
      });
    }
  }

  /**
   * Clears all fields in the editor view
   */
  private void clearEditorView() {
    typeField.clear();
    controlTypeBox.setValue(null);
    modeList.getChildren().clear();
    current = null;
  }

  /**
   * Set's entity type
   *
   * @param type of type EntityType
   */
  public void setEntityType(EntityType type) {
    this.current = type;
    if (type == null) {
      return;
    }

    typeField.setText(type.type());
    typeField.setOnAction(e -> commitChanges());
    typeField.focusedProperty().addListener((obs, oldVal, newVal) -> {
      if (!newVal) {
        commitChanges(); // when field loses focus
      }
    });

    controlTypeBox.setValue(type.controlType());
    controlTypeBox.setOnAction(e -> commitChanges());

    modeList.getChildren().clear();
    for (Map.Entry<String, ModeConfig> entry : type.modes().entrySet()) {
      String modeName = entry.getKey();
      ModeConfig config = entry.getValue();
      Label label = new Label(modeName);
      Button editButton = new Button("Edit");
      editButton.setOnAction(e -> openEditModeDialog(modeName, config));
      modeList.getChildren().addAll(label, editButton);
    }
  }

  /**
   * Returns the root JavaFX node of this view
   *
   * @return the root node
   */
  public Parent getRoot() {
    return root;
  }

  private void commitChanges() {
    if (current != null) {
      EntityType newEntity = new EntityType(typeField.getText(), controlTypeBox.getValue(), current.effect(),
          current.modes(), current.blocks(), current.strategyConfig());
      controller.getModel().updateEntityType(current.type(), newEntity);

      controller.updateEntitySelector(); // refresh tile labels if needed
      current = newEntity;
    }
  }

  private void openAddModeDialog() {
    ModeEditorDialog dialog = new ModeEditorDialog();
    dialog.showAndWait().ifPresent(config -> {
      String modeName = config.name();
      if (!modeName.isEmpty() && !current.modes().containsKey(modeName)) {
        current.modes().put(modeName, config);
        setEntityType(current);
      } else {
        showError("Invalid or duplicate mode name.");
      }
    });
  }

  private void openEditModeDialog(String modeName, ModeConfig oldConfig) {
    ModeEditorDialog dialog = new ModeEditorDialog(oldConfig);
    dialog.showAndWait().ifPresent(newConfig -> {
      if (!modeName.equals(newConfig.name())) {
        // Mode name changed → remove old key and insert new one
        current.modes().remove(modeName);
      }
      current.modes().put(newConfig.name(), newConfig);
      setEntityType(current);
      controller.updateEntitySelector();
      controller.updateCanvas();
    });
  }

  private void showError(String msg) {
    Alert alert = new Alert(Alert.AlertType.ERROR, msg, ButtonType.OK);
    alert.showAndWait();
  }


}
