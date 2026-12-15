package ch.pedro.backuper.editor;

import static ch.pedro.backuper.config.ConfigItem.*;

import ch.pedro.backuper.config.Config;
import ch.pedro.backuper.config.ConfigException;
import ch.pedro.backuper.config.ConfigItem;
import ch.pedro.backuper.editor.fields.EditCell;
import java.io.File;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Properties;
import java.util.function.UnaryOperator;
import javafx.collections.FXCollections;
import javafx.collections.ListChangeListener;
import javafx.collections.ObservableList;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.geometry.VPos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.Label;
import javafx.scene.control.ListView;
import javafx.scene.control.TextField;
import javafx.scene.control.TextFormatter;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.stage.DirectoryChooser;
import javafx.stage.FileChooser;
import javafx.stage.Window;

/** Form with one input per configuration property. */
class ConfigForm {
    private static final UnaryOperator<TextFormatter.Change> DIGITS_ONLY =
            change -> change.getControlNewText().matches("\\d*") ? change : null;

    private final TextField destination = new TextField();
    private final TextField logFile = new TextField();
    private final ObservableList<String> sources = FXCollections.observableArrayList();
    private final ObservableList<String> excludes = FXCollections.observableArrayList();
    private final TextField sleepBetweenFilesMS = new TextField();
    private final TextField logAfterProcessedFiles = new TextField();
    private final CheckBox continuous = new CheckBox(CONTINUOUS.explanation);
    private final TextField sleepBetweenRunsMS = new TextField();
    private final CheckBox suppressExcludedMessage = new CheckBox(SUPPRESS_EXCLUDED_MESSAGE.explanation);
    private final ListView<String> sourcesList = editableList(sources);
    private final ListView<String> excludesList = editableList(excludes);
    private final GridPane root = new GridPane();
    private final Runnable onChange;
    /** The text in the list cell that is being edited, see onTyping(). */
    private String editText;

    ConfigForm(Runnable onChange) {
        this.onChange = onChange;
        logFile.setPromptText(LOGFILE.explanation);
        sleepBetweenFilesMS.setPromptText(SLEEP_BETWEEN_FILES_MS.explanation);
        logAfterProcessedFiles.setPromptText(LOG_AFTER_PROCESSED_FILES.explanation);
        sleepBetweenRunsMS.setPromptText(SLEEP_BETWEEN_RUNS_MS.explanation);
        for (TextField field : List.of(sleepBetweenFilesMS, logAfterProcessedFiles, sleepBetweenRunsMS)) {
            field.setTextFormatter(new TextFormatter<String>(DIGITS_ONLY));
        }

        root.setHgap(8);
        root.setVgap(8);
        root.setPadding(new Insets(12));
        ColumnConstraints labelColumn = new ColumnConstraints();
        ColumnConstraints inputColumn = new ColumnConstraints();
        inputColumn.setHgrow(Priority.ALWAYS);
        root.getColumnConstraints().addAll(labelColumn, inputColumn);

        int row = 0;
        addRow(row++, SOURCE, sourcesEditor());
        addRow(row++, DESTINATION, withButton(destination, this::chooseDestination));
        addRow(row++, EXCLUDE, excludesEditor());
        addRow(row++, SUPPRESS_EXCLUDED_MESSAGE, suppressExcludedMessage);
        addRow(row++, LOGFILE, withButton(logFile, this::chooseLogFile));
        addRow(row++, LOG_AFTER_PROCESSED_FILES, logAfterProcessedFiles);
        addRow(row++, SLEEP_BETWEEN_FILES_MS, sleepBetweenFilesMS);
        addRow(row++, CONTINUOUS, continuous);
        addRow(row, SLEEP_BETWEEN_RUNS_MS, sleepBetweenRunsMS);

        for (TextField field :
                List.of(destination, logFile, sleepBetweenFilesMS, logAfterProcessedFiles, sleepBetweenRunsMS)) {
            field.textProperty().addListener((_, _, _) -> onChange.run());
        }
        sources.addListener((ListChangeListener<String>) _ -> onChange.run());
        excludes.addListener((ListChangeListener<String>) _ -> onChange.run());
        continuous.selectedProperty().addListener((_, _, _) -> onChange.run());
        suppressExcludedMessage.selectedProperty().addListener((_, _, _) -> onChange.run());
        // the pause between runs only makes sense in continuous mode
        sleepBetweenRunsMS.disableProperty().bind(continuous.selectedProperty().not());
    }

    Node getRoot() {
        return root;
    }

