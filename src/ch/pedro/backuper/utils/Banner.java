package ch.pedro.backuper.utils;

import java.io.Console;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;

/**
 * Logo, das im Terminal und beim ersten Backup-Lauf im Logfile ausgegeben wird: gestaffelte Versionen eines Ordners,
 * weil Backuper nie etwas löscht, sondern alte Stände als _old_ bzw. _deleted_ aufbewahrt.
 */
public final class Banner {

    private static final String UNICODE = """
                ┌─────┐
               ┌┴────┐│   ↻
              ┌┴────┐││
              │ ▤▤▤ │┘│   B A C K U P E R
              │ ▤▤▤ │─┘   nothing gets lost
              └─────┘
            """;

    /** Fallback für Terminals, deren Zeichensatz die Rahmenzeichen nicht kennt (z.B. cmd.exe mit Codepage 850). */
    private static final String ASCII = """
                +-----+
               ++----+|   @
              ++----+||
              | ### |+|   B A C K U P E R
              | ### |-+   nothing gets lost
              +-----+
            """;

    private Banner() {}

    /** Gibt das Logo nur aus, wenn interaktiv im Terminal gestartet, damit Cron-Jobs und Umleitungen sauber bleiben. */
    public static void printIfInteractive() {
        Console console = System.console();
        if (console != null && console.isTerminal()) {
            print();
        }
    }

    public static void print() {
        System.out.println(text(charsetOf("stdout.encoding")));
    }

    /** Das Logo in der Variante, die sich im angegebenen Zeichensatz darstellen lässt. */
    public static String text(Charset charset) {
        return charset.newEncoder().canEncode(UNICODE) ? UNICODE : ASCII;
    }

    private static Charset charsetOf(String encodingProperty) {
        try {
            String encoding = System.getProperty(encodingProperty);
            return encoding != null ? Charset.forName(encoding) : Charset.defaultCharset();
        } catch (IllegalArgumentException e) {
            return StandardCharsets.US_ASCII;
        }
    }
}
