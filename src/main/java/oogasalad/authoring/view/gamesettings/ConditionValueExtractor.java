package oogasalad.authoring.view.gamesettings;

import oogasalad.engine.records.config.model.losecondition.LivesBasedConditionRecord;
import oogasalad.engine.records.config.model.wincondition.EntityBasedConditionRecord;
import oogasalad.engine.records.config.model.wincondition.SurviveForTimeConditionRecord;
import oogasalad.engine.utility.LoggingManager;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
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

        // Try different method extraction strategies
        String value = tryExplicitGetterMethods(condition, methods);
        if (!value.isEmpty()) {
            return value;
        }

        value = tryKeywordMethods(condition, methods);
        if (!value.isEmpty()) {
            return value;
        }

        return tryAnyValueReturningMethod(condition, methods);
    }

    /**
     * Try to extract value from explicit getter methods
     */
    private static String tryExplicitGetterMethods(Object condition, Method[] methods) {
        for (Method method : methods) {
            if (!isExplicitGetter(method)) {
                continue;
            }

            String value = invokeMethod(condition, method);
            if (!value.isEmpty()) {
                return value;
            }
        }
        return "";
    }

    /**
     * Check if a method is an explicit getter
     */
    private static boolean isExplicitGetter(Method method) {
        return method.getName().startsWith("get") &&
                method.getParameterCount() == 0 &&
                !method.getReturnType().equals(void.class) &&
                !method.getName().equals("getClass");
    }

    /**
     * Try to extract value from methods containing value-related keywords
     */
    private static String tryKeywordMethods(Object condition, Method[] methods) {
        for (String keyword : VALUE_METHOD_KEYWORDS) {
            String value = tryMethodsWithKeyword(condition, methods, keyword);
            if (!value.isEmpty()) {
                return value;
            }
        }
        return "";
    }

    /**
     * Try to extract value from methods containing a specific keyword
     */
    private static String tryMethodsWithKeyword(Object condition, Method[] methods, String keyword) {
        for (Method method : methods) {
            // Skip methods that don't meet criteria
            if (!isValidValueMethod(method)) {
                continue;
            }

            // Check if method name contains the keyword
            if (!methodNameContainsKeyword(method, keyword)) {
                continue;
            }

            // Try to invoke the method
            String value = invokeMethod(condition, method);
            if (!value.isEmpty()) {
                return value;
            }
        }
        return "";
    }

    /**
     * Check if a method meets basic criteria for returning a value
     */
    private static boolean isValidValueMethod(Method method) {
        return method.getParameterCount() == 0 &&
                !method.getReturnType().equals(void.class) &&
                isNotObjectMethod(method);
    }

    /**
     * Check if method name contains the specified keyword
     */
    private static boolean methodNameContainsKeyword(Method method, String keyword) {
        return method.getName().toLowerCase().contains(keyword.toLowerCase());
    }

    /**
     * Try to extract value from any method that returns a value
     */
    private static String tryAnyValueReturningMethod(Object condition, Method[] methods) {
        for (Method method : methods) {
            if (method.getParameterCount() == 0 &&
                    !method.getReturnType().equals(void.class) &&
                    isNotObjectMethod(method)) {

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
    private static boolean isNotObjectMethod(Method method) {
        String name = method.getName();
        return !name.equals("hashCode") &&
                !name.equals("toString") &&
                !name.equals("getClass") &&
                !name.equals("equals") &&
                !name.equals("notify") &&
                !name.equals("notifyAll") &&
                !name.equals("wait");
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

        // Try priority fields first
        String value = tryPriorityFields(condition, fields);
        if (!value.isEmpty()) {
            return value;
        }

        // Then try any remaining fields
        return tryRemainingFields(condition, fields);
    }

    /**
     * Try to extract value from priority fields
     */
    private static String tryPriorityFields(Object condition, Field[] fields) {
        for (String priorityName : PRIORITY_FIELD_NAMES) {
            String value = tryFieldsWithName(condition, fields, priorityName);
            if (!value.isEmpty()) {
                return value;
            }
        }
        return "";
    }

    /**
     * Try to extract value from fields with a specific name
     */
    /**
     * Try to extract value from fields with a specific name
     */
    private static String tryFieldsWithName(Object condition, Field[] fields, String fieldName) {
        for (Field field : fields) {
            // Skip static fields
            if (Modifier.isStatic(field.getModifiers())) {
                continue;
            }

            // Check if field name matches or contains the search term
            if (!fieldMatchesName(field, fieldName)) {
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
     * Check if field name matches or contains the specified name
     */
    private static boolean fieldMatchesName(Field field, String fieldName) {
        String currentFieldName = field.getName().toLowerCase();
        String searchName = fieldName.toLowerCase();
        return currentFieldName.equals(searchName) || currentFieldName.contains(searchName);
    }

    /**
     * Try to extract value from any remaining fields
     */
    private static String tryRemainingFields(Object condition, Field[] fields) {
        for (Field field : fields) {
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
