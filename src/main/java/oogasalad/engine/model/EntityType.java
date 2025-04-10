package oogasalad.engine.model;

import java.util.List;
import java.util.Map;
import oogasalad.engine.config.ModeConfig;
import oogasalad.engine.newconfig.model.ControlType;

/**
 * A record storing key information about an Entity name. This record maps the string name name of
 * an Entity to strings representing its various design strategies associated with it.
 *
 * @author Will He, Owen Jennings
 */
public record EntityType(
    String name,
    ControlType controlType,  // now uses full config
    String effect,
    Map<String, ModeConfig> modes,
    List<String> blocks,
    Map<String, Object> strategyConfig
) {}
