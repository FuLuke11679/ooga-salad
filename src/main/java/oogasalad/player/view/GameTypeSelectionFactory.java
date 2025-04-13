package oogasalad.player.view;

import java.util.List;
import javafx.event.ActionEvent;
import javafx.event.EventHandler;
import javafx.scene.layout.VBox;
import oogasalad.engine.controller.MainController;
import oogasalad.engine.view.components.Vmenu;

/**
 * Factory class to create a VBox representing the game type selection screen.
 */
public class GameTypeSelectionFactory {

  /**
   * Creates and returns a VBox that allows user to select from multiple saved game types.
   *
   * @param controller the MainController that handles scene transitions
   * @return a VBox with buttons for each game type
   */
  public static VBox createView(MainController controller) {
    VBox container = new VBox();
    container.getStyleClass().add("game-type-selection-view");

    List<String> gameOptions = List.of("Basic Pacman", "Ghost Chase", "Time Trial");
    List<EventHandler<ActionEvent>> actions = List.of(
        e -> controller.startGameWithConfig("data/games/BasicPacMan/gameConfig.json"),
        e -> controller.startGameWithConfig("data/games/GhostChase/gameConfig.json"),
        e -> controller.startGameWithConfig("data/games/TimeTrial/gameConfig.json")
    );

    Vmenu gameMenu = new Vmenu(gameOptions, actions);
    container.getChildren().add(gameMenu);
    return container;
  }
}
