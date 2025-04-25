package oogasalad.player.view;

import static oogasalad.engine.utility.constants.GameConfig.WIDTH;

import javafx.scene.layout.StackPane;
import oogasalad.engine.config.JsonConfigParser;
import oogasalad.engine.controller.MainController;
import oogasalad.engine.exceptions.ConfigException;
import oogasalad.engine.records.GameContextRecord;
import oogasalad.engine.records.config.ConfigModelRecord;
import oogasalad.engine.records.config.model.SaveConfigRecord;
import oogasalad.engine.utility.LoggingManager;
import oogasalad.player.controller.LevelController;
import oogasalad.player.model.GameStateInterface;

/**
 * The view that displays only the game grid.
 *
 * @author Owen Jennings
 */
public class GamePlayerView {

  private final String gameFolderPath;
  private final StackPane myPane;
  private final MainController myMainController;
  private final GameStateInterface myGameState;
  private final boolean isRandomized;
  private GameView myGameView;
  private ConfigModelRecord myConfigModel = null;
  private SaveConfigRecord mySaveConfig;


  /**
   * Constructs a GamePlayerView object that represents the visual interface for the game player.
   *
   * @param controller     the main controller that manages the game logic and interactions
   * @param gameState      the current state of the game, providing access to game data
   * @param gameFolderPath the name of the folder containing game-specific resources
   * @param randomized     a flag indicating whether the game is randomized
   */
  public GamePlayerView(MainController controller, GameStateInterface gameState,
      String gameFolderPath, boolean randomized) {
    myPane = new StackPane();
    myMainController = controller;
    myGameState = gameState;
    this.isRandomized = randomized;
    this.gameFolderPath = gameFolderPath;

    myPane.setPrefWidth(WIDTH);
    myPane.getStyleClass().add("game-player-view");

    createMap();
  }

  /**
   * Get the root stack pane that is used to display elements in the view.
   *
   * @return A StackPane JavaFX object that is added to for this view.
   */
  public StackPane getPane() {
    return myPane;
  }

  private void createMap() {
    loadConfigFromFile();
    loadGameViewFromConfig();
    myPane.getChildren().add(myGameView.getRoot());
    updateGameStateFromConfigurationFile();
  }

  private void updateGameStateFromConfigurationFile() {
    myGameState.resetState();
    myGameState.updateLives(myConfigModel.settings().startingLives());
    myGameState.updateScore(myConfigModel.settings().initialScore());
  }

  private void loadConfigFromFile() {
    JsonConfigParser configParser = new JsonConfigParser();
    try {
      myConfigModel = configParser.loadFromFile(gameFolderPath + "/gameConfig.json");
    } catch (ConfigException e) {
      LoggingManager.LOGGER.warn("Failed to reload updated config", e);
    }
  }

  private void loadGameViewFromConfig() {
    LevelController levelController = new LevelController(myMainController, myConfigModel,
        isRandomized);
    if (levelController.getCurrentLevelMap() != null) {
      myGameView = new GameView(
          new GameContextRecord(levelController.getCurrentLevelMap(), myGameState),
          myConfigModel, levelController.getCurrentLevelIndex(),
          (gameFolderPath + "/"));

      myGameView.setNextLevelAction(() -> loadNextLevel(levelController));
      myGameView.setResetAction(() -> resetGame(levelController));
    }
  }

  private void resetGame(LevelController levelController) {
    myPane.getChildren().clear();
    myGameState.resetTimeElapsed();
    levelController.resetAndUpdateConfig();
    loadConfigFromFile();
    updateGameStateFromConfigurationFile();
    loadGameViewFromConfig();
    myPane.getChildren().add(myGameView.getRoot());
  }

  private void loadNextLevel(LevelController levelController) {
    if (levelController.hasNextLevel()) {
      levelController.incrementAndUpdateConfig();
      myPane.getChildren().clear();
      loadConfigFromFile();
      loadGameViewFromConfig();
      myPane.getChildren().add(myGameView.getRoot());
    } else {
      LoggingManager.LOGGER.info("No more levels to load.");
    }
  }

  /**
   * Returns privately stored GameView.
   */
  public GameView getGameView() {
    return myGameView;
  }
}
