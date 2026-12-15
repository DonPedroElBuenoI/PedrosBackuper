package ch.pedro.backuper.copier;

import ch.pedro.backuper.config.Config;
import ch.pedro.backuper.config.Exclusion;
import ch.pedro.backuper.log.Logger;
import java.io.File;
import java.nio.file.Files;
import java.util.Date;

public class DirectoryCopier extends Copier {
    private static final String delName = "_deleted_";

    protected DirectoryCopier(File source, File dest, Config config, Logger logger) {
        super(source, dest, config, logger);
    }

    @Override
    public void doCopy() {
        String newdestName = dest.getAbsolutePath() + File.separator + source.getName();
        File newdest = new File(newdestName);

        if (newdest.exists()) {
            if (!newdest.isDirectory()) {
                log.err("Trying to copy a directory to file \"" + newdestName + "\".");
                return;
            }

            if (!newdest.canWrite()) {
                log.err("Can not write to directory \"" + newdestName + "\".");
                return;
            }

            for (File destChild : newdest.listFiles()) {
                if (!destChild.getName().endsWith(delName)
                        && !destChild.getName().endsWith(oldName)) {
                    boolean foundInSrc = false;

                    for (File srcChild : source.listFiles()) {
                        if (srcChild.getName().equals(destChild.getName())) {
                            foundInSrc = true;
                        }
                    }

                    if (!foundInSrc) {
                        String newName = destChild.getAbsolutePath() + "_" + sdf.format(new Date()) + delName;
                        destChild.renameTo(new File(newName));
                        log.info("Deleted file renamed to \"" + newName + "\".");
                    }
                }
            }
        } else {
            if (newdest.mkdir()) {
                log.info("Directory \"" + newdestName + "\" created.");
            } else {
                log.err("Can not create directory \"" + newdestName + "\".");
                return;
            }
        }

        sleep();

        for (File child : source.listFiles()) {
            String matchedPattern = findExclusion(child.getName());
            if (matchedPattern != null) {
                if (!config.isSuppressExcludedMessage()) {
                    log.info("Excluded " + (child.isDirectory() ? "directory" : "file") + " \""
                            + child.getAbsolutePath() + "\" (pattern \"" + matchedPattern + "\").");
                }
                continue;
            }
            if (child.isDirectory() && Files.isSymbolicLink(child.toPath())) {
                log.info("Skipped directory symlink \"" + child.getAbsolutePath() + "\".");
                continue;
            }
            Copier.getCopier(child, newdest, config, log).doCopy();
        }
    }

    private String findExclusion(String name) {
        for (Exclusion e : config.getExclusions()) {
            if (e.matches(name)) {
                return e.getWildcard();
            }
        }
        return null;
    }
}
