package oogasalad.authoring.view.gamesettings;

import oogasalad.engine.utility.LanguageManager;
import oogasalad.engine.utility.LoggingManager;

import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;

/**
 * Utility class for extracting metadata from condition classes.
 * Uses reflection to find labels, parameter types, and other metadata.
 * @author Angela Predolac
 */
public class ConditionMetadataExtractor {

    private static final String LABEL_INDICATOR = "LABEL";
    private static final String DEFAULT_SUFFIX = "_VALUE";

    /**
     * Extract a human-readable label from a condition class
     *
     * @param conditionType The name of the condition type
     * @param conditionClass The class to extract the label from
     * @return A human-readable label
     */
    public static String extractLabel(String conditionType, Class<?> conditionClass) {
        // First try to find a label field in the class
        String extractedLabel = findLabelField(conditionClass);
        if (!extractedLabel.isEmpty()) {
            return extractedLabel;
        }

        // If no label field found, try to get a default from language manager
        String defaultLabel = getDefaultLabel(conditionType);
        if (!defaultLabel.isEmpty()) {
            return defaultLabel;
        }

        // Last resort: use the condition type name + " Value"
        return conditionType + " Value";
    }

    /**
     * Try to find a label field in the class
     *
     * @param conditionClass The class to search
     * @return The found label or empty string
     */
    private static String findLabelField(Class<?> conditionClass) {
        try {
            // Get all fields
            Field[] fields = conditionClass.getDeclaredFields();

            // Look for fields that might contain label information
            for (Field field : fields) {
                // Skip non-static fields
                if (!java.lang.reflect.Modifier.isStatic(field.getModifiers())) {
                    continue;
                }

                // Check if field name contains the label indicator
                if (!field.getName().contains(LABEL_INDICATOR)) {
                    continue;
                }

                // Try to get the field value
                return getFieldStringValue(field);
            }
        } catch (Exception e) {
            LoggingManager.LOGGER.warn("Error finding label field", e);
        }

        return "";
    }

    /**
     * Get a string value from a field
     *
     * @param field The field to get the value from
     * @return The string value or empty string
     */
    private static String getFieldStringValue(Field field) {
        try {
            field.setAccessible(true);
            Object value = field.get(null);

            // If we found a string value, return it
            if (value instanceof String) {
                return (String) value;
            }
        } catch (Exception e) {
            LoggingManager.LOGGER.debug("Could not get field value", e);
        }

        return "";
    }

    /**
     * Try to get a default label from the language manager
     *
     * @param conditionType The condition type name
     * @return The default label or empty string
     */
    private static String getDefaultLabel(String conditionType) {
        try {
            // Try to find a localized message for this condition type
            String messageKey = conditionType.toUpperCase() + DEFAULT_SUFFIX;
            return LanguageManager.getMessage(messageKey);
        } catch (Exception e) {
            LoggingManager.LOGGER.debug("No message found for key: {}", conditionType, e);
        }

        return "";
    }

    /**
     * Extract parameter types from a condition class constructors
     *
     * @param conditionClass The condition class
     * @return Array of parameter types for the most detailed constructor
     */
    public static Class<?>[] extractParameterTypes(Class<?> conditionClass) {
        Class<?>[] bestParamTypes = new Class<?>[0];
        int maxParams = -1;

        try {
            // Get all constructors for the class
            Constructor<?>[] constructors = conditionClass.getDeclaredConstructors();

            // Find the constructor with the most parameters
            for (Constructor<?> constructor : constructors) {
                int paramCount = constructor.getParameterTypes().length;
                if (paramCount > maxParams) {
                    maxParams = paramCount;
                    bestParamTypes = constructor.getParameterTypes();
                }
            }
        } catch (Exception e) {
            LoggingManager.LOGGER.warn("Error extracting parameter types for: " + conditionClass.getSimpleName(), e);
        }

        return bestParamTypes;
    }

    /**
     * Extract the condition type from an object
     *
     * @param condition The condition object
     * @return The simplified type name
     */
    public static String extractConditionType(Object condition) {
        if (condition == null) {
            return "";
        }

        String className = condition.getClass().getSimpleName();

        // Remove "Record" suffix if present
        if (className.endsWith("Record")) {
            className = className.substring(0, className.length() - "Record".length());
        }

        return className;
    }
}
