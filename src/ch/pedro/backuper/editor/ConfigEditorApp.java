package ch.pedro.backuper.editor;

import ch.pedro.backuper.config.Config;
import ch.pedro.backuper.config.ConfigException;
import ch.pedro.backuper.utils.OsUtil;
import java.io.*;
import java.util.List;
import java.util.Properties;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Label;
import javafx.scene.control.Menu;
import javafx.scene.control.MenuBar;
import javafx.scene.control.MenuItem;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.SeparatorMenuItem;
import javafx.scene.input.KeyCombination;
import javafx.scene.layout.BorderPane;
import javafx.stage.FileChooser;
import javafx.stage.Stage;

public class ConfigEditorApp extends Application {
    private Stage stage;
    private ConfigForm form;
    private File currentFile;
    private boolean modified;
    private boolean loading;
    private final Label status = new Label();
    private final MenuItem save = new MenuItem("Save");
    private final MenuItem saveAs = new MenuItem("Save As…");

    public static void show() {
        Application.launch(ConfigEditorApp.class);
    }

    /** Opens the editor and loads the given configuration file right away. */
    public static void show(File configFile) {
        Application.launch(ConfigEditorApp.class, configFile.getAbsolutePath());
    }

    @Override
    public void start(Stage stage) {
        this.stage = stage;
        form = new ConfigForm(this::onChange);

        MenuItem open = new MenuItem("Open…");
        open.setAccelerator(KeyCombination.keyCombination("Shortcut+O"));
        open.setOnAction(_ -> open());
        save.setAccelerator(KeyCombination.keyCombination("Shortcut+S"));
        save.setOnAction(_ -> save());
        saveAs.setOnAction(_ -> saveAs());
        MenuItem exit = new MenuItem("Exit");
        exit.setOnAction(_ -> {
            if (confirmDiscardChanges()) {
                Platform.exit();
            }
        });
        MenuBar menuBar = new MenuBar(new Menu("File", null, open, save, saveAs, new SeparatorMenuItem(), exit));

        status.setWrapText(true);
        status.setPadding(new Insets(6, 12, 6, 12));
        status.setMaxWidth(Double.MAX_VALUE);

        ScrollPane scroll = new ScrollPane(form.getRoot());
        scroll.setFitToWidth(true);

        BorderPane root = new BorderPane(scroll);
        root.setTop(menuBar);
        root.setBottom(status);

        stage.setScene(new Scene(root, 760, 640));
        stage.getIcons().setAll(AppIcon.load());
        stage.setOnCloseRequest(event -> {
            if (!confirmDiscardChanges()) {
                event.consume();
            }
        });
        validate();
        updateTitle();
        stage.show();
        bringToFrontOnWindows();

        // file given on the command line (-e): load it once the window is visible, so error dialogs have an owner
        List<String> args = getParameters().getRaw();
        if (!args.isEmpty()) {
            Platform.runLater(() -> load(new File(args.getFirst())));
        }
    }

    /**
     * Started from a console, Windows opens the editor behind the console window (foreground lock; toFront() does not
     * help). Briefly setting "always on top" brings it to the front, but the keyboard focus stays in the console.
     */
    private void bringToFrontOnWindows() {
        if (OsUtil.isWindows()) {
            stage.setAlwaysOnTop(true);
            // reset in the next pulse, otherwise the editor would stay in front of all other windows
            Platform.runLater(() -> stage.setAlwaysOnTop(false));
        }
    }

    private void onChange() {
        if (!loading) {
            modified = true;
        }
        validate();
        updateTitle();
    }

    /** Checks the form with the same rules Backuper uses at startup; saving is only possible if they pass. */
    private boolean validate() {
        try {
            new Config(form.toProperties());
            status.setText("The configuration is plausible and can be saved.");
            status.setStyle("-fx-text-fill: darkgreen;");
            setSaveEnabled(true);
            return true;
        } catch (ConfigException e) {
            status.setText(e.getMessage());
            status.setStyle("-fx-text-fill: firebrick;");
            setSaveEnabled(false);
            return false;
        }
    }

