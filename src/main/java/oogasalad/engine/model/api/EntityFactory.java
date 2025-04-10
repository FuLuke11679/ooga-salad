package oogasalad.engine.model.api;

import oogasalad.engine.input.GameInputManager;
import oogasalad.engine.model.EntityPlacement;
import oogasalad.engine.model.EntityType;
import oogasalad.engine.model.GameMap;
import oogasalad.engine.model.entity.BasicEntity;
import oogasalad.engine.model.entity.BfsEntity;
import oogasalad.engine.model.entity.Entity;
import oogasalad.engine.model.entity.KeyboardControlledEntity;

/**
 * A factory design pattern used to create various entities.
 *
 * @author Jessica Chen
 */
public class EntityFactory {

  /**
   * Create an entity with the provided parameters.
   *
   * @param input    The input manager
   * @param data     The entity placement containing config and position
   * @param gameMap  The game map to place into
   * @return An Entity object.
   */
  public static Entity createEntity(GameInputManager input, EntityPlacement data, GameMap gameMap) {
    EntityType type = data.getType();
    String controlType = type.controlType() != null ? type.controlType().controlType() : null;

    if (controlType == null || controlType.equalsIgnoreCase("none")) {
      return new BasicEntity(data);
    }

    return createControlledEntity(controlType.toLowerCase(), input, data, gameMap);
  }

  private static boolean isBasicEntity(String controlType) {
    return controlType == null || controlType.isBlank() ||
        controlType.equalsIgnoreCase("wall") ||
        controlType.equalsIgnoreCase("dot");
  }

  private static Entity createControlledEntity(String controlType, GameInputManager input,
      EntityPlacement data, GameMap gameMap) {
    return switch (controlType) {
      case "keyboard" -> new KeyboardControlledEntity(input, data, gameMap);
      case "targetentity", "targetaheadofentity" -> new BfsEntity(data, gameMap);
      default -> throw new IllegalArgumentException("Unknown control name: " + controlType);
    };
  }
}