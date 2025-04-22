package oogasalad.player.model.save;

import oogasalad.engine.records.config.ConfigModelRecord;
import oogasalad.engine.records.config.model.SaveConfigRecord;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

/**
 * Handles saving and loading game progress within a session.
 */
public class GameSessionManager {

  private SaveConfigRecord saveConfig;
  private final String saveName;

  public GameSessionManager(String saveName) {
    this.saveName = saveName;
  }

  public void startNewSession(ConfigModelRecord configModel) {
    List<Integer> defaultOrder = new ArrayList<>();
    for (int i = 0; i < configModel.levels().size(); i++) {
      defaultOrder.add(i);
    }
    saveConfig = new SaveConfigRecord(
        saveName,
        0,
        new ArrayList<>(),
        configModel.settings().startingLives(),
        0,  // start with 0 highScore
        defaultOrder
    );
    save();
  }

  public void loadExistingSession() throws IOException {
    saveConfig = SaveManager.loadGame(saveName);
  }

  public void save() {
    try {
      SaveManager.saveGame(saveConfig);
    } catch (IOException e) {
      e.printStackTrace();
    }
  }

  public void resetSession(ConfigModelRecord configModel) {
    startNewSession(configModel);
  }

  // === GETTERS and UPDATERS ===
  public int getCurrentLevel() {
    return saveConfig.currentLevel();
  }

  public int getLives() {
    return saveConfig.lives();
  }

  public int getHighScore() {
    return saveConfig.highScore();
  }

  public List<Integer> getLevelOrder() {
    return saveConfig.levelOrder();
  }

  public void loseLife() {
    saveConfig = new SaveConfigRecord(
        saveConfig.saveName(),
        saveConfig.currentLevel(),
        saveConfig.scores(),
        saveConfig.lives() - 1,
        saveConfig.highScore(),
        saveConfig.levelOrder()
    );
    save();
  }

  public void advanceLevel() {
    saveConfig = new SaveConfigRecord(
        saveConfig.saveName(),
        saveConfig.currentLevel() + 1,
        saveConfig.scores(),
        saveConfig.lives(),
        saveConfig.highScore(),
        saveConfig.levelOrder()
    );
    save();
  }

  /**
   * Call this when player's score is updated during play
   * @param newScore the current session's score
   */
  public void updateHighScoreIfNeeded(int newScore) {
    if (newScore > saveConfig.highScore()) {
      saveConfig = new SaveConfigRecord(
          saveConfig.saveName(),
          saveConfig.currentLevel(),
          saveConfig.scores(),
          saveConfig.lives(),
          newScore, // update to new high score
          saveConfig.levelOrder()
      );
      save();
    }
  }
}
