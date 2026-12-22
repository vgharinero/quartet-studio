package vgh.quartet.studio.ui;

import javafx.beans.property.ObjectProperty;
import javafx.beans.property.SimpleObjectProperty;
import javafx.css.PseudoClass;
import javafx.geometry.Orientation;
import javafx.geometry.Pos;
import javafx.scene.control.Label;
import javafx.scene.control.SplitPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import org.fxmisc.flowless.VirtualizedScrollPane;
import org.fxmisc.richtext.CodeArea;

import org.kordamp.ikonli.javafx.FontIcon;
import vgh.quartet.studio.model.RunResult;
import vgh.quartet.studio.model.RunResult.TokenRecord;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.ResourceBundle;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/** Keep one file and one coordinate system even when a .mini file has two editable regions. */
final class WorksheetEditor {
    private static final Pattern DIVIDER = Pattern.compile("(?m)^[ \\t]*---[ \\t]*(?:\\n|\\z)");
    final CodeArea input = new CodeArea();
    final CodeArea rules = new CodeArea();
    final ObjectProperty<CodeArea> active = new SimpleObjectProperty<>(input);
    private final Label rulesLabel = new Label(), inputLabel = new Label();
    private final SplitPane split = new SplitPane();
    private final Label tokenCount = new Label(), matchCount = new Label();
    private final VBox inputBox = section(inputLabel, tokenCount, input, "fas-align-left");
    private final VBox rulesBox = section(rulesLabel, matchCount, rules, "fas-list-ul");
    private final Map<String, Rule> definitions = new HashMap<>();
    private ResourceBundle labels;
    private Rule linked;
    private int total = -1;
    private record Rule(int row, String name, int count, TokenRecord first) {}
    private String separator;

    WorksheetEditor() {
        rules.setId("regexRules");
        split.setOrientation(Orientation.VERTICAL);
        split.widthProperty().addListener((o, old, width) -> {
            if ((old.doubleValue() < 280) != (width.doubleValue() < 280)) updateCounts();
        });
        split.getItems().add(inputBox);
        for (var area : List.of(input, rules))
            area.focusedProperty().addListener((o, old, focused) -> {
                if (focused) active.set(area);
            });
        showSplit(false);
    }

    SplitPane view() { return split; }
    boolean isSplit() { return separator != null; }

    private VBox section(Label label, Label count, CodeArea area, String icon) {
        label.setGraphic(new FontIcon(icon));
        label.setMinWidth(Region.USE_PREF_SIZE);
        count.getStyleClass().add("worksheet-count");
        var gap = new Region();
        HBox.setHgrow(gap, Priority.ALWAYS);
        var header = new HBox(8, label, gap, count);
        header.setAlignment(Pos.CENTER_LEFT);
        header.getStyleClass().add("worksheet-header");
        var selected = PseudoClass.getPseudoClass("active");
        header.pseudoClassStateChanged(selected, area == active.get());
        var inactive = PseudoClass.getPseudoClass("inactive");
        area.pseudoClassStateChanged(inactive, area != active.get());
        active.addListener((o, old, target) -> {
            header.pseudoClassStateChanged(selected, area == target);
            area.pseudoClassStateChanged(inactive, area != target);
            if (area != target) area.deselect();
        });
        var scroll = new VirtualizedScrollPane<>(area);
        VBox.setVgrow(scroll, Priority.ALWAYS);
        var box = new VBox(header, scroll);
        box.setMinHeight(72);
        return box;
    }

    void localize(ResourceBundle labels) {
        this.labels = labels;
        updateCounts();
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
        inputLabel.getParent().setManaged(enabled);
        inputLabel.getParent().setVisible(enabled);
        if (enabled && !split.getStyleClass().contains("worksheet")) split.getStyleClass().add("worksheet");
        if (!enabled) split.getStyleClass().remove("worksheet");
    }


    void load(String source, boolean playground) {
        clearLinks();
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

    void clearLinks() {
        definitions.clear();
        linked = null;
        total = -1;
        updateCounts();
    }

    private void updateCounts() {
        if (labels == null) return;
        count(tokenCount, total, "tokenOne", "tokenMany");
        count(matchCount, linked == null ? -1 : linked.count(), "matchOne", "matchMany");
    }

    private void count(Label label, int value, String singular, String plural) {
        String text = value < 0 ? "" : value + " " + labels.getString(value == 1 ? singular : plural);
        label.setText(value >= 0 && split.getWidth() < 280 ? Integer.toString(value) : text);
        label.setAccessibleText(text);
    }

    void highlight(SourceHighlights highlights, RunResult result) {
        clearLinks();
        if (separator != null && result.tokensProvided()) {
            total = result.tokens().size();
            var byType = result.tokens().stream().collect(Collectors.groupingBy(TokenRecord::type));
            // Only the bundled .mini format has this mapping. Never evaluate patterns in Java.
            for (int row = 0; row < rules.getParagraphs().size(); row++) {
                String line = rules.getParagraph(row).getText();
                int equals = line.indexOf('=');
                if (equals < 1) continue;
                String name = line.substring(0, equals).strip();
                String pattern = line.substring(equals + 1).strip();
                var tokens = byType.getOrDefault(name, List.of());
                if (tokens.isEmpty() && result.hasErrors()) continue;
                if (tokens.stream().anyMatch(t -> !pattern.equals(t.rule()))) continue;
                definitions.put(name, new Rule(row, name, tokens.size(), tokens.isEmpty() ? null : tokens.getFirst()));
            }
            updateCounts();
        }
        paint(highlights);
    }

    TokenRecord linkRule(int row, SourceHighlights highlights) {
        var rule = definitions.values().stream().filter(r -> r.row() == row).findFirst().orElse(null);
        link(rule, highlights);
        return rule == null ? null : rule.first();
    }

    void linkToken(TokenRecord token, SourceHighlights highlights) {
        var rule = token == null ? null : definitions.get(token.type());
        link(rule, highlights);
        if (rule != null) rules.showParagraphInViewport(rule.row());
    }

    private void link(Rule rule, SourceHighlights highlights) {
        if (linked == rule) return;
        linked = rule;
        updateCounts();
        paint(highlights);
    }

    private void paint(SourceHighlights highlights) {
        var spans = highlights.spans(linked == null ? null : linked.name());
        for (var area : List.of(input, rules)) {
            if (area.getLength() == 0) continue;
            int from = offset(area);
            area.setStyleSpans(0, spans.subView(from, from + area.getLength()));
        }
        for (var rule : definitions.values()) {
            int row = rule.row();
            String line = rules.getParagraph(row).getText();
            int start = line.indexOf(rule.name());
            if (linked == rule) rules.setStyle(row, List.of("rule-hit"));
            rules.setStyle(row, start, start + rule.name().length(),
                    linked == rule ? List.of("rule-name", "rule-hit") : List.of("rule-name"));
        }
    }

    void select(int start, int end) {
        var area = start < offset(input) ? rules : input;
        active.set(area);
        int base = offset(area);
        area.selectRange(Math.min(area.getLength(), start - base), Math.min(area.getLength(), end - base));
        area.requestFollowCaret();
    }
}
