package oogasalad.player.view;

import static org.junit.jupiter.api.Assertions.*;

import javafx.embed.swing.JFXPanel;
import oogasalad.engine.model.DummyGameMap;
import oogasalad.engine.model.DummyGameState;
import oogasalad.engine.model.GameMap;
import oogasalad.engine.model.GameState;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class GameViewTest {

  private GameView gameView;

  @BeforeEach
  void setUp() {
    // ✅ Required for JavaFX to initialize toolkit
    new JFXPanel();

    GameMap mockMap = new DummyGameMap();        // Your stub
    GameState mockState = new DummyGameState();  // Your stub
    gameView = new GameView(mockMap, mockState);
  }

  @Test
  void pauseGameDoesNotThrow() {
    assertDoesNotThrow(() -> gameView.pauseGame(), "pauseGame should not throw any exceptions");
  }

  @Test
  void resumeGameDoesNotThrow() {
    assertDoesNotThrow(() -> gameView.resumeGame(), "resumeGame should not throw any exceptions");
  }
}
