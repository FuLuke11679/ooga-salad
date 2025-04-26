package oogasalad.authoring.view.gamesettings;

import oogasalad.engine.utility.FileUtility;
import oogasalad.engine.utility.LanguageManager;
import oogasalad.engine.utility.LoggingManager;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Registry for managing and discovering condition classes.
 * Responsible for loading condition classes via reflection and providing access to them.
 * @author Angela Predolac
 */
public class ConditionClassRegistry {
    // Package path constants
    private static final String WIN_CONDITION_PACKAGE = "oogasalad.engine.records.config.model.wincondition";
    private static final String LOSE_CONDITION_PACKAGE = "oogasalad.engine.records.config.model.losecondition";

    // Record suffix
    private static final String RECORD_SUFFIX = "Record";

    // Condition type constants
    private static final String SURVIVE_FOR_TIME = "SurviveForTime";
    private static final String ENTITY_BASED = "EntityBased";
    private static final String LIVES_BASED = "LivesBased";

    // Message key constants
    private static final String SURVIVE_TIME_MESSAGE_KEY = "SURVIVE_TIME_SECONDS";
    private static final String ENTITY_TYPE_MESSAGE_KEY = "ENTITY_TYPE";
    private static final String LIVES_REMAINING_MESSAGE_KEY = "LIVES_REMAINING";

    // Maps to store condition class information
    private final Map<String, Class<?>> winConditionClasses = new HashMap<>();
    private final Map<String, Class<?>> loseConditionClasses = new HashMap<>();

    // Maps to store condition display information
    private final Map<String, String> winConditionLabels = new HashMap<>();
    private final Map<String, String> loseConditionLabels = new HashMap<>();

    // Maps to store condition parameter types
    private final Map<String, Class<?>[]> winConditionParamTypes = new HashMap<>();
    private final Map<String, Class<?>[]> loseConditionParamTypes = new HashMap<>();

    /**
     * Creates a new registry and loads all available condition classes
     */
    public ConditionClassRegistry() {
        loadConditionClasses();
    }

    /**
     * Load available win and lose condition classes using reflection
     */
    private void loadConditionClasses() {
        try {
            // Load win condition classes
            Class<?> winConditionInterface = Class.forName(WIN_CONDITION_PACKAGE + ".WinConditionInterface");
            winConditionClasses.putAll(findConditionClasses(WIN_CONDITION_PACKAGE, winConditionInterface));

            // Load lose condition classes
            Class<?> loseConditionInterface = Class.forName(LOSE_CONDITION_PACKAGE + ".LoseConditionInterface");
            loseConditionClasses.putAll(findConditionClasses(LOSE_CONDITION_PACKAGE, loseConditionInterface));

            // Extract metadata for discovered classes
            extractMetadata();

            // Handle empty results
            if (winConditionClasses.isEmpty()) {
                LoggingManager.LOGGER.warn("No win condition classes found via reflection. Using hardcoded defaults.");
                loadDefaultWinConditions();
            }

            if (loseConditionClasses.isEmpty()) {
                LoggingManager.LOGGER.warn("No lose condition classes found via reflection. Using hardcoded defaults.");
                loadDefaultLoseConditions();
            }

            LoggingManager.LOGGER.info("Loaded {} win condition classes and {} lose condition classes",
                    winConditionClasses.size(), loseConditionClasses.size());
        } catch (ClassNotFoundException e) {
            LoggingManager.LOGGER.error("Error loading condition interfaces", e);
            loadDefaultConditions();
        }
    }

    /**
     * Extract metadata from condition classes
     */
    private void extractMetadata() {
        // Extract metadata for win conditions
        for (Map.Entry<String, Class<?>> entry : winConditionClasses.entrySet()) {
            String type = entry.getKey();
            Class<?> clazz = entry.getValue();

            winConditionLabels.put(type, ConditionMetadataExtractor.extractLabel(type, clazz));
            winConditionParamTypes.put(type, ConditionMetadataExtractor.extractParameterTypes(clazz));
        }

        // Extract metadata for lose conditions
        for (Map.Entry<String, Class<?>> entry : loseConditionClasses.entrySet()) {
            String type = entry.getKey();
            Class<?> clazz = entry.getValue();

            loseConditionLabels.put(type, ConditionMetadataExtractor.extractLabel(type, clazz));
            loseConditionParamTypes.put(type, ConditionMetadataExtractor.extractParameterTypes(clazz));
        }

        // Set default labels if missing
        applyDefaultLabels();
    }

    /**
     * Apply default labels for known condition types
     */
    private void applyDefaultLabels() {
        // Win condition default labels
        if (winConditionClasses.containsKey(SURVIVE_FOR_TIME) &&
                !winConditionLabels.containsKey(SURVIVE_FOR_TIME)) {
            winConditionLabels.put(SURVIVE_FOR_TIME, LanguageManager.getMessage(SURVIVE_TIME_MESSAGE_KEY));
        }

        if (winConditionClasses.containsKey(ENTITY_BASED) &&
                !winConditionLabels.containsKey(ENTITY_BASED)) {
            winConditionLabels.put(ENTITY_BASED, LanguageManager.getMessage(ENTITY_TYPE_MESSAGE_KEY));
        }

        // Lose condition default labels
        if (loseConditionClasses.containsKey(LIVES_BASED) &&
                !loseConditionLabels.containsKey(LIVES_BASED)) {
            loseConditionLabels.put(LIVES_BASED, LanguageManager.getMessage(LIVES_REMAINING_MESSAGE_KEY));
        }
    }

