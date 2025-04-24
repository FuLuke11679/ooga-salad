package oogasalad.authoring.view.gamesettings;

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

    /**
     * Extract a display label from a condition class
     *
     * @param typeName The condition type name
     * @param conditionClass The condition class
     * @return A label for the condition
     */
    public static String extractLabel(String typeName, Class<?> conditionClass) {
        // Default label based on type name
        String defaultLabel = typeName + " Value";

        try {
            // Try to find a label field in the class
            for (Field field : conditionClass.getDeclaredFields()) {
                // Only consider static fields (constants)
                if (!Modifier.isStatic(field.getModifiers())) {
                    continue;
                }

                // Check for label-related field names
                String fieldName = field.getName();
                if (!fieldName.equals("LABEL") && !fieldName.contains("LABEL")) {
                    continue;
                }

                // Try to get the field value
                field.setAccessible(true);
                Object labelValue = field.get(null);

                // If it's a string, use it as label
                if (labelValue instanceof String) {
                    return (String) labelValue;
                }
            }
        } catch (Exception e) {
            LoggingManager.LOGGER.warn("Error extracting label for: " + typeName, e);
        }

        // Return default if no label found
        return defaultLabel;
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
