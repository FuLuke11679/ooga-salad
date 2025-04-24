package oogasalad.authoring.view.gamesettings;

import oogasalad.engine.records.config.model.losecondition.LivesBasedConditionRecord;
import oogasalad.engine.records.config.model.losecondition.LoseConditionInterface;
import oogasalad.engine.records.config.model.wincondition.EntityBasedConditionRecord;
import oogasalad.engine.records.config.model.wincondition.SurviveForTimeConditionRecord;
import oogasalad.engine.records.config.model.wincondition.WinConditionInterface;
import oogasalad.engine.utility.LoggingManager;

import java.lang.reflect.Constructor;

/**
 * Factory for creating condition objects from UI values.
 * Handles type conversion and constructor invocation.
 * @author Angela Predolac
 */
public class ConditionFactory {

    private final ConditionClassRegistry registry;

    /**
     * Create a new factory using the given registry
     */
    public ConditionFactory(ConditionClassRegistry registry) {
        this.registry = registry;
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
     */
    private static Object convertStringToType(String value, Class<?> targetType) {
        // Handle numeric types
        if (isNumericType(targetType)) {
            return convertToNumericType(value, targetType);
        }

        // Handle boolean type
        if (targetType == boolean.class || targetType == Boolean.class) {
            return Boolean.parseBoolean(value);
        }

        // Handle String type with default values for empty strings
        if (targetType == String.class) {
            return value.isEmpty() ? "dot" : value;
        }

        // Default case - just return the string value
        return value;
    }

    /**
     * Check if the type is numeric
     */
    private static boolean isNumericType(Class<?> type) {
        return type == int.class || type == Integer.class ||
                type == double.class || type == Double.class ||
                type == long.class || type == Long.class ||
                type == float.class || type == Float.class;
    }

    /**
     * Convert string to the appropriate numeric type
     */
    private static Object convertToNumericType(String value, Class<?> type) {
        // Handle each numeric type
        if (type == int.class || type == Integer.class) {
            return parseIntWithDefault(value, 5);
        }

        if (type == double.class || type == Double.class) {
            return parseDoubleWithDefault(value, 1.0);
        }

        if (type == long.class || type == Long.class) {
            try {
                return Long.parseLong(value);
            } catch (NumberFormatException e) {
                return 0L;
            }
        }

        if (type == float.class || type == Float.class) {
            try {
                return Float.parseFloat(value);
            } catch (NumberFormatException e) {
                return 0.0f;
            }
        }

        // Should never get here if isNumericType is used properly
        return 0;
    }

    /**
     * Parse an integer with a default value if parsing fails
     */
    private static int parseIntWithDefault(String value, int defaultValue) {
        try {
            return Integer.parseInt(value);
        } catch (NumberFormatException e) {
            return defaultValue;
        }
    }

    /**
     * Parse a double with a default value if parsing fails
     */
    private static double parseDoubleWithDefault(String value, double defaultValue) {
        try {
            return Double.parseDouble(value);
        } catch (NumberFormatException e) {
            return defaultValue;
        }
    }
}
