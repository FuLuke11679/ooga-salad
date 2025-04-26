package oogasalad.authoring.view.gamesettings.util;

import oogasalad.engine.records.config.model.SettingsRecord;
import oogasalad.engine.records.config.model.losecondition.LivesBasedConditionRecord;
import oogasalad.engine.records.config.model.wincondition.EntityBasedConditionRecord;
import oogasalad.engine.records.config.model.wincondition.SurviveForTimeConditionRecord;
import oogasalad.engine.utility.LoggingManager;

import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.List;
import java.util.Map;

/**
 * Utility class for handling condition-related operations.
 * Provides methods for extracting condition types, values, and creating instances
 * using reflection. This class centralizes common operations related to game conditions
 * to reduce duplication across the codebase.
 *
 * @author Angela Predolac
 */
public class ConditionUtils {
    private static final String RECORD_SUFFIX = "Record";
    private static final List<String> PRIORITY_FIELD_NAMES =
            List.of("value", "amount", "time", "entityType", "type", "id", "name");
    private static final Map<Class<?>, TypeConverter> TYPE_CONVERTERS = Map.of(
            int.class, (value) -> parseIntWithDefault(value, 5),
            Integer.class, (value) -> parseIntWithDefault(value, 5),
            double.class, (value) -> parseDoubleWithDefault(value, 1.0),
            Double.class, (value) -> parseDoubleWithDefault(value, 1.0),
            long.class, (value) -> parseLongWithDefault(value, 0L),
            Long.class, (value) -> parseLongWithDefault(value, 0L),
            float.class, (value) -> parseFloatWithDefault(value, 0.0f),
            Float.class, (value) -> parseFloatWithDefault(value, 0.0f)
    );
    private static final String UNCHECKED_WARNING = "unchecked";

    /**
     * Functional interface for string-to-object type conversion operations.
     * Used within the type converter mapping to provide consistent conversion
     * behavior for different numeric types while reducing complexity.
     */
    private interface TypeConverter {
        /**
         * Converts a string value to an appropriate object type
         *
         * @param value The string value to convert
         * @return The converted value as an Object
         */
        Object convert(String value);
    }

    /**
     * Get the condition type from a condition object
     *
     * @param condition The condition object
     * @return The simplified type name
     */
    public static String getConditionType(Object condition) {
        if (condition == null) {
            return "";
        }
        String className = condition.getClass().getSimpleName();
        // Remove "Record" suffix if present
        if (className.endsWith(RECORD_SUFFIX)) {
            className = className.substring(0, className.length() - RECORD_SUFFIX.length());
        }

        return className;
    }

    /**
     * Get value from a condition using reflection
     *
     * @param condition The condition object
     * @param settings The game settings
     * @return The value as a string, or a default value
     */
    public static String getConditionValue(Object condition, SettingsRecord settings) {
        if (condition == null) {
            return "";
        }

        // Try different strategies in sequence
        String value = tryGetValueFromMethods(condition);
        if (!value.isEmpty()) {
            return value;
        }

        value = tryGetValueFromFields(condition);
        if (!value.isEmpty()) {
            return value;
        }

        // If all else fails, use type-specific fallbacks
        return getDefaultValueForCondition(condition, settings);
    }

    /**
     * Try to extract value from getter methods
     */
    private static String tryGetValueFromMethods(Object condition) {
        Class<?> clazz = condition.getClass();
        Method[] methods = clazz.getDeclaredMethods();

        return findValueFromMethods(condition, methods);
    }

    /**
     * Find a value by inspecting methods
     */
    private static String findValueFromMethods(Object condition, Method[] methods) {
        // Filter to only look at likely getter methods
        for (Method method : methods) {
            if (!isLikelyValueGetter(method)) {
                continue;
            }

            String result = tryInvokeMethod(condition, method);
            if (!result.isEmpty()) {
                return result;
            }
        }
        return "";
    }

    /**
     * Try to invoke a method and get the result as a string
     */
    private static String tryInvokeMethod(Object condition, Method method) {
        try {
            method.setAccessible(true);
            Object result = method.invoke(condition);
            if (result != null) {
                return result.toString();
            }
        } catch (Exception e) {
            LoggingManager.LOGGER.debug("Failed to invoke method: " + method.getName(), e);
        }
        return "";
    }

    /**
     * Try to extract value from fields
     */
    private static String tryGetValueFromFields(Object condition) {
        // Get all fields from the condition class
        Field[] fields = condition.getClass().getDeclaredFields();

        // First check fields with high-priority names
        String result = checkPriorityFields(condition, fields);
        if (!result.isEmpty()) {
            return result;
        }

        // Then check any remaining fields
        return checkRemainingFields(condition, fields);
    }

    /**
     * Check fields with names that suggest they contain primary values
     */
    private static String checkPriorityFields(Object condition, Field[] fields) {
        for (String priorityName : PRIORITY_FIELD_NAMES) {
            String value = findFieldsWithName(condition, fields, priorityName);
            if (!value.isEmpty()) {
                return value;
            }
        }
        return "";
    }

    /**
     * Find fields with a specific name pattern and extract values
     */
    private static String findFieldsWithName(Object condition, Field[] fields, String namePattern) {
        for (Field field : fields) {
            // Skip static fields
            if (java.lang.reflect.Modifier.isStatic(field.getModifiers())) {
                continue;
            }

            // Check if field name matches pattern
            if (!fieldNameMatches(field, namePattern)) {
                continue;
            }

            // Try to extract value
            String value = extractFieldValue(condition, field);
            if (!value.isEmpty()) {
                return value;
            }
        }
        return "";
    }

    /**
     * Check if field name matches or contains a specific pattern
     */
    private static boolean fieldNameMatches(Field field, String pattern) {
        String fieldName = field.getName().toLowerCase();
        String searchPattern = pattern.toLowerCase();
        return fieldName.equals(searchPattern) || fieldName.contains(searchPattern);
    }

