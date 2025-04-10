package oogasalad.engine.config;

import java.util.List;
import oogasalad.engine.newconfig.model.Level;

public class LevelFile {
  private LevelSettings settings;
  private List<String> layout;
  private List<EntityMapping> entityMappings;

  public LevelSettings getSettings() {
    return settings;
  }

  public void setSettings(LevelSettings settings) {
    this.settings = settings;
  }

  public List<String> getLayout() {
    return layout;
  }

  public void setLayout(List<String> layout) {
    this.layout = layout;
  }

  public List<EntityMapping> getEntityMappings() {
    return entityMappings;
  }

  public void setEntityMappings(List<EntityMapping> entityMappings) {
    this.entityMappings = entityMappings;
  }
}
