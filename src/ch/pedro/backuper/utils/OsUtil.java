package ch.pedro.backuper.utils;

import java.util.Locale;

public class OsUtil {
    private OsUtil() {}

    public static boolean isWindows() {
        return System.getProperty("os.name", "").toLowerCase(Locale.ROOT).startsWith("windows");
    }
}
