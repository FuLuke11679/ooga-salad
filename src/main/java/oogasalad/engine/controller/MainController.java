package oogasalad.engine.controller;

import javafx.scene.Group;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;
import oogasalad.authoring.controller.AuthoringController;
import oogasalad.authoring.model.AuthoringModel;
import oogasalad.authoring.view.AuthoringView;
import oogasalad.engine.LoggingManager;
import oogasalad.engine.input.GameInputManager;
import oogasalad.engine.model.GameStateImpl;
import oogasalad.engine.view.SplashScreenView;
import oogasalad.player.view.GameScreenView;
import oogasalad.player.view.GameTypeSelectionFactory;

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
      myInputManager.getRoot().getChildren().add(myAuthoringView.getNode());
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

  public void showGameTypeSelectionView() {
    VBox view = GameTypeSelectionFactory.createView(this);
    myRoot.getChildren().add(view);
  }

  public void startGameWithConfig(String configPath) {
    myGameState.resetState();
    GameScreenView gameScreenView = new GameScreenView(this, myGameState, configPath);
    myInputManager.getRoot().getChildren().add(gameScreenView);
  }

}
