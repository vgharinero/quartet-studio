package vgh.quartet.studio.ui;

import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.*;
import javafx.scene.input.Clipboard;
import javafx.scene.input.ClipboardContent;
import javafx.scene.layout.HBox;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.stage.Modality;
import javafx.stage.Window;
import org.kordamp.ikonli.javafx.FontIcon;

import java.util.ResourceBundle;

import static javafx.scene.control.ButtonBar.ButtonData.*;

/** Shared dialog layout. JavaFX retains platform button ordering and Escape handling. */
final class StudioDialog extends Dialog<ButtonType> {
    private final VBox body = new VBox(16);
    private final ResourceBundle labels;

    StudioDialog(Window owner, ResourceBundle labels, String title, Node graphic, String subtitle, Modality mode) {
        this.labels = labels;
        initModality(mode);
        StudioTheme.own(this, owner);
        setTitle("Quartet Studio");
        var pane = getDialogPane();
        pane.getStyleClass().add("studio-dialog");
        pane.setPrefWidth(528);
        var heading = new VBox(4, label(title, "dialog-title"));
        heading.setAlignment(Pos.CENTER_LEFT);
        if (!subtitle.isBlank()) heading.getChildren().add(label(subtitle, "dialog-subtitle"));
        var header = new HBox(12, graphic, heading);
        header.setAlignment(Pos.CENTER_LEFT);
        header.getStyleClass().add("dialog-heading");
        body.getStyleClass().add("dialog-body");
        var scroll = new ScrollPane(body);
        scroll.getStyleClass().add("dialog-scroll");
        scroll.setFitToWidth(true);
        scroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        scroll.setMaxHeight(Math.clamp(owner.getHeight() - 208, 180, 480));
        pane.setContent(new VBox(header, scroll));
        setOnShowing(event -> {
            // ScrollPane otherwise measures unwrapped text and clips even short messages.
            pane.applyCss();
            double height = Math.ceil(body.prefHeight(pane.getPrefWidth()));
            scroll.setPrefViewportHeight(Math.min(height, scroll.getMaxHeight()));
            scroll.setFocusTraversable(height > scroll.getMaxHeight());
        });
    }

    static StackPane icon(String glyph, String tone) {
        var badge = new StackPane(new FontIcon(glyph));
        badge.getStyleClass().addAll("dialog-icon", tone);
        return badge;
    }

    static Label label(String text, String style) {
        var label = new Label(text);
        label.setWrapText(true);
        label.getStyleClass().add(style);
        label.setMaxWidth(Double.MAX_VALUE);
        return label;
    }

    void add(Node... nodes) { body.getChildren().addAll(nodes); }

    private ButtonType action(String key, ButtonBar.ButtonData data, String style) {
        var type = new ButtonType(labels.getString(key), data);
        getDialogPane().getButtonTypes().add(type);
        var button = (Button) getDialogPane().lookupButton(type);
        if (!style.isEmpty()) button.getStyleClass().add(style);
        return type;
    }

    void closeAction() {
        var close = action("close", CANCEL_CLOSE, "");
        ((Button) getDialogPane().lookupButton(close)).setDefaultButton(true);
    }

    static boolean trust(Window owner, ResourceBundle labels, String path) {
        var dialog = new StudioDialog(owner, labels, labels.getString("trustTitle"),
                icon("fas-shield-alt", "warning"), "", Modality.WINDOW_MODAL);
        dialog.add(label(labels.getString("trust"), "dialog-message"), label(path, "dialog-detail"));
        var cancel = dialog.action("cancel", CANCEL_CLOSE, "");
        var open = dialog.action("project", OK_DONE, "primary");
        return dialog.showAndWait().orElse(cancel) == open;
    }

    enum Changes { SAVE, DISCARD, CANCEL }

    static Changes unsaved(Window owner, ResourceBundle labels, String path) {
        var dialog = new StudioDialog(owner, labels, labels.getString("replace"),
                icon("fas-save", "info"), "", Modality.WINDOW_MODAL);
        dialog.add(label(path, "dialog-detail"));
        // ButtonData.NO also acts as a cancel button. Only an explicit click or key activation may discard.
        var discard = dialog.action("discard", LEFT, "discard");
        var save = dialog.action("saveNow", OK_DONE, "primary");
        var cancel = dialog.action("cancel", CANCEL_CLOSE, "");
        var choice = dialog.showAndWait().orElse(cancel);
        if (choice == save) return Changes.SAVE;
        return choice == discard ? Changes.DISCARD : Changes.CANCEL;
    }

    static void error(Window owner, ResourceBundle labels, String key, String reason) {
        String title = labels.getString("invalid".equals(key) ? "invalidTitle" : key);
        var dialog = new StudioDialog(owner, labels, title, icon("fas-exclamation-circle", "error"),
                "", Modality.WINDOW_MODAL);
        if ("invalid".equals(key)) dialog.add(label(labels.getString(key), "dialog-message"));
        if (reason != null && !reason.isBlank()) {
            dialog.add(label(reason, "dialog-detail"));
            var copy = dialog.action("copy", LEFT, "copy-detail");
            var button = (Button) dialog.getDialogPane().lookupButton(copy);
            button.setGraphic(new FontIcon("fas-copy"));
            button.addEventFilter(javafx.event.ActionEvent.ACTION, event -> {
                event.consume();
                var content = new ClipboardContent();
                content.putString(title + System.lineSeparator() + reason);
                if (Clipboard.getSystemClipboard().setContent(content))
                    button.setGraphic(new FontIcon("fas-check"));
            });
        }
        dialog.closeAction();
        dialog.showAndWait();
    }
}
