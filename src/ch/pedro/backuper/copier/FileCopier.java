package ch.pedro.backuper.copier;

import ch.pedro.backuper.config.Config;
import ch.pedro.backuper.log.Logger;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.channels.FileChannel;
import java.util.Date;

public class FileCopier extends Copier {
    protected FileCopier(File source, File dest, Config config, Logger logger) {
        super(source, dest, config, logger);
    }

    @Override
    public void doCopy() {
        String newdestName = dest.getAbsolutePath() + File.separator + source.getName();
        File newdest = new File(newdestName);

        if (newdest.exists() && newdest.length() == source.length() && newdest.lastModified() > source.lastModified()) {
            log.fileEquals();
            sleep();
            return;
        }

        File olddest = new File(newdestName + "_" + sdf.format(new Date()) + oldName);
        newdest.renameTo(olddest);
        boolean success = true;

        try (FileChannel inputChannel = new FileInputStream(source).getChannel();
                FileChannel outputChannel = new FileOutputStream(newdest).getChannel()) {
            // Nicht Files.copy() verwenden, da auf Windows die Attribute nicht mit kopiert werden
            outputChannel.transferFrom(inputChannel, 0, inputChannel.size());
        } catch (IOException e) {
            log.err("Unable to copy to file \"" + newdestName + "\". " + e.getMessage());
            success = false;
        }

        if (!success) {
            log.fileFailed();
            return;
        }

        log.info("Copied \"" + source.getAbsolutePath() + "\" to \"" + newdestName + "\"");
        log.fileCopied();
        sleep();
    }
}
