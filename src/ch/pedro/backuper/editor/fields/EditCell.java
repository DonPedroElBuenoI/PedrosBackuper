package ch.pedro.backuper.editor.fields;

import java.util.function.Consumer;
import javafx.scene.control.ListCell;
import javafx.scene.control.TextField;
import javafx.scene.input.KeyCode;

/**
 * List cell that is edited with a text field. Unlike TextFieldListCell, the text is also taken over when the field
 * loses the focus (e.g. by clicking another button), not only with Enter. Escape discards the input.
 *
 * <p>The list item is only changed when the input is taken over. So that the input can be checked while typing,
 * {@code onTyping} is called with the current text on every change; after Escape it is called with the old value.
 */
public class EditCell extends ListCell<String> {
    private final TextField field = new TextField();
    private final Consumer<String> onTyping;
    private String typedText;

    public EditCell(Consumer<String> onTyping) {
        this.onTyping = onTyping;
        field.setOnAction(_ -> commitEdit(field.getText()));
        field.setOnKeyPressed(event -> {
            if (event.getCode() == KeyCode.ESCAPE) {
                cancelEdit();
            }
        });
        field.focusedProperty().addListener((_, _, focused) -> {
            if (!focused && isEditing()) {
                commitEdit(field.getText());
            }
        });
        field.textProperty().addListener((_, _, text) -> {
            if (isEditing() && !text.equals(typedText)) {
                typedText = text;
                onTyping.accept(text);
            }
        });
    }

    @Override
    public void startEdit() {
        super.startEdit();
        if (isEditing()) {
            typedText = getItem();
            field.setText(getItem());
            setText(null);
            setGraphic(field);
            field.requestFocus();
            field.selectAll();
        }
    }

    @Override
    public void cancelEdit() {
        super.cancelEdit();
        setText(getItem());
        setGraphic(null);
        if (!getItem().equals(typedText)) {
            onTyping.accept(getItem()); // the typed text is discarded
        }
    }

    @Override
    protected void updateItem(String item, boolean empty) {
        super.updateItem(item, empty);
        if (empty) {
            setText(null);
            setGraphic(null);
        } else if (isEditing()) {
            field.setText(item);
            setText(null);
            setGraphic(field);
        } else {
            setText(item);
            setGraphic(null);
        }
    }
}
