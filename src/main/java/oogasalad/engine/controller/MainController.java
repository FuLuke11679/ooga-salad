package oogasalad.engine.controller;

import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import javafx.scene.Group;
import javafx.stage.Stage;
import oogasalad.authoring.controller.AuthoringController;
import oogasalad.authoring.model.AuthoringModel;
import oogasalad.authoring.view.AuthoringView;
import oogasalad.engine.LoggingManager;
import oogasalad.engine.config.ConfigModel;
import oogasalad.engine.config.EntityMapping;
import oogasalad.engine.config.TileMapParser;
import oogasalad.engine.input.GameInputManager;
import oogasalad.engine.model.EntityType;
import oogasalad.engine.model.GameMap;
import oogasalad.engine.model.GameState;
import oogasalad.engine.model.GameStateImpl;
import oogasalad.engine.model.api.GameMapFactory;
import oogasalad.engine.view.SplashScreenView;
import oogasalad.player.view.GameScreenView;
import oogasalad.player.view.GameView;

/**
 * The main controller of the game engine. This class controls the interactions between the model
 * and view and transitions between views for the game engine.
 *
 * @author Owen Jennings
 */
public class MainController {

  private final Group myRoot;
  private final Stage myStage;
  private final GameInputManager myInputManager;
  private final GameStateImpl myGameState;
  private int currentLevelIndex = 1;
  private ConfigModel fullConfigModel;
  private SplashScreenView mySplashScreenView = null;
  private GameScreenView myGameScreenView = null;
  private AuthoringView myAuthoringView = null;

  /**
   * Create a main controller for the program.
   *
   * @param stage The stage of the main application.
   * @param root  The root element of the main application.
   */
  public MainController(Stage stage, Group root) {
    myRoot = root;
    myStage = stage;
    myInputManager = new GameInputManager(stage.getScene(), myRoot);
    myGameState = new GameStateImpl(3);
    showSplashScreen();
  }

  /**
   * Show the splash screen view, if it is not already being displayed.
   */
  public void showSplashScreen() {
    if (mySplashScreenView == null) {
      mySplashScreenView = new SplashScreenView(this);
    }
    if (!myRoot.getChildren().contains(mySplashScreenView)) {
      myRoot.getChildren().add(mySplashScreenView);
    }
  }

  /**
   * Hide the splash screen view.
   */
  public void hideSplashScreen() {
    if (myRoot.getChildren().contains(mySplashScreenView)) {
      myRoot.getChildren().remove(mySplashScreenView);
    } else {
      LoggingManager.LOGGER.warn(
          "Attempted to hide the splash screen, even though it wasn't being displayed.");
    }
  }

  /**
   * Show the game player view if it is not already being displayed.
   */
  public void showGamePlayerView() {
    if (myGameScreenView == null) {
      myGameScreenView = new GameScreenView(this, myGameState);
    }
    if (!myRoot.getChildren().contains(myGameScreenView)) {
      myInputManager.getRoot().getChildren().add(myGameScreenView);
    }
  }

  /**
   * Show the authoring environment view if not already displayed
   */
  public void showAuthoringView() {
    if (myAuthoringView == null) {
      AuthoringModel model = new AuthoringModel();
      myAuthoringView = new AuthoringView();
      AuthoringController controller = new AuthoringController(model, myAuthoringView);
      myAuthoringView.setController(controller);
    }
    if (!myInputManager.getRoot().getChildren().contains(myAuthoringView)) {
      myInputManager.getRoot().getChildren().add(myAuthoringView);
    }
  }


  /**
   * Get the main stage of this controller.
   *
   * @return The stage associated with this controller.
   */
  public Stage getStage() {
    return myStage;
  }

  /**
   * Get the input manager initialized in MainController.
   */
  public GameInputManager getInputManager() {
    return myInputManager;
  }

  public void setConfigModel(ConfigModel configModel) {
    this.fullConfigModel = configModel;
  }

  public int getCurrentLevelIndex() {
    return currentLevelIndex;
  }
  public void loadNextLevel() {
    currentLevelIndex++;
    if (currentLevelIndex >= fullConfigModel.tiles().size()) {
      System.out.println("No more levels to load.");
      return;
    }
    try {
      GameMap nextMap = GameMapFactory.createGameMap(getInputManager(), fullConfigModel);
      String[] layout = fullConfigModel.tiles().get(currentLevelIndex).getLayout();

      Map<Integer, String> idToEntityType = fullConfigModel.entityMappings().stream()
          .collect(Collectors.toMap(EntityMapping::getId, EntityMapping::getEntity));

      Map<String, EntityType> templateMap = fullConfigModel.entityTypes().stream()
          .collect(Collectors.toMap(e -> e.name().toLowerCase(), Function.identity()));

      TileMapParser parser = new TileMapParser(idToEntityType);
      parser.parseTiles(layout, getInputManager(), nextMap, templateMap);

      GameView newView = new GameView(nextMap, getGameState());
      // TODO: replace old view in scene graph

    } catch (Exception e) {
      e.printStackTrace();
    }
  }

  private GameState getGameState() {
    return myGameState;
  }
}
