package ch.pedro.backuper.copier;

import ch.pedro.backuper.config.Config;
import ch.pedro.backuper.log.Logger;
import java.io.File;
import java.text.SimpleDateFormat;

public abstract class Copier {
    protected static final SimpleDateFormat sdf = new SimpleDateFormat("yyyyMMdd_HHmmss");
    protected static final String oldName = "_old_";

    protected File source;
    protected File dest;
    protected Config config;
    protected Logger log;

    public static Copier getCopier(File source, File dest, Config config, Logger logger) {
        if (source.isDirectory()) {
            return new DirectoryCopier(source, dest, config, logger);
        }

        return new FileCopier(source, dest, config, logger);
    }

    protected Copier(File source, File dest, Config config, Logger logger) {
        this.source = source;
        this.dest = dest;
        this.config = config;
        this.log = logger;
    }

    protected void sleep() {
        if (config.getSleepBetweenFilesMS() == 0) {
            return;
        }
        try {
            Thread.sleep(config.getSleepBetweenFilesMS());
        } catch (InterruptedException _) {
        }
    }

    public abstract void doCopy();
}
