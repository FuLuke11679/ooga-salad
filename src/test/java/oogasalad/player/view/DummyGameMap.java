package oogasalad.player.view;

import java.util.*;
import oogasalad.engine.model.EntityPlacement;
import oogasalad.engine.model.EntityType;
import oogasalad.engine.model.GameMap;
import oogasalad.engine.model.entity.BasicEntity;
import oogasalad.engine.model.entity.Entity;
import oogasalad.engine.model.entity.KeyboardControlledEntity;
import oogasalad.engine.model.exceptions.EntityNotFoundException;
import oogasalad.engine.model.exceptions.InvalidPositionException;

public class DummyGameMap implements GameMap {

  private final List<Entity> entities = new ArrayList<>();
  private final Entity testEntity;

  public DummyGameMap() {
    // Optional: You can inject a stubbed entity here
    testEntity = new BasicEntity(new EntityPlacement(new EntityType("Dummy"), 0, 0));
    entities.add(testEntity);
  }

  @Override
  public void addEntity(Entity entity) throws InvalidPositionException {
    entities.add(entity);
  }

  @Override
  public void removeEntity(Entity entity) throws EntityNotFoundException {
    if (!entities.remove(entity)) {
      throw new EntityNotFoundException("Entity not found");
    }
  }

  @Override
  public Optional<Entity> getEntityAt(int x, int y) {
    return entities.stream()
        .filter(e -> (int) e.getEntityPlacement().getX() == x &&
            (int) e.getEntityPlacement().getY() == y)
        .findFirst();
  }

  @Override
  public Iterator<Entity> iterator() {
    return entities.iterator();
  }

  @Override
  public int getWidth() {
    return 10; // Arbitrary size for testing
  }

  @Override
  public int getHeight() {
    return 10;
  }

  @Override
  public void update() {
    for (Entity entity : entities) {
      entity.update(); // Should not crash for DummyEntity
    }
  }

  public Entity getTestEntity() {
    return testEntity;
  }
}
