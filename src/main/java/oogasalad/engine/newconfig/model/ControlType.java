package oogasalad.engine.newconfig.model;

import java.util.Map;

public record ControlType(
    String controlType,
    Map<String, Object> controlTypeConfig
) {}
