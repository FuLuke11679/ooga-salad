package oogasalad.player.view;

import java.util.ArrayList;
import java.util.List;
import oogasalad.engine.model.GameState;

public class DummyGameState implements GameState {

  private int score = 0;
  private int lives = 3;
  private final List<HUDComponent> hudComponents = new ArrayList<>();

  @Override
  public void updateScore(int delta) {
    score += delta;
  }

  @Override
  public int getScore() {
    return score;
  }

  @Override
  public void updateLives(int delta) {
    lives += delta;
  }

  @Override
  public int getLives() {
    return lives;
  }

  @Override
  public void saveState(String filePath) throws SaveFailedException {
    // Not implemented in dummy
  }

  @Override
  public void loadState(String filePath) throws LoadFailedException {
    // Not implemented in dummy
  }

  @Override
  public void addHudComponent(HudComponent component) {

  }

  @Override
  public List<HudComponent> getHudComponents() {
    return List.of();
  }

  @Override
  public void addHUDComponent(HUDComponent component) {
    hudComponents.add(component);
  }

  @Override
  public List<HUDComponent> getHUDComponents() {
    return hudComponents;
  }

  @Override
  public void resetState() {
    score = 0;
    lives = 3;
    hudComponents.clear();
  }
}
