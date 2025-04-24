package oogasalad.authoring.view.gamesettings;

import oogasalad.engine.records.config.model.losecondition.LivesBasedConditionRecord;
import oogasalad.engine.records.config.model.losecondition.LoseConditionInterface;
import oogasalad.engine.records.config.model.wincondition.EntityBasedConditionRecord;
import oogasalad.engine.records.config.model.wincondition.SurviveForTimeConditionRecord;
import oogasalad.engine.records.config.model.wincondition.WinConditionInterface;
import oogasalad.engine.utility.LoggingManager;

import java.lang.reflect.Constructor;
import java.util.HashMap;
import java.util.Map;
import java.util.function.Function;

/**
 * Factory for creating condition objects from UI values.
 * Handles type conversion and constructor invocation.
 */
public class ConditionFactory {

    private final ConditionClassRegistry registry;

    // Type converters map
    private final Map<Class<?>, Function<String, Object>> typeConverters = new HashMap<>();

    /**
     * Create a new factory using the given registry
     */
    public ConditionFactory(ConditionClassRegistry registry) {
        this.registry = registry;

        // Initialize the type converters map
        initializeTypeConverters();
    }

    /**
     * Initialize type converters for different parameter types
     */
    private void initializeTypeConverters() {
        registerNumericConverters();
        registerBooleanConverters();
        registerStringConverter();
    }

    /**
     * Register converters for numeric types (int, double, long, float)
     */
    private void registerNumericConverters() {
        // Integer types
        typeConverters.put(int.class, value -> parseIntWithDefault(value, 5));
        typeConverters.put(Integer.class, value -> parseIntWithDefault(value, 5));

        // Double types
        typeConverters.put(double.class, value -> parseDoubleWithDefault(value, 1.0));
        typeConverters.put(Double.class, value -> parseDoubleWithDefault(value, 1.0));

        // Long types
        typeConverters.put(long.class, this::parseLong);
        typeConverters.put(Long.class, this::parseLong);

        // Float types
        typeConverters.put(float.class, this::parseFloat);
        typeConverters.put(Float.class, this::parseFloat);
    }

    /**
     * Register converters for boolean types
     */
    private void registerBooleanConverters() {
        typeConverters.put(boolean.class, Boolean::parseBoolean);
        typeConverters.put(Boolean.class, Boolean::parseBoolean);
    }

    /**
     * Register converter for string type
     */
    private void registerStringConverter() {
        typeConverters.put(String.class, value -> value.isEmpty() ? "dot" : value);
    }

    /**
     * Parse a Long value with default handling for exceptions
     */
    private Long parseLong(String value) {
        try {
            return Long.parseLong(value);
        } catch (NumberFormatException e) {
            return 0L;
        }
    }

    /**
     * Parse a Float value with default handling for exceptions
     */
    private Float parseFloat(String value) {
        try {
            return Float.parseFloat(value);
        } catch (NumberFormatException e) {
            return 0.0f;
        }
    }

    /**
     * Create a win condition instance from UI values
     *
     * @param typeName The condition type name
     * @param value The string value from the UI
     * @return A new win condition instance
     */
    public WinConditionInterface createWinCondition(String typeName, String value) {
        try {
            // Get the condition class from registry
            Class<?> conditionClass = registry.getWinConditionClass(typeName);
            if (conditionClass == null) {
                LoggingManager.LOGGER.warn("Win condition class not found for type: {}", typeName);
                return createDefaultWinCondition();
            }

            // Get parameter types
            Class<?>[] paramTypes = registry.getWinConditionParamTypes(typeName);

            // Create the instance
            return createConditionInstance(conditionClass, paramTypes, value);
        } catch (Exception e) {
            LoggingManager.LOGGER.error("Error creating win condition", e);
            return createDefaultWinCondition();
        }
    }

    /**
     * Create a lose condition instance from UI values
     *
     * @param typeName The condition type name
     * @param value The string value from the UI
     * @return A new lose condition instance
     */
    public LoseConditionInterface createLoseCondition(String typeName, String value) {
        try {
            // Get the condition class from registry
            Class<?> conditionClass = registry.getLoseConditionClass(typeName);
            if (conditionClass == null) {
                LoggingManager.LOGGER.warn("Lose condition class not found for type: {}", typeName);
                return createDefaultLoseCondition();
            }

            // Get parameter types
            Class<?>[] paramTypes = registry.getLoseConditionParamTypes(typeName);

            // Create the instance
            return createConditionInstance(conditionClass, paramTypes, value);
        } catch (Exception e) {
            LoggingManager.LOGGER.error("Error creating lose condition", e);
            return createDefaultLoseCondition();
        }
    }

    /**
     * Create a default win condition when other methods fail
     */
    private WinConditionInterface createDefaultWinCondition() {
        return new SurviveForTimeConditionRecord(5);
    }

    /**
     * Create a default lose condition when other methods fail
     */
    private LoseConditionInterface createDefaultLoseCondition() {
        return new LivesBasedConditionRecord();
    }

    /**
     * Generic method to create a condition instance with reflection
     *
     * @param conditionClass The class to instantiate
     * @param paramTypes Parameter types for the constructor
     * @param value The parameter value from the UI
     * @return A condition instance
     */
    @SuppressWarnings("unchecked")
    private <T> T createConditionInstance(
            Class<?> conditionClass,
            Class<?>[] paramTypes,
            String value) throws ReflectiveOperationException {

        // Handle different constructor patterns
        if (paramTypes.length == 0) {
            // No-arg constructor
            Constructor<?> constructor = conditionClass.getDeclaredConstructor();
            return (T) constructor.newInstance();
        } else if (paramTypes.length == 1) {
            // Single-arg constructor
            Constructor<?> constructor = conditionClass.getDeclaredConstructor(paramTypes[0]);

            // Convert the string value to the appropriate type
            Object parsedValue = convertStringToType(value, paramTypes[0]);

            // Create and return the instance
            return (T) constructor.newInstance(parsedValue);
        } else {
            // Multi-arg constructor - not supported in this implementation
            throw new UnsupportedOperationException("Multi-argument constructors not supported");
        }
    }

    /**
     * Convert a string value to the specified type
     * Uses the type converters map to find the appropriate converter
     */
    private Object convertStringToType(String value, Class<?> targetType) {
        // Get the converter for the target type
        Function<String, Object> converter = typeConverters.get(targetType);

        // If we have a converter, use it
        if (converter != null) {
            return converter.apply(value);
        }

        // Default case - just return the string value
        return value;
    }

    /**
     * Parse an integer with a default value if parsing fails
     */
    private int parseIntWithDefault(String value, int defaultValue) {
        try {
            return Integer.parseInt(value);
        } catch (NumberFormatException e) {
            return defaultValue;
        }
    }

    /**
     * Parse a double with a default value if parsing fails
     */
    private double parseDoubleWithDefault(String value, double defaultValue) {
        try {
            return Double.parseDouble(value);
        } catch (NumberFormatException e) {
            return defaultValue;
        }
    }
}