    /**
     * Fills the form from the properties of a file. Loading is lenient, so that a file with errors can be opened and
     * fixed; the returned warnings describe what could not be taken over.
     */
    List<String> load(Properties props) {
        List<String> warnings = new ArrayList<>();

        destination.setText(props.getProperty(DESTINATION.key, ""));
        logFile.setText(props.getProperty(LOGFILE.key, ""));
        loadNumber(sleepBetweenFilesMS, props, SLEEP_BETWEEN_FILES_MS.key, warnings);
        loadNumber(logAfterProcessedFiles, props, LOG_AFTER_PROCESSED_FILES.key, warnings);
        loadNumber(sleepBetweenRunsMS, props, SLEEP_BETWEEN_RUNS_MS.key, warnings);
        sources.setAll(numberedValues(props, SOURCE.key));
        excludes.setAll(numberedValues(props, EXCLUDE.key));

        loadBoolean(suppressExcludedMessage, props, SUPPRESS_EXCLUDED_MESSAGE.key, warnings);
        loadBoolean(continuous, props, CONTINUOUS.key, warnings);
        if (!continuous.isSelected() && !sleepBetweenRunsMS.getText().isEmpty()) {
            warnings.add(SLEEP_BETWEEN_RUNS_MS.key + " only makes sense if " + CONTINUOUS.key
                    + " is true. It will be removed when saving unless Continuous is checked.");
        }

        for (String key : props.stringPropertyNames()) {
            if (!ConfigItem.isKnownConfigKey(key)) {
                warnings.add("The unknown key \"" + key + "\" will be removed when saving.");
            }
        }

        return warnings;
    }

    /** Booleans are loaded leniently too: an invalid value becomes false with a warning. */
    private static void loadBoolean(CheckBox box, Properties props, String key, List<String> warnings) {
        boolean value = false;
        String valueStr = props.getProperty(key);
        if (valueStr != null) {
            try {
                value = Config.parseBoolean(key, valueStr);
            } catch (ConfigException e) {
                warnings.add(e.getMessage() + " The value \"" + valueStr + "\" was replaced by false.");
            }
        }
        box.setSelected(value);
    }

    /**
     * The numeric fields only accept digits, also for setText(). A value from the file that is not a number is
     * therefore left out with a warning instead of being dropped silently.
     */
    private static void loadNumber(TextField field, Properties props, String key, List<String> warnings) {
        String value = props.getProperty(key, "").trim();
        if (value.matches("\\d*")) {
            field.setText(value);
        } else {
            field.setText("");
            warnings.add("The value \"" + value + "\" of " + key + " is not a number and was removed.");
        }
    }

    /** The properties for the configuration file. Empty inputs are left out. */
    Properties toProperties() {
        Properties props = new Properties();
        putNumbered(props, SOURCE.key, currentValues(sourcesList));
        putIfNotEmpty(props, DESTINATION.key, destination.getText());
        putNumbered(props, EXCLUDE.key, currentValues(excludesList));
        if (suppressExcludedMessage.isSelected()) {
            props.setProperty(SUPPRESS_EXCLUDED_MESSAGE.key, "true");
        }
        putIfNotEmpty(props, LOGFILE.key, logFile.getText());
        putIfNotEmpty(props, LOG_AFTER_PROCESSED_FILES.key, logAfterProcessedFiles.getText());
        putIfNotEmpty(props, SLEEP_BETWEEN_FILES_MS.key, sleepBetweenFilesMS.getText());
        if (continuous.isSelected()) {
            props.setProperty(CONTINUOUS.key, "true");
            // the disabled field keeps its text, so that it is back when Continuous is checked again
            putIfNotEmpty(props, SLEEP_BETWEEN_RUNS_MS.key, sleepBetweenRunsMS.getText());
        }
        return props;
    }

    /** Called by EditCell while typing in a list; the text is only taken over into the list later. */
    private void onTyping(String text) {
        editText = text;
        onChange.run();
    }

    /** The values of the list, including the text that is being typed but not yet taken over. */
    private List<String> currentValues(ListView<String> list) {
        List<String> values = new ArrayList<>(list.getItems());
        int editing = list.getEditingIndex();
        if (editing >= 0 && editing < values.size() && editText != null) {
            values.set(editing, editText);
        }
        return values;
    }

    private static void putIfNotEmpty(Properties props, String key, String value) {
        if (!value.trim().isEmpty()) {
            props.setProperty(key, value.trim());
        }
    }

    private static void putNumbered(Properties props, String prefix, List<String> values) {
        int i = 0;
        for (String value : values) {
            if (!value.trim().isEmpty()) {
                props.setProperty(prefix + i++, value.trim());
            }
        }
    }