    /**
     * Load default win condition classes when reflection fails
     */
    private void loadDefaultWinConditions() {
        try {
            Class<?> surviveForTimeClass = Class.forName(WIN_CONDITION_PACKAGE + ".SurviveForTimeConditionRecord");
            Class<?> entityBasedClass = Class.forName(WIN_CONDITION_PACKAGE + ".EntityBasedConditionRecord");

            winConditionClasses.put(SURVIVE_FOR_TIME, surviveForTimeClass);
            winConditionClasses.put(ENTITY_BASED, entityBasedClass);

            // Setup parameter types
            winConditionParamTypes.put(SURVIVE_FOR_TIME, new Class<?>[] { int.class });
            winConditionParamTypes.put(ENTITY_BASED, new Class<?>[] { String.class });

            // Setup labels
            winConditionLabels.put(SURVIVE_FOR_TIME, LanguageManager.getMessage(SURVIVE_TIME_MESSAGE_KEY));
            winConditionLabels.put(ENTITY_BASED, LanguageManager.getMessage(ENTITY_TYPE_MESSAGE_KEY));
        } catch (ClassNotFoundException ex) {
            LoggingManager.LOGGER.error("Critical error: Could not load default win condition classes", ex);
        }
    }

    /**
     * Load default lose condition classes when reflection fails
     */
    private void loadDefaultLoseConditions() {
        try {
            Class<?> livesBasedClass = Class.forName(LOSE_CONDITION_PACKAGE + ".LivesBasedConditionRecord");
            loseConditionClasses.put(LIVES_BASED, livesBasedClass);

            // Setup parameter types
            loseConditionParamTypes.put(LIVES_BASED, new Class<?>[] {});

            // Setup labels
            loseConditionLabels.put(LIVES_BASED, LanguageManager.getMessage(LIVES_REMAINING_MESSAGE_KEY));
        } catch (ClassNotFoundException ex) {
            LoggingManager.LOGGER.error("Critical error: Could not load default lose condition classes", ex);
        }
    }

    /**
     * Load both default win and lose condition classes
     */
    private void loadDefaultConditions() {
        loadDefaultWinConditions();
        loadDefaultLoseConditions();
    }

    /**
     * Utility method to scan a package for condition classes using reflection
     */
    private Map<String, Class<?>> findConditionClasses(String packagePath, Class<?> interfaceType) {
        Map<String, Class<?>> classMap = new HashMap<>();
        try {
            // Get the directory path from the package name
            String directoryPath = getDirectoryPathForPackage(packagePath);

            // Get all class files in the directory
            List<String> classNames = FileUtility.getFileNamesInDirectory(directoryPath, ".class");

            // Process each class file
            for (String className : classNames) {
                try {
                    Class<?> clazz = Class.forName(packagePath + "." + className);

                    if (isValidConditionClass(clazz, interfaceType)) {
                        String simpleName = getSimplifiedClassName(clazz);
                        classMap.put(simpleName, clazz);
                        LoggingManager.LOGGER.info("Found condition class: {}", simpleName);
                    }
                } catch (ClassNotFoundException e) {
                    LoggingManager.LOGGER.error("Error loading class: " + className, e);
                }
            }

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
     */
    private String getDirectoryPathForPackage(String packagePath) {
        // Convert package path to directory path for file system access
        String classpathRoot = System.getProperty("user.dir") + "/target/classes/";
        // Convert package dots to directory separators
        return classpathRoot + packagePath.replace('.', '/');
    }

    /**
     * Checks if a class is a valid condition class
     */
    private boolean isValidConditionClass(Class<?> clazz, Class<?> interfaceType) {
        return interfaceType.isAssignableFrom(clazz) &&
                !clazz.isInterface() &&
                !java.lang.reflect.Modifier.isAbstract(clazz.getModifiers());
    }

    /**
     * Gets a simplified class name for display
     */
    private String getSimplifiedClassName(Class<?> clazz) {
        String simpleName = clazz.getSimpleName();
        if (simpleName.endsWith(RECORD_SUFFIX)) {
            simpleName = simpleName.substring(0, simpleName.length() - RECORD_SUFFIX.length());
        }
        return simpleName;
    }

    // Accessor methods for win conditions

    /**
     * Get all available win condition types
     */
    public List<String> getWinConditionTypes() {
        return List.copyOf(winConditionClasses.keySet());
    }

    /**
     * Get class for a win condition type
     */
    public Class<?> getWinConditionClass(String typeName) {
        return winConditionClasses.get(typeName);
    }

    /**
     * Get label for a win condition type
     */
    public String getWinConditionLabel(String typeName) {
        return winConditionLabels.getOrDefault(typeName, typeName + " Value");
    }

    /**
     * Get parameter types for a win condition type
     */
    public Class<?>[] getWinConditionParamTypes(String typeName) {
        return winConditionParamTypes.getOrDefault(typeName, new Class<?>[0]);
    }

    // Accessor methods for lose conditions

    /**
     * Get all available lose condition types
     */
    public List<String> getLoseConditionTypes() {
        return List.copyOf(loseConditionClasses.keySet());
    }

    /**
     * Get class for a lose condition type
     */
    public Class<?> getLoseConditionClass(String typeName) {
        return loseConditionClasses.get(typeName);
    }

    /**
     * Get label for a lose condition type
     */
    public String getLoseConditionLabel(String typeName) {
        return loseConditionLabels.getOrDefault(typeName, typeName + " Value");
    }

    /**
     * Get parameter types for a lose condition type
     */
    public Class<?>[] getLoseConditionParamTypes(String typeName) {
        return loseConditionParamTypes.getOrDefault(typeName, new Class<?>[0]);
    }
}