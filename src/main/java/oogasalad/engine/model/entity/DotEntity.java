package oogasalad.engine.model.entity;

import oogasalad.engine.model.EntityData;

public class DotEntity extends Entity {
  public DotEntity(EntityData entityData) {
    super(entityData);
  }

  @Override
  public void update() {
    // Intentionally does nothing because it is static
  }
}