    /** Values of prefix0, prefix1, ... sorted by number. Duplicate numbers are kept, so nothing gets lost. */
    private static List<String> numberedValues(Properties props, String prefix) {
        return props.stringPropertyNames().stream()
                .filter(key -> key.matches(prefix + "\\d+"))
                .sorted(Comparator.comparingInt((String key) -> Integer.parseInt(key.substring(prefix.length())))
                        .thenComparing(Comparator.naturalOrder()))
                .map(props::getProperty)
                .toList();
    }

    private void addRow(int row, ConfigItem item, Node input) {
        Label l = new Label(item.title);
        GridPane.setValignment(l, VPos.TOP);
        l.setPadding(new Insets(4, 0, 0, 0));
        root.add(l, 0, row);
        root.add(input, 1, row);
    }

    private Node withButton(TextField field, Runnable action) {
        Button button = new Button("…");
        button.setOnAction(_ -> action.run());
        HBox.setHgrow(field, Priority.ALWAYS);
        return new HBox(4, field, button);
    }

    private Node sourcesEditor() {
        Button addDir = new Button("Add dir…");
        addDir.setOnAction(_ -> {
            File dir = chooseDirectory("Add source directory", lastOf(sources));
            if (dir != null) {
                sources.add(dir.getAbsolutePath());
            }
        });
        Button addFile = new Button("Add file…");
        addFile.setOnAction(_ -> {
            File file = chooseSourceFile(lastOf(sources));
            if (file != null) {
                sources.add(file.getAbsolutePath());
            }
        });
        Label hint = new Label(SOURCE.explanation);
        hint.setStyle("-fx-text-fill: gray;");
        return new VBox(4, listWithButtons(sourcesList, addDir, addFile), hint);
    }

    private Node excludesEditor() {
        Button add = new Button("Add");
        add.setOnAction(_ -> {
            excludes.add("");
            excludesList.getSelectionModel().selectLast();
            excludesList.scrollTo(excludes.size() - 1);
            excludesList.layout();
            excludesList.edit(excludes.size() - 1);
        });
        Label hint = new Label(EXCLUDE.explanation);
        hint.setStyle("-fx-text-fill: gray;");
        return new VBox(4, listWithButtons(excludesList, add), hint);
    }

    private ListView<String> editableList(ObservableList<String> items) {
        ListView<String> list = new ListView<>(items);
        list.setEditable(true);
        list.setCellFactory(_ -> new EditCell(this::onTyping));
        list.setPrefHeight(110);
        return list;
    }

    private static Node listWithButtons(ListView<String> list, Button... addButtons) {
        Button remove = new Button("Remove");
        remove.disableProperty()
                .bind(list.getSelectionModel().selectedItemProperty().isNull());
        remove.setOnAction(_ -> list.getItems().remove(list.getSelectionModel().getSelectedIndex()));
        VBox buttons = new VBox(4, addButtons);
        buttons.getChildren().add(remove);
        for (Node button : buttons.getChildren()) {
            ((Button) button).setMaxWidth(Double.MAX_VALUE);
        }
        buttons.setAlignment(Pos.TOP_CENTER);
        buttons.setMinWidth(80);
        HBox.setHgrow(list, Priority.ALWAYS);
        return new HBox(4, list, buttons);
    }

    private void chooseDestination() {
        File dir = chooseDirectory("Choose destination directory", destination.getText());
        if (dir != null) {
            destination.setText(dir.getAbsolutePath());
        }
    }

    private void chooseLogFile() {
        FileChooser chooser = new FileChooser();
        chooser.setTitle("Choose logfile");
        File current = new File(logFile.getText().trim());
        if (current.getParentFile() != null && current.getParentFile().isDirectory()) {
            chooser.setInitialDirectory(current.getParentFile());
            chooser.setInitialFileName(current.getName());
        }
        File file = chooser.showSaveDialog(window());
        if (file != null) {
            logFile.setText(file.getAbsolutePath());
        }
    }

    private File chooseSourceFile(String start) {
        FileChooser chooser = new FileChooser();
        chooser.setTitle("Add source file");
        File startFile = new File(start.trim());
        File startDir = startFile.isDirectory() ? startFile : startFile.getParentFile();
        if (startDir != null && startDir.isDirectory()) {
            chooser.setInitialDirectory(startDir);
        }
        return chooser.showOpenDialog(window());
    }

    private File chooseDirectory(String title, String start) {
        DirectoryChooser chooser = new DirectoryChooser();
        chooser.setTitle(title);
        File startDir = new File(start.trim());
        if (startDir.isDirectory()) {
            chooser.setInitialDirectory(startDir);
        }
        return chooser.showDialog(window());
    }

    private static String lastOf(List<String> values) {
        return values.isEmpty() ? "" : values.getLast();
    }

    private Window window() {
        return root.getScene() == null ? null : root.getScene().getWindow();
    }
}
