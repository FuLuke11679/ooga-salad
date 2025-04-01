package oogasalad.engine.model.entity;

import oogasalad.engine.model.EntityData;

public class BlockingEntity extends Entity {
  public BlockingEntity(EntityData entityData) {
    super(entityData);
  }

  @Override
  public void update() {
    // Intentionally does nothing because it is static
  }


}
