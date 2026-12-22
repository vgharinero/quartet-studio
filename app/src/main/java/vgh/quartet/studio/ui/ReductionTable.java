package vgh.quartet.studio.ui;

import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.scene.control.*;
import javafx.scene.input.Clipboard;
import javafx.scene.input.ClipboardContent;
import javafx.scene.layout.HBox;

import java.util.ArrayList;
import java.util.List;
import java.util.ResourceBundle;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/** Present the compiler's trace in its original order, including repeated reductions. */
final class ReductionTable extends TableView<ReductionTable.Entry> {
    private static final Pattern PRODUCTION = Pattern.compile("^(\\S{1,32}) (→|->|::=) (.*)$");

    record Entry(int step, String raw, String left, String arrow, String right, String calculation, String value) {
        static Entry from(int step, String raw) {
            var rule = PRODUCTION.matcher(raw);
            if (!rule.matches()) return new Entry(step, raw, "", "", raw, "", "");

            String right = rule.group(3);
            String calculation = "", value = "";
            // The SDK uses a spaced double arrow for a reported value. Prefix also
            // separates its calculation with four spaces. Never evaluate the text.
            int marker = right.indexOf(" ⇒ ");
            if (marker > 0 && marker == right.lastIndexOf(" ⇒ ") && marker + 3 < right.length()) {
                value = right.substring(marker + 3);
                right = right.substring(0, marker);
                int gap = right.lastIndexOf("    ");
                if (gap > 0) {
                    calculation = right.substring(gap + 4);
                    right = right.substring(0, gap);
                }
            }
            return new Entry(step, raw, rule.group(1), rule.group(2), right, calculation, value);
        }
    }

    ReductionTable(List<String> trace, ResourceBundle labels) {
        setId("reductionTrace");
        setAccessibleText(labels.getString("reductions"));
        getSelectionModel().setSelectionMode(SelectionMode.MULTIPLE);
        int head = 0, expression = 0;
        boolean values = false;
        var rows = new ArrayList<Entry>(trace.size());
        for (String line : trace) {
            var entry = Entry.from(rows.size() + 1, line);
            rows.add(entry);
            head = Math.max(head, entry.left().length());
            expression = Math.max(expression, entry.calculation().length());
            values |= !entry.value().isEmpty();
        }
        getItems().setAll(rows);
        int digits = Integer.toString(trace.size()).length();
        int width = Math.max(56, digits * 8 + 20);
        var step = column(labels.getString("reductionStep"), width, width);
        step.getStyleClass().add("trace-step");
        step.setMaxWidth(width);
        step.setResizable(false);
        step.setCellFactory(c -> new CodeCell<>() {
            @Override protected String display(Entry item) { return Integer.toString(item.step()); }
        });
        int leftWidth = head * 8;
        var rule = column(labels.getString("production"), Math.max(160, leftWidth + 104), 320);
        rule.setCellFactory(c -> new TraceCell(false, leftWidth));
        if (values) {
            int calculationWidth = Math.min(120, expression * 8);
            var evaluation = column(labels.getString("evaluation"), calculationWidth + 88, calculationWidth + 108);
            evaluation.setCellFactory(c -> new TraceCell(true, calculationWidth));
        }
        double minimum = getColumns().stream().mapToDouble(TableColumn::getMinWidth).sum() + 16;
        widthProperty().addListener((o, old, size) -> setColumnResizePolicy(size.doubleValue() < minimum
                ? UNCONSTRAINED_RESIZE_POLICY : CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN));
    }

    private TableColumn<Entry, Entry> column(String title, int minimum, int preferred) {
        var column = new TableColumn<Entry, Entry>(title);
        column.setSortable(false);
        column.setReorderable(false);
        column.setMinWidth(minimum);
        column.setPrefWidth(preferred);
        column.setCellValueFactory(row -> new ReadOnlyObjectWrapper<>(row.getValue()));
        getColumns().add(column);
        return column;
    }

    void copySelection() {
        var selected = getSelectionModel().getSelectedItems();
        if (selected.isEmpty()) return;
        var clipboard = new ClipboardContent();
        clipboard.putString(selected.stream().map(Entry::raw).collect(Collectors.joining(System.lineSeparator())));
        Clipboard.getSystemClipboard().setContent(clipboard);
    }

    private static final class TraceCell extends TableCell<Entry, Entry> {
        private final Label head = new Label();
        private final Label arrow = new Label();
        private final HBox prefix = new HBox(8, head, arrow);
        private final boolean evaluation;

        TraceCell(boolean evaluation, int width) {
            this.evaluation = evaluation;
            head.setPrefWidth(width);
            head.getStyleClass().add(evaluation ? "trace-expression" : "trace-left");
            arrow.getStyleClass().add("trace-arrow");
            getStyleClass().add(evaluation ? "trace-value" : "trace-rule");
            var tip = new Tooltip();
            tip.setMaxWidth(560);
            tip.setWrapText(true);
            tip.getStyleClass().add("code-tooltip");
            tip.textProperty().bind(itemProperty().map(Entry::raw));
            tooltipProperty().bind(textTruncatedProperty().or(head.textTruncatedProperty()).map(clipped -> clipped ? tip : null));
        }

        @Override protected void updateItem(Entry item, boolean empty) {
            super.updateItem(item, empty);
            if (empty || item == null || evaluation && item.value().isEmpty()) {
                head.setText(null);
                setText(null);
                setGraphic(null);
                return;
            }
            head.setText(evaluation ? item.calculation() : item.left());
            arrow.setText(evaluation ? "⇒" : item.arrow());
            setGraphic(item.arrow().isEmpty() ? null : prefix);
            setText(evaluation ? item.value() : item.right());
        }
    }
}
