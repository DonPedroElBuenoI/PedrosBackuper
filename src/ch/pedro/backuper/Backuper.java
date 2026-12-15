package ch.pedro.backuper;

import ch.pedro.backuper.config.Config;
import ch.pedro.backuper.config.ConfigException;
import ch.pedro.backuper.config.Exclusion;
import ch.pedro.backuper.copier.Copier;
import ch.pedro.backuper.editor.ConfigEditorApp;
import ch.pedro.backuper.log.Logger;
import ch.pedro.backuper.utils.Banner;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.Properties;

public class Backuper {

    static void main(String[] args) {
        if (args.length == 0) {
            ConfigEditorApp.show();
            return;
        }

        if (args.length == 2 && "-e".equals(args[0])) {
            ConfigEditorApp.show(new File(args[1]));
            return;
        }

        if (1 != args.length) {
            errorexit();
        }

        Banner.printIfInteractive();
        new Backuper(args[0]).backup();
    }

    private Config config;
    private final Logger logger;

    private Backuper(String configfileName) {
        File configFile = new File(configfileName);

        if (!configFile.exists() || !configFile.canRead() || !configFile.isFile()) {
            errorexit();
        }

        Properties props = new Properties();

        try (InputStream is = new FileInputStream(configFile)) {
            props.load(is);
        } catch (IOException e) {
            e.printStackTrace();
            errorexit();
        }

        try {
            config = new Config(props);
        } catch (ConfigException e) {
            System.err.println(e.getMessage());
            System.exit(5);
        }

        createMissingFiles();

        logger = new Logger(config.getLogFile(), config.getLogAfterProcessedFiles());
        config.warnOnMeaninglessProperties(logger);

        for (Exclusion exclusion : config.getExclusions()) {
            logger.info("Exclusion \"" + exclusion.getWildcard() + "\" active.");
        }
    }

    private void backup() {

        runBackup();

        while (config.isContinuous()) {
            sleepBetweenRuns(config.getSleepBetweenRunsMS());
            runBackup();
        }
    }

    private void runBackup() {
        logger.start();

        for (File source : config.getSources()) {
            Copier.getCopier(source, config.getDestination(), config, logger).doCopy();
            logger.info("Source " + (source.isDirectory() ? "directory" : "file") + " \"" + source.getAbsolutePath()
                    + "\" processed.");
        }

        logger.finish();
    }

    private void createMissingFiles() {
        File destination = config.getDestination();
        if (!destination.exists()) {
            if (destination.mkdirs()) {
                System.out.println("Directory \"" + destination.getPath() + "\" created.");
            } else {
                System.err.println("Can not create destination directory \"" + destination.getPath() + "\".");
                System.exit(5);
            }
        }

        File logFile = config.getLogFile();
        if (logFile != null && !logFile.exists()) {
            try {
                if (logFile.createNewFile()) {
                    System.out.println("Logfile \"" + logFile.getPath() + "\" created.");
                }
            } catch (IOException e) {
                System.err.println("The logfile \"" + logFile.getPath() + "\" could not be created: " + e.getMessage());
                System.exit(5);
            }
        }
    }

    private void sleepBetweenRuns(long ms) {
        if (ms == 0) {
            return;
        }
        try {
            Thread.sleep(ms);
        } catch (InterruptedException _) {
        }
    }

    private static void errorexit() {
        Banner.print();
        System.err.println("usage: java ch.pedro.backuper.Backuper configfilename");
        System.err.println("       java ch.pedro.backuper.Backuper                 (opens the configuration editor)");
        System.err.println(
                "       java ch.pedro.backuper.Backuper -e configfilename   (opens configfilename in the editor)");
        System.exit(1);
    }
}
