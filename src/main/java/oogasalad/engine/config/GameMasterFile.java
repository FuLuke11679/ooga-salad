package oogasalad.engine.config;

import java.util.List;
import oogasalad.engine.model.GameSettings;
import oogasalad.engine.model.MetaData;
import oogasalad.engine.newconfig.model.Level;

/**
 * Wrapper class to deserialize the master gameConfig.json.
 */
public class GameMasterFile {

  private MetaData metadata;
  private GameSettings defaultSettings;
  private List<Level> levels;

  public MetaData metadata() {
    return metadata;
  }

  public GameSettings defaultSettings() {
    return defaultSettings;
  }

  public List<Level> levels() {
    return levels;
  }

  public void setMetadata(MetaData metadata) {
    this.metadata = metadata;
  }

  public void setDefaultSettings(GameSettings defaultSettings) {
    this.defaultSettings = defaultSettings;
  }

  public void setLevels(List<Level> levels) {
    this.levels = levels;
  }
}
