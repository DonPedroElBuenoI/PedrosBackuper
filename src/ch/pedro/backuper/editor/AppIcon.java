package ch.pedro.backuper.editor;

import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;
import javafx.scene.image.Image;

/**
 * Fenster-Icon des Konfigurations-Editors, dasselbe Motiv wie das Terminal-Logo: ein Ordner mit gestaffelten älteren
 * Versionen dahinter (Backuper löscht nie, sondern behält _old_ und _deleted_) und einem Sync-Pfeil.
 *
 * <p>Die Icons liegen als PNG-Dateien in den Ressourcen. Zur Laufzeit gezeichnete Bilder (Canvas-Snapshots) gibt
 * JavaFX unter Linux nicht ans Fenster weiter, aus Dateien geladene schon.
 */
final class AppIcon {

    private static final int[] SIZES = {16, 24, 32, 48, 64, 128, 256};
    private static final String PATH = "/ch/pedro/backuper/icons/backuper-%d.png";

    private AppIcon() {}

    /** Lädt alle vorhandenen Größen; das Betriebssystem wählt je nach Ort die passende. */
    static List<Image> load() {
        List<Image> icons = new ArrayList<>();
        for (int size : SIZES) {
            try (InputStream is = AppIcon.class.getResourceAsStream(PATH.formatted(size))) {
                // fehlt ein Icon, startet der Editor trotzdem, dann eben ohne diese Größe
                if (is != null) {
                    icons.add(new Image(is));
                }
            } catch (IOException e) {
                // wie oben: ein Icon ist kein Grund, den Start abzubrechen
            }
        }
        return icons;
    }
}
