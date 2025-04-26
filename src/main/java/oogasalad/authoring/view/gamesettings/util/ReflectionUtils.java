package oogasalad.authoring.view.gamesettings.util;

import oogasalad.engine.utility.FileUtility;
import oogasalad.engine.utility.LoggingManager;

import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Utility class for reflection operations
 *
 * @author Angela Predolac, Ishan Madan
 */
public class ReflectionUtils {
    private static final String RECORD_SUFFIX = "Record";

    /**
     * Find condition classes in a package using reflection
     *
     * @param packagePath The full package path
     * @param interfaceType The interface that conditions should implement
     * @return A map of simplified class names to their Class objects
     */
    public static Map<String, Class<?>> findConditionClasses(String packagePath, Class<?> interfaceType) {
        Map<String, Class<?>> classMap = new HashMap<>();
        try {
            // Get the directory path from the package name
            String directoryPath = getDirectoryPathForPackage(packagePath);

            // Get all class files in the directory
            List<String> classNames = getClassNamesInDirectory(directoryPath);

            // Process each class file
            processClassNames(packagePath, interfaceType, classNames, classMap);

            // Log warning if no classes found
            if (classMap.isEmpty()) {
                LoggingManager.LOGGER.warn("No condition classes found in package: {}", packagePath);
            }
        } catch (Exception e) {
            LoggingManager.LOGGER.error("Error scanning directory for condition classes", e);
        }
        return classMap;
    }

    /**
     * Gets the directory path corresponding to a package path
     *
     * @param packagePath The package path to convert
     * @return The corresponding directory path
     */
    private static String getDirectoryPathForPackage(String packagePath) {
        // Convert package path to directory path for file system access
        String classpathRoot = System.getProperty("user.dir") + "/target/classes/";
        // Convert package dots to directory separators
        return classpathRoot + packagePath.replace('.', '/');
    }

    /**
     * Gets all class files in a directory
     *
     * @param directoryPath The directory to scan
     * @return A list of class names without the .class extension
     */
    private static List<String> getClassNamesInDirectory(String directoryPath) {
        return FileUtility.getFileNamesInDirectory(directoryPath, ".class");
    }

    /**
     * Processes a list of class names, loading each class and checking if it's valid
     *
     * @param packagePath The base package path
     * @param interfaceType The interface that classes should implement
     * @param classNames The names of classes to process
     * @param classMap The map to populate with valid classes
     */
    private static void processClassNames(
            String packagePath,
            Class<?> interfaceType,
            List<String> classNames,
            Map<String, Class<?>> classMap) {

        for (String className : classNames) {
            try {
                Class<?> clazz = loadClass(packagePath, className);

                if (isValidConditionClass(clazz, interfaceType)) {
                    String simpleName = getSimplifiedClassName(clazz);
                    classMap.put(simpleName, clazz);
                    LoggingManager.LOGGER.info("Found condition class: {}", simpleName);
                }
            } catch (ClassNotFoundException e) {
                LoggingManager.LOGGER.error("Error loading class: {}", className, e);
            } catch (Exception e) {
                LoggingManager.LOGGER.error("Unexpected error processing class: {}", className, e);
            }
        }
    }

    /**
     * Loads a class by name
     *
     * @param packagePath The package path
     * @param className The class name to load
     * @return The loaded class
     * @throws ClassNotFoundException If the class cannot be found
     */
    private static Class<?> loadClass(String packagePath, String className) throws ClassNotFoundException {
        return Class.forName(packagePath + "." + className);
    }

    /**
     * Checks if a class is a valid condition class
     *
     * @param clazz The class to check
     * @param interfaceType The interface the class should implement
     * @return true if the class is valid, false otherwise
     */
    private static boolean isValidConditionClass(Class<?> clazz, Class<?> interfaceType) {
        return interfaceType.isAssignableFrom(clazz) &&
                !clazz.isInterface() &&
                !java.lang.reflect.Modifier.isAbstract(clazz.getModifiers());
    }

    /**
     * Gets a simplified class name for display
     *
     * @param clazz The class to get the name from
     * @return The simplified class name
     */
    private static String getSimplifiedClassName(Class<?> clazz) {
        String simpleName = clazz.getSimpleName();
        if (simpleName.endsWith(RECORD_SUFFIX)) {
            simpleName = simpleName.substring(0, simpleName.length() - RECORD_SUFFIX.length());
        }
        return simpleName;
    }

    /**
     * Find and set label for a condition class using reflection
     *
     * @param conditionType The condition type name
     * @param conditionClass The condition class
     * @param conditionLabels The map to store labels in
     */
    public static void findLabelForCondition(
            String conditionType,
            Class<?> conditionClass,
            Map<String, String> conditionLabels) {

        try {
            // Get all declared fields that might contain label information
            Field[] labelFields = conditionClass.getDeclaredFields();

            // Find fields that match our label criteria and extract value
            String labelValue = findLabelValueFromFields(labelFields);

            // Update the map if we found a label value
            if (labelValue != null) {
                conditionLabels.put(conditionType, labelValue);
            }
            // If no label value found - map keeps the default value
        } catch (Exception e) {
            LoggingManager.LOGGER.warn("Error finding label for condition: " + conditionType, e);
        }
    }

    /**
     * Find a label value from fields
     *
     * @param fields The fields to search through
     * @return The found label value, or null if none found
     * @throws IllegalAccessException If field access fails
     */
    private static String findLabelValueFromFields(Field[] fields) throws IllegalAccessException {
        for (Field field : fields) {
            // Skip fields that don't meet our criteria
            if (!isLabelField(field)) {
                continue;
            }

            // Try to extract the string value
            field.setAccessible(true);
            Object value = field.get(null);

            // Return the value if it's a string
            if (value instanceof String) {
                return (String) value;
            }
        }
        return null;
    }

    /**
     * Check if a field is likely to contain a label
     *
     * @param field The field to check
     * @return true if the field meets label criteria, false otherwise
     */
    private static boolean isLabelField(Field field) {
        // Must be static
        if (!java.lang.reflect.Modifier.isStatic(field.getModifiers())) {
            return false;
        }

        // Should have "LABEL" in the name
        String fieldName = field.getName();
        return fieldName.contains("LABEL");
    }

    /**
     * Find and set parameter types for a condition class using reflection
     *
     * @param conditionType The condition type name
     * @param conditionClass The condition class
     * @param paramTypes The map to store parameter types in
     */
    public static void findParameterTypesForCondition(
            String conditionType,
            Class<?> conditionClass,
            Map<String, Class<?>[]> paramTypes) {

        try {
            Class<?>[] bestParamTypes = null;
            int maxParams = -1;

            for (Constructor<?> constructor : conditionClass.getDeclaredConstructors()) {
                int paramCount = constructor.getParameterTypes().length;
                if (paramCount > maxParams) {
                    maxParams = paramCount;
                    bestParamTypes = constructor.getParameterTypes();
                }
            }

            if (bestParamTypes != null) {
                paramTypes.put(conditionType, bestParamTypes);
            }
        } catch (Exception e) {
            LoggingManager.LOGGER.warn("Error finding parameter types for condition: " + conditionType, e);
        }
    }
}