    /**
     * Check any remaining fields for values
     */
    private static String checkRemainingFields(Object condition, Field[] fields) {
        for (Field field : fields) {
            // Skip static fields and collection or complex types
            if (java.lang.reflect.Modifier.isStatic(field.getModifiers()) ||
                    isComplexType(field.getType())) {
                continue;
            }

            String value = extractFieldValue(condition, field);
            if (!value.isEmpty()) {
                return value;
            }
        }

        return "";
    }

    /**
     * Extract value from a field, handling exceptions
     */
    private static String extractFieldValue(Object condition, Field field) {
        return getString(condition, field);
    }

    /**
     * Returns string for a field
     * @param condition condition
     * @param field field
     * @return string
     */
    public static String getString(Object condition, Field field) {
        try {
            field.setAccessible(true);
            Object value = field.get(condition);

            if (value != null) {
                return value.toString();
            }
        } catch (Exception e) {
            LoggingManager.LOGGER.debug("Failed to extract field value: " + field.getName(), e);
        }

        return "";
    }

    /**
     * Check if a type is a complex data structure
     */
    private static boolean isComplexType(Class<?> type) {
        return java.util.Collection.class.isAssignableFrom(type) ||
                java.util.Map.class.isAssignableFrom(type) ||
                type.isArray();
    }

    /**
     * Check if a method looks like a value getter
     */
    private static boolean isLikelyValueGetter(Method method) {
        // Must have no parameters
        if (method.getParameterCount() > 0) {
            return false;
        }

        // Must return something
        if (method.getReturnType().equals(void.class)) {
            return false;
        }

        String name = method.getName();

        // Skip known non-value methods
        if (name.equals("hashCode") || name.equals("toString") || name.equals("getClass")) {
            return false;
        }

        // Prioritize methods that start with "get" or contain "value"
        return name.startsWith("get") || name.contains("value") || name.contains("Value");
    }

    /**
     * Get a default value based on condition type
     */
    private static String getDefaultValueForCondition(Object condition, SettingsRecord settings) {
        // Handle known condition types with specific defaults
        if (condition instanceof SurviveForTimeConditionRecord) {
            return "5"; // Default time
        } else if (condition instanceof EntityBasedConditionRecord) {
            return "dot"; // Default entity type
        } else if (condition instanceof LivesBasedConditionRecord) {
            return String.valueOf(settings.startingLives());
        }

        return ""; // Generic fallback
    }

    /**
     * Generic method to create a condition instance with reflection
     *
     * @param conditionClass The class to instantiate
     * @param typeName The type name
     * @param value The parameter value from the UI
     * @param paramTypesMap Map containing parameter type information
     * @return A condition instance
     */
    public static <T> T createConditionInstance(
            Class<?> conditionClass,
            String typeName,
            String value,
            Map<String, Class<?>[]> paramTypesMap) throws ReflectiveOperationException {

        // Get parameter types for this condition type
        Class<?>[] paramTypes = paramTypesMap.getOrDefault(typeName, new Class<?>[0]);

        // Handle different constructor patterns
        if (paramTypes.length == 0) {
            return createNoArgInstance(conditionClass);
        } else if (paramTypes.length == 1) {
            return createSingleArgInstance(conditionClass, paramTypes[0], value);
        } else {
            LoggingManager.LOGGER.warn("Multi-argument constructor not supported for: " + typeName);
            throw new UnsupportedOperationException("Multi-argument constructors not supported");
        }
    }

    /**
     * Create an instance using a no-argument constructor
     */
    private static <T> T createNoArgInstance(Class<?> clazz) throws ReflectiveOperationException {
        Constructor<?> constructor = clazz.getDeclaredConstructor();
        return (T) constructor.newInstance();
    }

    /**
     * Create an instance using a single-argument constructor
     */
    private static <T> T createSingleArgInstance(
            Class<?> clazz,
            Class<?> paramType,
            String value) throws ReflectiveOperationException {

        // Get the constructor
        Constructor<?> constructor = clazz.getDeclaredConstructor(paramType);

        // Convert the value to the appropriate type
        Object parsedValue = convertStringToType(value, paramType);

        // Create the instance
        return (T) constructor.newInstance(parsedValue);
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
        // Use the type converters map to simplify conversion
        TypeConverter converter = TYPE_CONVERTERS.get(type);
        if (converter != null) {
            return converter.convert(value);
        }

        // Should never get here if isNumericType is used properly
        LoggingManager.LOGGER.warn("Unexpected numeric type: " + type.getName());
        return 0;
    }

    /**
     * Parse a long with a default value if parsing fails
     */
    private static long parseLongWithDefault(String value, long defaultValue) {
        try {
            return Long.parseLong(value);
        } catch (NumberFormatException e) {
            LoggingManager.LOGGER.debug("Failed to parse long value: " + value, e);
            return defaultValue;
        }
    }

    /**
     * Parse a float with a default value if parsing fails
     */
    private static float parseFloatWithDefault(String value, float defaultValue) {
        try {
            return Float.parseFloat(value);
        } catch (NumberFormatException e) {
            LoggingManager.LOGGER.debug("Failed to parse float value: " + value, e);
            return defaultValue;
        }
    }

    /**
     * Parse an integer with a default value if parsing fails
     */
    private static int parseIntWithDefault(String value, int defaultValue) {
        try {
            return Integer.parseInt(value);
        } catch (NumberFormatException e) {
          LoggingManager.LOGGER.debug("Failed to parse int value: {}", value, e);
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
            LoggingManager.LOGGER.debug("Failed to parse double value: " + value, e);
            return defaultValue;
        }
    }
}
