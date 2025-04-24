package oogasalad.authoring.view.gamesettings;

import oogasalad.engine.records.config.model.losecondition.LivesBasedConditionRecord;
import oogasalad.engine.records.config.model.wincondition.EntityBasedConditionRecord;
import oogasalad.engine.records.config.model.wincondition.SurviveForTimeConditionRecord;
import oogasalad.engine.utility.LoggingManager;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.Arrays;
import java.util.List;

/**
 * Utility class for extracting values from condition objects.
 * Uses reflection to find and extract values in a clean way.
 * @author Angela Predolac
 */
public class ConditionValueExtractor {

    // Priority field names that likely contain primary values
    private static final List<String> PRIORITY_FIELD_NAMES =
            List.of("value", "amount", "time", "entityType", "type", "id", "name");

    // Value-related keywords to look for in method names
    private static final List<String> VALUE_METHOD_KEYWORDS =
            List.of("value", "amount", "time", "type", "id", "name");

    /**
     * Get a value from a condition object using reflection
     *
     * @param condition The condition object
     * @param defaultLives Optional default lives value for LivesBased conditions
     * @return The value as a string
     */
    public static String extractValue(Object condition, int defaultLives) {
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
        return getDefaultValueForCondition(condition, defaultLives);
    }

    /**
     * Try to extract value from getter methods
     */
    private static String tryGetValueFromMethods(Object condition) {
        // Get all methods from the condition class
        Method[] methods = condition.getClass().getDeclaredMethods();

        // First try explicit getter methods
        for (Method method : methods) {
            // Skip methods that aren't getters
            if (!method.getName().startsWith("get") ||
                    method.getParameterCount() > 0 ||
                    method.getReturnType().equals(void.class) ||
                    method.getName().equals("getClass")) {
                continue;
            }

            String value = invokeMethod(condition, method);
            if (!value.isEmpty()) {
                return value;
            }
        }

        // Then try methods with value-related names
        for (String keyword : VALUE_METHOD_KEYWORDS) {
            for (Method method : methods) {
                // Skip methods that can't be getters
                if (method.getParameterCount() > 0 ||
                        method.getReturnType().equals(void.class) ||
                        isObjectMethod(method)) {
                    continue;
                }

                // Check if method name contains the keyword
                String methodName = method.getName().toLowerCase();
                if (methodName.contains(keyword.toLowerCase())) {
                    String value = invokeMethod(condition, method);
                    if (!value.isEmpty()) {
                        return value;
                    }
                }
            }
        }

        // As a last resort, try any no-arg method that returns a value
        for (Method method : methods) {
            if (method.getParameterCount() == 0 &&
                    !method.getReturnType().equals(void.class) &&
                    !isObjectMethod(method)) {

                String value = invokeMethod(condition, method);
                if (!value.isEmpty()) {
                    return value;
                }
            }
        }

        return "";
    }

    /**
     * Check if a method is one of the standard Object methods we want to skip
     */
    private static boolean isObjectMethod(Method method) {
        String name = method.getName();
        return name.equals("hashCode") ||
                name.equals("toString") ||
                name.equals("getClass") ||
                name.equals("equals") ||
                name.equals("notify") ||
                name.equals("notifyAll") ||
                name.equals("wait");
    }

    /**
     * Safely invoke a method and get its string result
     */
    private static String invokeMethod(Object target, Method method) {
        try {
            method.setAccessible(true);
            Object result = method.invoke(target);
            if (result != null) {
                return result.toString();
            }
        } catch (Exception e) {
            // Ignore exceptions and continue
        }
        return "";
    }

    /**
     * Try to extract value from fields
     */
    private static String tryGetValueFromFields(Object condition) {
        // Get all fields from the condition class
        Field[] fields = condition.getClass().getDeclaredFields();

        // First check priority fields
        for (String priorityName : PRIORITY_FIELD_NAMES) {
            for (Field field : fields) {
                // Skip static fields - we want instance values
                if (Modifier.isStatic(field.getModifiers())) {
                    continue;
                }

                String fieldName = field.getName().toLowerCase();
                if (fieldName.equals(priorityName.toLowerCase()) ||
                        fieldName.contains(priorityName.toLowerCase())) {
                    String value = extractFieldValue(condition, field);
                    if (!value.isEmpty()) {
                        return value;
                    }
                }
            }
        }

        // Then check any remaining fields
        for (Field field : fields) {
            // Skip static fields and complex types
            if (Modifier.isStatic(field.getModifiers()) ||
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
        try {
            field.setAccessible(true);
            Object value = field.get(condition);

            if (value != null) {
                return value.toString();
            }
        } catch (Exception e) {
            // Ignore exception and continue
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
     * Get a default value based on condition type
     */
    private static String getDefaultValueForCondition(Object condition, int defaultLives) {
        // Handle known condition types with specific defaults
        if (condition instanceof SurviveForTimeConditionRecord) {
            return "5"; // Default time
        } else if (condition instanceof EntityBasedConditionRecord) {
            return "dot"; // Default entity type
        } else if (condition instanceof LivesBasedConditionRecord) {
            return String.valueOf(defaultLives);
        }

        return ""; // Generic fallback
    }
}
