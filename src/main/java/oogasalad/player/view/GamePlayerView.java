package oogasalad.player.view;

import static oogasalad.engine.config.GameConfig.WIDTH;

import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import javafx.scene.control.Label;
import javafx.scene.layout.StackPane;
import oogasalad.engine.LoggingManager;
import oogasalad.engine.config.ConfigException;
import oogasalad.engine.config.ConfigModel;
import oogasalad.engine.config.EntityMapping;
import oogasalad.engine.config.JsonConfigParser;
import oogasalad.engine.config.TileMapParser;
import oogasalad.engine.controller.MainController;
import oogasalad.engine.model.GameMap;
import oogasalad.engine.model.GameState;
import oogasalad.engine.model.EntityType;
import oogasalad.engine.model.api.GameMapFactory;
import oogasalad.engine.model.exceptions.InvalidPositionException;

/**
 * The view that displays only the game grid.
 * Dynamically loads entities from numeric tile layout and config-defined entity mappings.
 *
 * Uses levelIndex to support multi-level loading.
 *
 * @author Owen Jennings
 */
public class GamePlayerView extends StackPane {

  private final MainController myMainController;
  private final GameState myGameState;

  /**
   * Create the Game Player View for a specific level index.
   *
   * @param controller  The game controller
   * @param gameState   The game state object
   * @param levelIndex  Index of the level to load
   */
  public GamePlayerView(MainController controller, GameState gameState, int levelIndex) {
    super();
    myMainController = controller;
    myGameState = gameState;

    this.setPrefWidth(WIDTH);
    this.getStyleClass().add("game-player-view");

    createLevel(levelIndex);
  }

  private void createLevel(int levelIndex) {
    JsonConfigParser configParser = new JsonConfigParser();
    ConfigModel configModel;

    try {
      configModel = configParser.loadFromFile("data/games/BasicPacMan/gameConfig.json");
      myMainController.setConfigModel(configModel);
    } catch (ConfigException e) {
      LoggingManager.LOGGER.warn("Failed to load configuration file: ", e);
      return;
    }

    if (configModel == null || configModel.tiles() == null || configModel.tiles().isEmpty()) {
      System.out.println("No tile layouts found in config model.");
      return;
    }

    if (levelIndex >= configModel.tiles().size()) {
      System.out.println("Invalid level index: " + levelIndex);
      return;
    }

    GameMap gameMap;
    try {
      gameMap = GameMapFactory.createGameMap(myMainController.getInputManager(), configModel);
      parseTilesToGameMap(configModel, gameMap, levelIndex);
    } catch (InvalidPositionException e) {
      LoggingManager.LOGGER.warn("Failed to create or populate GameMap: ", e);
      return;
    }

    GameView gameView = new GameView(gameMap, myGameState);
    this.getChildren().clear();
    this.getChildren().add(gameView);
  }

  /**
   * Parses tile layout from config and adds entities to the game map.
   *
   * @param configModel the loaded config data
   * @param gameMap     the game map to populate
   * @param levelIndex  index of the level to extract layout for
   * @throws InvalidPositionException if an entity cannot be added to the map
   */
  private void parseTilesToGameMap(ConfigModel configModel, GameMap gameMap, int levelIndex)
      throws InvalidPositionException {

    String[] layout = configModel.tiles().get(levelIndex).getLayout();

    System.out.println("Parsing layout for level " + levelIndex + " with " + layout.length + " rows.");
    System.out.println("EntityMappings count: " + configModel.entityMappings().size());
    System.out.println("EntityTypes count: " + configModel.entityTypes().size());

    Map<Integer, String> idToEntityType = configModel.entityMappings().stream()
        .collect(Collectors.toMap(EntityMapping::getId, EntityMapping::getEntity));

    Map<String, EntityType> templateMap = configModel.entityTypes().stream()
        .collect(Collectors.toMap(e -> e.type().toLowerCase(), Function.identity()));

    TileMapParser parser = new TileMapParser(idToEntityType);
    parser.parseTiles(layout, myMainController.getInputManager(), gameMap, templateMap);
  }
}
