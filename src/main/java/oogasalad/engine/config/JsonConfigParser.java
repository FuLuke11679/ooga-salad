package oogasalad.engine.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.File;
import java.io.IOException;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;
import oogasalad.engine.config.api.ConfigParser;
import oogasalad.engine.model.*;
import oogasalad.engine.newconfig.model.Level;

public class JsonConfigParser implements ConfigParser {

  private static final String DATA_PATH = "data/games/BasicPacMan/";
  private final ObjectMapper mapper = new ObjectMapper();

  @Override
  public ConfigModel loadFromFile(String filepath) throws ConfigException {
    try {
      // Step 1: Load the master config
      File file = new File(filepath);
      GameMasterFile masterConfig = mapper.readValue(file, GameMasterFile.class);

      // Step 2: Load all entity types (core/entities/*.json or however you handle this)
      List<EntityType> entityTypes = loadAllEntityTypes();

      // Step 3: Resolve entity placements per level
      List<Tiles> levelTiles = new ArrayList<>();
      List<EntityMapping> allMappings = new ArrayList<>();

      for (Level level : masterConfig.levels()) {
        String levelFile = "data/games/BasicPacMan/core/maps/" + level.levelMap() + ".json";
        LevelFile levelData = mapper.readValue(new File(levelFile), LevelFile.class);

        String[] layout = levelData.getLayout().toArray(new String[0]);
        List<EntityMapping> entityMappings = levelData.getEntityMappings();

        levelTiles.add(new Tiles(layout));
        allMappings.addAll(entityMappings); // You could also store per-level if needed
      }

      return new ConfigModel(
          masterConfig.metadata(),
          masterConfig.defaultSettings(),
          entityTypes,
          new ArrayList<>(), // Empty placements — handled at runtime via TileMapParser
          new ArrayList<>(), // CollisionRules
          masterConfig.defaultSettings().winCondition(),
          levelTiles,
          allMappings
      );

    } catch (IOException e) {
      throw new ConfigException("Failed to parse config file: " + filepath, e);
    }
  }

  private List<EntityType> loadAllEntityTypes() {
    List<EntityType> types = new ArrayList<>();
    File entityFolder = new File("data/games/BasicPacMan/core/entities");

    if (!entityFolder.exists() || !entityFolder.isDirectory()) {
      System.out.println("Entity folder not found!");
      return types;
    }

    for (File file : Objects.requireNonNull(entityFolder.listFiles())) {
      if (file.getName().endsWith(".json")) {
        try {
          EntityTypeWrapper wrapper = mapper.readValue(file, EntityTypeWrapper.class);
          types.add(wrapper.getEntityType());
        } catch (IOException e) {
          System.out.println("Failed to load entity: " + file.getName());
          e.printStackTrace();
        }
      }
    }

    return types;
  }

  public void resolveEntityTypes(ConfigModel config) {
    Map<String, EntityType> typeMap = config.entityTypes().stream()
        .collect(Collectors.toMap(EntityType::name, Function.identity()));

    for (EntityPlacement placement : config.entityPlacements()) {
      EntityType matchedType = typeMap.get(placement.getTypeString());
      if (matchedType == null) {
        throw new IllegalArgumentException("Unknown entity name: " + placement.getType());
      }
      placement.setResolvedEntityType(matchedType);
    }
  }
}
