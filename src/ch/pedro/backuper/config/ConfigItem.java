package ch.pedro.backuper.config;

import java.util.Arrays;
import java.util.List;

public enum ConfigItem {
    DESTINATION("destination", false, "Destination", null),
    LOGFILE("logfile", false, "Logfile", "default: log to the console"),
    SLEEP_BETWEEN_FILES_MS("sleepBetweenFilesMS", false, "Sleep between files (milliseconds)", "default: 0"),
    LOG_AFTER_PROCESSED_FILES(
            "logAfterProcessedFiles", false, "Log after number of processed files", "default: 500 (0: never)"),
    CONTINUOUS("continuous", false, "Continuous", "Start over again when the backup is finished"),
    SLEEP_BETWEEN_RUNS_MS("sleepBetweenRunsMS", false, "Sleep between runs (milliseconds)", "default: 1000"),
    SUPPRESS_EXCLUDED_MESSAGE(
            "suppressExcludedMessage",
            false,
            "Suppress excluded message",
            "Do not log \"Excluded directory\" and \"Excluded file\""),
    SOURCE("source", true, "Sources", "Directories or single files; their names must be unique"),
    EXCLUDE("exclude", true, "Exclusions", "Name of a file or directory, * matches any characters"),
    ;

    public final String key;
    public final boolean isNumbered;
    public final String title;
    public final String explanation;

    ConfigItem(String key, boolean isNumbered, String title, String explanation) {
        this.key = key;
        this.isNumbered = isNumbered;
        this.title = title;
        this.explanation = explanation;
    }

    public static List<String> getKeys() {
        return Arrays.stream(ConfigItem.values())
                .filter(item -> !item.isNumbered)
                .map(item -> item.key)
                .toList();
    }

    public static List<String> getNumberedKeys() {
        return Arrays.stream(ConfigItem.values())
                .filter(item -> item.isNumbered)
                .map(item -> item.key)
                .toList();
    }

    public static ConfigItem getItem(String key) {
        return Arrays.stream(ConfigItem.values())
                .filter(item -> item.key.equals(key))
                .findFirst()
                .orElse(null);
    }

    public static boolean isKnownConfigKey(String key) {
        return getKeys().contains(key) || getNumberedKeys().stream().anyMatch(prefix -> key.matches(prefix + "\\d+"));
    }
}
