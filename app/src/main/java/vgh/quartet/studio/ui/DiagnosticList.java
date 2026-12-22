package vgh.quartet.studio.ui;

import javafx.beans.binding.Bindings;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.input.Clipboard;
import javafx.scene.input.ClipboardContent;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.scene.text.Text;
import javafx.scene.text.TextFlow;
import org.kordamp.ikonli.javafx.FontIcon;
import vgh.quartet.studio.model.RunResult;
import vgh.quartet.studio.model.RunResult.ErrorRecord;

import java.util.ResourceBundle;
import java.util.Set;
import java.util.function.Consumer;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/** Keep compiler messages verbatim. Only Studio's own context is localized. */
final class DiagnosticList extends ListView<DiagnosticList.Item> {
    record Failure(String key, String reason, int timeout) {}

    record Item(String message, String context, String detail, ErrorRecord source) {
        String description() {
            String title = context.isBlank() ? message : message + "  ·  " + context;
            return detail.isBlank() ? title : title + System.lineSeparator() + detail;
        }
    }

    DiagnosticList(ResourceBundle labels, RunResult result, Failure failure, String exception,
                   Consumer<ErrorRecord> navigate) {
        setId("diagnosticList");
        setAccessibleText(labels.getString("errors"));
        if (failure != null) {
            String title = labels.getString(failure.key()).replace("{timeout}", Integer.toString(failure.timeout()));
            String hint = "launchFailed".equals(failure.key()) ? labels.getString("launchHint") : "";
            getItems().add(new Item(title, hint, failure.reason(), null));
        } else {
            getItems().setAll(result.errors().stream().map(error -> describe(labels, result, error, exception)).toList());
        }
        // An uppercase word in a syntax message is only a token name if the compiler reported it.
        boolean syntax = result != null && result.errors().stream().anyMatch(e -> "syntax".equals(e.phase()));
        Set<String> tokenTypes = syntax ? result.tokens().stream()
                .map(RunResult.TokenRecord::type).collect(Collectors.toSet()) : Set.of();
        setCellFactory(list -> new DiagnosticCell(list, tokenTypes));
        getSelectionModel().setSelectionMode(SelectionMode.MULTIPLE);
        getSelectionModel().selectedItemProperty().addListener((o, previous, item) -> {
            if (item != null && item.source() != null) navigate.accept(item.source());
        });
    }

    private static Item describe(ResourceBundle labels, RunResult result, ErrorRecord error, String exception) {
        String phase = error.phase() == null ? "" : error.phase();
        if ("exit".equals(phase) && error.line() == 0) {
            String title = result.rawOutput().contains("No module named 'ply'") ? "missingPly" : "processFailed";
            String detail = labels.getString("exit") + " " + error.message();
            if (!result.rawOutput().isBlank()) detail += "  ·  " + labels.getString("seeLog");
            return new Item(labels.getString(title), detail, exception, null);
        }
        String context = switch (phase) {
            case "lexical", "syntax", "semantic" -> labels.getString(phase);
            case "IR" -> labels.getString("ir");
            default -> phase;
        };
        if (error.line() > 0) {
            if (!context.isBlank()) context += "  ·  ";
            context += labels.getString("ln") + " " + error.line() + "   " + labels.getString("col") + " " + error.col();
        }
        return new Item(error.message(), context, "", error);
    }

    void copySelection() {
        var selected = getSelectionModel().getSelectedItems();
        if (selected.isEmpty()) return;
        var clipboard = new ClipboardContent();
        clipboard.putString(selected.stream().map(Item::description).collect(Collectors.joining(System.lineSeparator())));
        Clipboard.getSystemClipboard().setContent(clipboard);
    }

    private static final class DiagnosticCell extends ListCell<Item> {
        // A code label wraps as one unit. Leave longer fragments as ordinary, wrappable text.
        private static final Pattern FRAGMENT = Pattern.compile(
                "`(?<code>[^`\\r\\n]{1,32})`"
                + "|(?<![\\p{L}\\p{N}_])(?<quote>['\"])(?<quoted>[^\\s'\"]{1,32})\\k<quote>(?![\\p{L}\\p{N}_])"
                + "|\\b[A-Z][A-Z_0-9]{0,31}\\b");
        private final Set<String> tokenTypes;
        private final TextFlow message = new TextFlow();
        private final Label context = new Label();
        private final Label detail = new Label();
        private final HBox row = new HBox(8, new FontIcon("fas-exclamation-circle"), new VBox(4, message, context, detail));

        DiagnosticCell(ListView<Item> list, Set<String> tokenTypes) {
            this.tokenTypes = tokenTypes;
            // Reserve room for the vertical scrollbar and keep long paths inside the pane.
            row.prefWidthProperty().bind(Bindings.createDoubleBinding(
                    () -> Math.max(0, list.getWidth() - snappedLeftInset() - snappedRightInset() - 16),
                    list.widthProperty(), insetsProperty()));
            setContentDisplay(ContentDisplay.GRAPHIC_ONLY);
            message.getStyleClass().add("diagnostic-message");
            context.setWrapText(true);
            context.getStyleClass().add("diagnostic-context");
            detail.setWrapText(true);
            detail.getStyleClass().add("diagnostic-detail");
            row.setMouseTransparent(true);
            row.setAlignment(Pos.BASELINE_LEFT);
        }

        private void showMessage(Item item) {
            var parts = message.getChildren();
            parts.clear();
            String text = item.message();
            boolean syntax = item.source() != null && "syntax".equals(item.source().phase());
            var match = FRAGMENT.matcher(text);
            int start = 0;
            while (match.find()) {
                String code = match.group("code");
                if (code == null) code = match.group("quoted");
                if (code == null) {
                    if (!syntax || !tokenTypes.contains(match.group())) continue;
                    code = match.group();
                }
                if (code.isBlank()) continue;
                if (match.start() > start) parts.add(new Text(text.substring(start, match.start())));
                var span = new Label(code);
                span.getStyleClass().add("inline-code");
                parts.add(span);
                start = match.end();
            }
            if (start < text.length()) parts.add(new Text(text.substring(start)));
        }

        @Override protected double computePrefHeight(double width) {
            if (isEmpty()) return 32;
            return snappedTopInset() + row.prefHeight(row.getPrefWidth()) + snappedBottomInset();
        }

        @Override protected void updateItem(Item item, boolean empty) {
            super.updateItem(item, empty);
            if (empty || item == null) {
                setGraphic(null);
                setAccessibleText(null);
                return;
            }
            showMessage(item);
            context.setText(item.context());
            context.setManaged(!item.context().isBlank());
            context.setVisible(context.isManaged());
            detail.setText(item.detail());
            detail.setManaged(!item.detail().isBlank());
            detail.setVisible(detail.isManaged());
            setGraphic(row);
            setAccessibleText(item.description());
        }
    }
}
