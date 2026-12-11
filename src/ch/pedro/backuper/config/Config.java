package ch.pedro.backuper.config;

import static ch.pedro.backuper.config.ConfigItem.*;

import ch.pedro.backuper.log.Logger;
import java.io.File;
import java.util.*;

public class Config {
    private final Properties props;
    private final File destination;
    private final File logFile;
    private final List<File> sources = new ArrayList<>();
    private final List<Exclusion> exclusions = new ArrayList<>();
    private final long sleepBetweenFilesMS;
    private final long logAfterProcessedFiles;
    private final boolean continuous;
    private final long sleepBetweenRunsMS;

    public static boolean parseBoolean(String key, String value) {
        String propStr = value.trim();

        if (propStr.equalsIgnoreCase("true") || propStr.equalsIgnoreCase("yes") || propStr.equalsIgnoreCase("ja")) {
            return true;
        } else if (propStr.equalsIgnoreCase("false")
                || propStr.equalsIgnoreCase("no")
                || propStr.equalsIgnoreCase("nein")) {
            return false;
        } else {
            throw new ConfigException("The property " + key + " must be true or false.");
        }
    }

    public Config(Properties props) {
        this.props = props;
        checkForUnknownKeys();
        String destinationStr = getProp(DESTINATION.key);
        String logFileStr = props.getProperty(LOGFILE.key, "").trim();
        sleepBetweenFilesMS = getLongProp(SLEEP_BETWEEN_FILES_MS.key, 0, 0);
        logAfterProcessedFiles = getLongProp(LOG_AFTER_PROCESSED_FILES.key, 500, 0);
        continuous = getBooleanProp(CONTINUOUS.key, false);
        sleepBetweenRunsMS = getLongProp(SLEEP_BETWEEN_RUNS_MS.key, 1000, 0);
        destination = new File(destinationStr);
        logFile = logFileStr.isEmpty() ? null : new File(logFileStr);

        if (destination.exists() && !destination.isDirectory()) {
            throw new ConfigException("The destination \"" + destinationStr + "\" is not a directory.");
        }

        if (destination.exists() && !destination.canWrite()) {
            throw new ConfigException("The destination directory \"" + destinationStr + "\" is not writable.");
        }

        for (String sourceStr : getNumberedProps(SOURCE.key)) {
            File source = new File(sourceStr);

            if (!source.exists()) {
                throw new ConfigException("The path \"" + sourceStr + "\" does not exist.");
            }

            if (!source.isDirectory()) {
                throw new ConfigException("The path \"" + sourceStr + "\" is not a directory.");
            }

            if (!source.canRead()) {
                throw new ConfigException("The path \"" + sourceStr + "\" is not readable.");
            }

            sources.add(source);
        }

        if (sources.isEmpty()) {
            throw new ConfigException("The configuration has no source entry (source0, source1, ...).");
        }

        for (String exclusionStr : getNumberedProps(EXCLUDE.key)) {
            String exclusion = exclusionStr.trim();
            if (!exclusion.isEmpty()) {
                exclusions.add(new Exclusion(exclusion));
            }
        }
    }

    public void warnOnMeaninglessProperties(Logger logger) {
        if (!continuous && props.containsKey(SLEEP_BETWEEN_RUNS_MS.key)) {
            logger.warn("The property \"" + SLEEP_BETWEEN_RUNS_MS.key
                    + "\" is set. This only makes sense if property \"" + CONTINUOUS.key + "\" is set to \"true\".");
        }
    }

    private void checkForUnknownKeys() {
        List<String> unknownKeys = new ArrayList<>();

        for (String key : props.stringPropertyNames()) {
            if (!isKnownConfigKey(key)) {
                unknownKeys.add(key);
            }
        }

        if (!unknownKeys.isEmpty()) {
            StringBuilder msg =
                    new StringBuilder("The configurationfile contains unknown keys: " + String.join(", ", unknownKeys));
            msg.append("\nValid keys are:");
            for (String key : ConfigItem.getKeys()) {
                msg.append("\n  " + key);
            }
            for (String prefix : ConfigItem.getNumberedKeys()) {
                msg.append("\n  " + prefix + "<n>  (e.g. " + prefix + "0, " + prefix + "1, ...)");
            }
            throw new ConfigException(msg.toString());
        }
    }

    private List<String> getNumberedProps(String prefix) {
        TreeMap<Integer, String> keysByNumber = new TreeMap<>();

        for (String key : props.stringPropertyNames()) {
            if (key.matches(prefix + "\\d+")) {
                String other = keysByNumber.put(Integer.parseInt(key.substring(prefix.length())), key);
                if (other != null) {
                    throw new ConfigException("The keys \"" + other + "\" and \"" + key + "\" have the same number.");
                }
            }
        }

        return keysByNumber.values().stream().map(props::getProperty).toList();
    }

    private String getProp(String key) {
        return getProp(key, null);
    }

    private String getProp(String key, String defaultValue) {
        if (!props.containsKey(key)) {
            if (defaultValue == null) {
                ConfigItem item = ConfigItem.getItem(key);
                String title = item == null ? "" : " (" + item.title + ")";
                throw new ConfigException("The property \"" + key + "\"" + title + " is missing.");
            } else {
                return defaultValue;
            }
        }

        return props.getProperty(key);
    }

    private long getLongProp(String key, long defaultValue, long minValue) {
        String propStr = getProp(key, "" + defaultValue).trim();
        long prop = 0;
        try {
            prop = Long.parseLong(propStr);
        } catch (NumberFormatException e) {
            throw new ConfigException("The property " + key + " is not numeric.");
        }

        if (prop < minValue) {
            throw new ConfigException("The minimum value for property " + key + " is " + minValue);
        }
        return prop;
    }

    private boolean getBooleanProp(String key, boolean defaultValue) {
        return parseBoolean(key, getProp(key, "" + defaultValue));
    }

    public File getDestination() {
        return destination;
    }

    public File getLogFile() {
        return logFile;
    }

    public List<File> getSources() {
        return Collections.unmodifiableList(sources);
    }

    public List<Exclusion> getExclusions() {
        return Collections.unmodifiableList(exclusions);
    }

    public long getSleepBetweenFilesMS() {
        return sleepBetweenFilesMS;
    }

    public long getLogAfterProcessedFiles() {
        return logAfterProcessedFiles;
    }

    public boolean isContinuous() {
        return continuous;
    }

    public long getSleepBetweenRunsMS() {
        return sleepBetweenRunsMS;
    }
}