    private void setSaveEnabled(boolean enabled) {
        save.setDisable(!enabled);
        saveAs.setDisable(!enabled);
    }

    private void open() {
        if (!confirmDiscardChanges()) {
            return;
        }

        FileChooser chooser = fileChooser("Open configuration");
        File file = chooser.showOpenDialog(stage);
        if (file != null) {
            load(file);
        }
    }

    private void load(File file) {
        Properties props = new Properties();
        try (InputStream is = new FileInputStream(file)) {
            props.load(is);
        } catch (IOException | IllegalArgumentException e) {
            showError("The file \"" + file + "\" could not be read.\n" + e.getMessage());
            return;
        }

        loading = true;
        List<String> warnings;
        try {
            warnings = form.load(props);
        } finally {
            loading = false;
        }
        currentFile = file;
        modified = false;
        validate();
        updateTitle();

        if (!warnings.isEmpty()) {
            Alert alert = new Alert(Alert.AlertType.WARNING, String.join("\n", warnings));
            alert.initOwner(stage);
            alert.setHeaderText("The file was loaded with warnings");
            alert.showAndWait();
        }
    }

    private boolean save() {
        if (currentFile == null) {
            return saveAs();
        }
        return writeTo(currentFile);
    }

    private boolean saveAs() {
        FileChooser chooser = fileChooser("Save configuration");
        if (currentFile != null) {
            chooser.setInitialFileName(currentFile.getName());
        }
        File file = chooser.showSaveDialog(stage);
        return file != null && writeTo(file);
    }

    private boolean writeTo(File file) {
        // the menu items are disabled for invalid configurations, but check again to be sure
        if (!validate()) {
            showError("The configuration is not plausible and can not be saved.\n" + status.getText());
            return false;
        }
        try (OutputStream os = new FileOutputStream(file)) {
            form.toProperties().store(os, "Backuper configuration");
        } catch (IOException e) {
            showError("The file \"" + file + "\" could not be written.\n" + e.getMessage());
            return false;
        }
        currentFile = file;
        modified = false;
        updateTitle();
        return true;
    }

    /** Asks what to do with unsaved changes; returns false if the user cancels. */
    private boolean confirmDiscardChanges() {
        if (!modified) {
            return true;
        }
        ButtonType saveButton = new ButtonType("Save");
        ButtonType discardButton = new ButtonType("Discard");
        Alert alert = new Alert(
                Alert.AlertType.CONFIRMATION,
                "The configuration has unsaved changes.",
                saveButton,
                discardButton,
                ButtonType.CANCEL);
        alert.initOwner(stage);
        alert.setHeaderText("Save changes?");
        ButtonType answer = alert.showAndWait().orElse(ButtonType.CANCEL);
        if (answer == saveButton) {
            return save();
        }
        return answer == discardButton;
    }

    private FileChooser fileChooser(String title) {
        FileChooser chooser = new FileChooser();
        chooser.setTitle(title);
        chooser.getExtensionFilters()
                .addAll(
                        new FileChooser.ExtensionFilter("Configuration files", "*.cfg", "*.properties"),
                        new FileChooser.ExtensionFilter("All files", "*"));
        File dir = currentFile != null ? currentFile.getAbsoluteFile().getParentFile() : new File(".");
        if (dir != null && dir.isDirectory()) {
            chooser.setInitialDirectory(dir.getAbsoluteFile());
        }
        return chooser;
    }

    private void updateTitle() {
        String name = currentFile == null ? "New configuration" : currentFile.getAbsolutePath();
        stage.setTitle((modified ? "* " : "") + name + " – Backuper");
    }

    private void showError(String message) {
        Alert alert = new Alert(Alert.AlertType.ERROR, message);
        alert.initOwner(stage);
        alert.setHeaderText(null);
        alert.showAndWait();
    }
}
