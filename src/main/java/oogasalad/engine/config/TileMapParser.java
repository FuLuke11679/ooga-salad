package oogasalad.engine.config;

import java.util.HashMap;
import java.util.Map;
import oogasalad.engine.input.GameInputManager;
import oogasalad.engine.model.EntityPlacement;
import oogasalad.engine.model.EntityType;
import oogasalad.engine.model.GameMap;
import oogasalad.engine.model.api.EntityFactory;
import oogasalad.engine.model.entity.Entity;
import oogasalad.engine.model.exceptions.InvalidPositionException;

/**
 * The {@code TileMapParser} class is responsible for converting a tile-based layout from a config
 * file into concrete game entities and placing them on the GameMap.
 *
 * <p>This class uses numeric tile identifiers defined in a layout array and matches them to
 * {@code EntityType} instances using a provided entity mapping.</p>
 *
 * <p>Example usage:
 * <pre>
 * TileMapParser parser = new TileMapParser(idToTypeMap);
 * parser.parseTiles(layout, inputManager, gameMap, entityTypes);
 * </pre>
 * </p>
 *
 * @author Luke Fu
 */
public class TileMapParser {

  private final Map<Integer, String> idToEntityType;

  /**
   * Constructs a TileMapParser using the given mapping from tile ID to entity name name.
   *
   * @param idToEntityType a map of tile ID (as defined in the layout) to entity name names
   */
  public TileMapParser(Map<Integer, String> idToEntityType) {
    this.idToEntityType = idToEntityType;
  }

  /**
   * Parses the tile layout and adds corresponding entities to the GameMap.
   *
   * @param layout     the tile layout as a string array of space-separated integers
   * @param input      the input manager for handling player control
   * @param gameMap    the GameMap to populate with entities
   * @param entityTypes map of lowercase entity name name to corresponding EntityType
   * @throws InvalidPositionException if an entity cannot be added to the map
   */
  public void parseTiles(String[] layout,
      GameInputManager input,
      GameMap gameMap,
      Map<String, EntityType> entityTypes) throws InvalidPositionException {

    for (int y = 0; y < layout.length; y++) {
      String[] row = layout[y].trim().split(" ");
      for (int x = 0; x < row.length; x++) {
        int id = Integer.parseInt(row[x]);
        String typeName = idToEntityType.get(id);
        if (typeName == null) continue;

        EntityType type = entityTypes.get(typeName.toLowerCase());
        if (type == null) continue;

        EntityPlacement placement = new EntityPlacement(type, x, y, "Default");
        Entity entity = EntityFactory.createEntity(input, placement, gameMap);
        gameMap.addEntity(entity);
      }
    }
  }
}
