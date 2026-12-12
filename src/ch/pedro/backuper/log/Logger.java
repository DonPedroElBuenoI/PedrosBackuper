package ch.pedro.backuper.log;

import ch.pedro.backuper.utils.Banner;
import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.io.PrintWriter;
import java.nio.charset.Charset;
import java.util.Date;

public class Logger {
    private final File logFile;
    private final long logAfterProcessedFiles;
    private long startNanos;
    private long fileFailed;
    private long fileCopied;
    private long fileEquals;
    private boolean firstRun = true;

    public Logger(File logFile, long logAfterProcessedFiles) {
        this.logFile = logFile;
        this.logAfterProcessedFiles = logAfterProcessedFiles;
    }

    public void start() {
        // ohne Logfile geht das Log nach stdout, dort gibt Backuper das Logo bereits selbst aus
        if (firstRun && logFile != null) {
            append(Banner.text(Charset.defaultCharset()));
        }
        firstRun = false; // im Dauerbetrieb nur beim ersten Durchgang
        info("Backup started =================================================");
        startNanos = System.nanoTime();
        fileFailed = 0;
        fileCopied = 0;
        fileEquals = 0;
    }

    public void err(String msg) {
        log("ERROR", msg);
        if (logFile != null) {
            System.err.println(msg);
        }
    }

    public void warn(String msg) {
        log("WARN ", msg);
    }

    public void info(String msg) {
        log("INFO ", msg);
    }

    private void log(String level, String msg) {
        String line = (new Date()) + "   " + level + "  " + msg;

        if (logFile == null) {
            (level.equals("ERROR") ? System.err : System.out).println(line);
            return;
        }

        append(line + "\n");
    }

    private void append(String text) {
        try (PrintWriter out = new PrintWriter(new FileWriter(logFile, true))) {
            out.write(text);
        } catch (IOException e) {
            System.err.println("Can not write to logfile " + logFile.getAbsolutePath());
            System.exit(99);
        }
    }

    public void fileFailed() {
        fileFailed++;
        intermediateStats();
    }

    public void fileCopied() {
        fileCopied++;
        intermediateStats();
    }

    public void fileEquals() {
        fileEquals++;
        intermediateStats();
    }

    private void intermediateStats() {
        long processed = fileFailed + fileCopied + fileEquals;
        if (logAfterProcessedFiles > 0 && processed % logAfterProcessedFiles == 0) {
            info(processed + " files processed.");
        }
    }

    public void finish() {
        long ms = (System.nanoTime() - startNanos) / 1_000_000;
        String duration = String.format("%dm %02ds %03dms", ms / 60_000, ms / 1000 % 60, ms % 1000);
        info("Backup finished. Files copied=" + fileCopied + " Files equal=" + fileEquals + " Files failed="
                + fileFailed + " Duration=" + duration);
    }
}
