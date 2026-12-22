package vgh.quartet.studio.ui;

import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;

import java.util.Locale;
import java.util.function.Function;

/** Shared non-editable selector for the workspace and settings. */
public final class StudioSelect<T> extends ComboBox<T> {
    public StudioSelect() {
        getStyleClass().add("studio-select");
        // Keep the ChoiceBox shortcut alongside the native ComboBox shortcuts.
        addEventFilter(KeyEvent.KEY_PRESSED, event -> {
            if (event.getCode() == KeyCode.SPACE && !isShowing()) {
                show();
                event.consume();
            }
        });
    }

    static void configureLanguages(StudioSelect<String> select) {
        select.getStyleClass().add("language-select");
        select.getItems().setAll("en", "es");
        select.setBadges(code -> code.toUpperCase(Locale.ROOT),
                code -> "es".equals(code) ? "Español" : "English");
    }

    void setBadges(Function<T, String> badgeText, Function<T, String> labelText) {
        setButtonCell(badgeCell(badgeText, labelText));
        setCellFactory(view -> badgeCell(badgeText, labelText));
    }

    private ListCell<T> badgeCell(Function<T, String> badgeText, Function<T, String> labelText) {
        return new ListCell<>() {
            private final Label badge = new Label();
            { badge.getStyleClass().add("select-badge"); }

            @Override protected void updateItem(T value, boolean empty) {
                super.updateItem(value, empty);
                if (empty || value == null) {
                    setGraphic(null);
                    setText(null);
                    setAccessibleText(null);
                    return;
                }
                badge.setText(badgeText.apply(value));
                setGraphic(badge);
                setText(labelText.apply(value));
                setAccessibleText(badge.getText() + " · " + getText());
            }
        };
    }
}
