package vgh.quartet.studio.ui;

import javafx.beans.property.ObjectProperty;
import javafx.beans.property.SimpleObjectProperty;
import javafx.geometry.Orientation;
import javafx.scene.control.Label;
import javafx.scene.control.SplitPane;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import org.fxmisc.flowless.VirtualizedScrollPane;
import org.fxmisc.richtext.CodeArea;

import java.util.List;
import java.util.ResourceBundle;
import java.util.regex.Pattern;

/** Keep one file and one coordinate system even when a .mini file has two editable regions. */
final class WorksheetEditor {
    private static final Pattern DIVIDER = Pattern.compile("(?m)^[ \\t]*---[ \\t]*(?:\\n|\\z)");
    final CodeArea input = new CodeArea();
    final CodeArea rules = new CodeArea();
    final ObjectProperty<CodeArea> active = new SimpleObjectProperty<>(input);
    private final Label rulesLabel = new Label(), inputLabel = new Label();
    private final SplitPane split = new SplitPane();
    private final VBox inputBox = section(inputLabel, input);
    private final VBox rulesBox = section(rulesLabel, rules);
    private String separator;

    WorksheetEditor() {
        rules.setId("regexRules");
        split.setOrientation(Orientation.VERTICAL);
        split.getItems().add(inputBox);
        for (var area : List.of(input, rules))
            area.focusedProperty().addListener((o, old, focused) -> {
                if (focused) active.set(area);
            });
        showSplit(false);
    }

    SplitPane view() { return split; }

    private static VBox section(Label label, CodeArea area) {
        label.getStyleClass().add("worksheet-label");
        label.setMaxWidth(Double.MAX_VALUE);
        var scroll = new VirtualizedScrollPane<>(area);
        VBox.setVgrow(scroll, Priority.ALWAYS);
        var box = new VBox(label, scroll);
        box.setMinHeight(72);
        return box;
    }

    void localize(ResourceBundle labels) {
        rulesLabel.setText(labels.getString("regexRules"));
        inputLabel.setText(labels.getString("regexInput"));
        rules.setAccessibleText(rulesLabel.getText());
        input.setAccessibleText(separator == null ? null : inputLabel.getText());
    }

    private void showSplit(boolean enabled) {
        if (enabled && split.getItems().size() == 1) {
            split.getItems().addFirst(rulesBox);
            split.setDividerPositions(0.44);
        } else if (!enabled && split.getItems().size() == 2) {
            split.getItems().removeFirst();
        }
        inputLabel.setManaged(enabled);
        inputLabel.setVisible(enabled);
    }


    void load(String source, boolean playground) {
        String text = source.replace("\r\n", "\n").replace('\r', '\n');
        var divider = DIVIDER.matcher(text);
        // Leave malformed files intact so the lexer can diagnose them without silently rewriting them.
        boolean enabled = playground && divider.find();
        int end = enabled ? Math.max(0, divider.start() - 1) : 0;
        separator = enabled ? text.substring(end, divider.end()) : null;
        active.set(input);
        showSplit(enabled);
        rules.replaceText(text.substring(0, end));
        input.replaceText(enabled ? text.substring(divider.end()) : text);
        for (var area : List.of(input, rules)) {
            area.getUndoManager().forgetHistory();
            area.moveTo(0);
            area.scrollYToPixel(0);
        }
    }

    private String boundary() {
        if (separator == null) return "";
        String value = separator;
        if (!value.startsWith("\n") && rules.getLength() > 0) value = "\n" + value;
        if (!value.endsWith("\n") && input.getLength() > 0) value += "\n";
        return value;
    }

    String text() { return separator == null ? input.getText() : rules.getText() + boundary() + input.getText(); }

    int offset(CodeArea area) {
        return area == rules || separator == null ? 0 : rules.getLength() + boundary().length();
    }

    int linesBefore(CodeArea area) {
        if (area == rules || separator == null) return 0;
        return rules.getParagraphs().size() - 1 + (int) boundary().chars().filter(c -> c == '\n').count();
    }

    void highlight(SourceHighlights highlights) {
        var spans = highlights.spans();
        for (var area : List.of(input, rules)) {
            if (area.getLength() == 0) continue;
            int from = offset(area);
            area.setStyleSpans(0, spans.subView(from, from + area.getLength()));
        }
    }

    void select(int start, int end) {
        var area = start < offset(input) ? rules : input;
        int base = offset(area);
        area.selectRange(Math.min(area.getLength(), start - base), Math.min(area.getLength(), end - base));
        area.requestFollowCaret();
    }
}
