package vgh.quartet.studio.ui;

import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.css.PseudoClass;
import javafx.scene.Node;
import javafx.scene.control.*;
import javafx.scene.text.Text;
import org.fxmisc.flowless.VirtualizedScrollPane;
import org.kordamp.ikonli.javafx.FontIcon;
import vgh.quartet.studio.ir.Quad;
import vgh.quartet.studio.model.RunResult;
import vgh.quartet.studio.model.RunResult.*;

import java.util.List;
import java.util.ResourceBundle;
import java.util.function.Function;
import java.util.function.Consumer;
import java.util.stream.Collectors;

/** Each analysis artifact is optional. A lexer doesn't need a dummy program. */
final class AnalysisTabs {
    private static final PseudoClass COMPACT = PseudoClass.getPseudoClass("compact");
    private double fullWidth;
    private final TabPane tabs;
    private final ResourceBundle labels;
    private final Consumer<ErrorRecord> showDiagnostic;
    private final Consumer<TokenRecord> showToken;
    private DiagnosticList errors;
    private TableView<TokenRecord> tokenView;
    private TreeView<SyntaxNode> treeView;
    private boolean linking;

    AnalysisTabs(TabPane tabs, ResourceBundle labels, Consumer<ErrorRecord> showDiagnostic, Consumer<TokenRecord> showToken) {
        this.tabs = tabs;
        this.labels = labels;
        this.showDiagnostic = showDiagnostic;
        this.showToken = showToken;
    }

    void populate(RunResult result, TableView<Quad> program, DiagnosticList.Failure failure, CompilerLog log, Node activity) {
        tabs.getTabs().clear();
        if (activity != null) add("results", activity);
        if (failure != null || result != null && result.hasErrors()) {
            errors = new DiagnosticList(labels, result, failure, log == null ? "" : log.exception(), showDiagnostic);
            add("errors", errors);
        }
        if (result != null) {
            if (!result.quads().isEmpty()) add("ir", program);
            if (result.tokensProvided()) {
                var tokens = table("tokens", result.tokens());
                tokenView = tokens;
                tokens.setPlaceholder(StudioTheme.emptyState("fas-tags", labels.getString("zeroTokens")));
                column(tokens, "line", t -> Integer.toString(t.line()));
                column(tokens, "column", t -> t.col_start() + "–" + t.col_end());
                column(tokens, "type", TokenRecord::type);
                column(tokens, "value", TokenRecord::value);
                if (result.tokens().stream().anyMatch(t -> t.rule() != null))
                    column(tokens, "rule", TokenRecord::rule);
                // Allow horizontal scrolling when a dragged divider leaves less than the minimum.
                double minWidth = tokens.getColumns().stream().mapToDouble(TableColumn::getMinWidth).sum();
                tokens.widthProperty().addListener((o, old, width) -> tokens.setColumnResizePolicy(
                        width.doubleValue() < minWidth + 16 ? TableView.UNCONSTRAINED_RESIZE_POLICY
                                : TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN));
                tokens.getSelectionModel().selectedItemProperty().addListener((o, prev, t) -> {
                    if (!linking && t != null) showToken.accept(t);
                });
            }
            if (result.tree() != null) {
                treeView = new TreeView<>(node(result.tree()));
                treeView.getSelectionModel().selectedItemProperty().addListener((o, prev, item) -> {
                    if (linking || item == null) return;
                    var n = item.getValue();
                    // An unmapped parent must not leave the previous leaf highlighted.
                    showToken.accept(n.line() == null ? null
                            : new TokenRecord("", n.label(), n.line(), n.col_start(), n.col_end()));
                });
                add("tree", new SyntaxTreePane(treeView, labels));
            }
            if (!result.reductions().isEmpty())
                add("reductions", new ReductionTable(result.reductions(), labels));
            if (result.tables() != null) tables(result.tables());
            if (log != null) {
                var scroll = new VirtualizedScrollPane<>(log);
                scroll.setId("compilerLogScroll");
                add("log", scroll);
            }
        }
        if (tabs.getTabs().isEmpty()) {
            String key = result == null ? "idle" : result.sourceCode() == null ? "empty" : "silent";
            var hint = StudioTheme.emptyState(result == null ? "far-keyboard" : "far-file-alt", labels.getString(key));
            add("results", new javafx.scene.layout.StackPane(hint));
        }
        tabs.getSelectionModel().selectFirst();
        // Measure the localized names once per result, not on every divider drag.
        var measure = new Text();
        measure.setFont(StudioTheme.TAB_FONT);
        fullWidth = 12; // 6px at each end of the strip
        for (var tab : tabs.getTabs()) {
            measure.setText(tab.getText());
            // Before CSS runs, Ikonli reports the fallback font width. Reserve the widest
            // 13px glyph (17px), the 8px gap and 18px of padding and borders.
            fullWidth += Math.ceil(measure.getLayoutBounds().getWidth()) + 17 + 8 + 18;
        }
        updateDensity();
    }

    void updateDensity() {
        boolean compact = tabs.getWidth() < fullWidth;
        tabs.pseudoClassStateChanged(COMPACT, compact);
        for (var tab : tabs.getTabs()) {
            if (compact && tab.getTooltip() == null) tab.setTooltip(new Tooltip(tab.getText()));
            if (!compact && tab.getTooltip() != null) tab.setTooltip(null);
        }
    }

    private void tables(TablesRecord t) {
        if (t.symbols() != null && !t.symbols().isEmpty()) {
            var symbols = table("symbols", t.symbols());
            column(symbols, "name", SymbolRecord::name);
            column(symbols, "type", SymbolRecord::type);
            column(symbols, "scope", SymbolRecord::scope);
            if (t.symbols().stream().anyMatch(s -> s.value() != null)) column(symbols, "value", SymbolRecord::value);
        }
        if (t.records() != null && !t.records().isEmpty()) {
            var records = table("records", t.records());
            column(records, "name", RecordRecord::name);
            column(records, "type", r -> r.fields() == null ? "" : r.fields().stream()
                    .map(f -> f.name() + ": " + f.type()).collect(Collectors.joining(", ")));
        }
        if (t.custom() != null) {
            int index = 0;
            for (var data : t.custom()) {
                var view = new TableView<List<String>>();
                view.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
                view.setPlaceholder(StudioTheme.emptyState("fas-th-list", labels.getString("noRows")));
                view.getItems().setAll(data.rows());
                for (int i = 0; i < data.columns().size(); i++) {
                    int field = i;
                    var col = new TableColumn<List<String>, String>(data.columns().get(i));
                    col.setCellValueFactory(c -> new ReadOnlyStringWrapper(c.getValue().get(field)));
                    col.setCellFactory(c -> new CodeCell<>());
                    view.getColumns().add(col);
                }
                var tab = new Tab(data.name(), view);
                tab.setGraphic(new FontIcon("fas-th-list"));
                tab.setId("custom-" + index++);
                tabs.getTabs().add(tab);
            }
        }
        if (t.functions() != null && !t.functions().isEmpty()) {
            var functions = table("functions", t.functions());
            column(functions, "name", f -> f.name() + "(" +
                    (f.params() == null ? "" : String.join(", ", f.params())) + ")");
            column(functions, "type", FunctionRecord::returnType);
        }
    }

    String firstDiagnostic() {
        return errors == null ? "" : errors.getItems().getFirst().description();
    }

    void selectDiagnostic(int line) {
        if (errors == null) return;
        for (int i = 0; i < errors.getItems().size(); i++) {
            var error = errors.getItems().get(i);
            if (error.source() == null || error.source().line() != line) continue;
            tabs.getTabs().stream().filter(tab -> tab.getContent() == errors)
                    .findFirst().ifPresent(tabs.getSelectionModel()::select);
            boolean selected = i == errors.getSelectionModel().getSelectedIndex();
            errors.getSelectionModel().clearAndSelect(i);
            if (selected) showDiagnostic.accept(error.source());
            errors.scrollTo(i);
            return;
        }
    }

    boolean linking() { return linking; }

    void selectRule(TokenRecord first) {
        if (tokenView == null) return;
        linking = true;
        try {
            var selection = tokenView.getSelectionModel();
            selection.clearSelection();
            if (first == null) return;
            selection.setSelectionMode(SelectionMode.MULTIPLE);
            var items = tokenView.getItems();
            int[] matches = java.util.stream.IntStream.range(0, items.size())
                    .filter(i -> first.type().equals(items.get(i).type())).toArray();
            if (matches.length == 0) return;
            selection.selectIndices(matches[0], java.util.Arrays.copyOfRange(matches, 1, matches.length));
            tabs.getTabs().stream().filter(tab -> tab.getContent() == tokenView)
                    .findFirst().ifPresent(tabs.getSelectionModel()::select);
            tokenView.scrollTo(first);
        } finally { linking = false; }
    }

    void selectSource(int line, int column, DebugMap map, TableView<Quad> program) {
        linking = true;
        try {
            String target = null;
            if (tokenView != null) {
                tokenView.getSelectionModel().clearSelection();
                for (var token : tokenView.getItems()) {
                    if (token.line() == line && token.col_start() <= column && column < token.col_end()) {
                        tokenView.getSelectionModel().select(token);
                        tokenView.scrollTo(token);
                        target = "tokens";
                        break;
                    }
                }
            }
            if (treeView != null) {
                var match = find(treeView.getRoot(), line, column);
                treeView.getSelectionModel().clearSelection();
                if (match != null) {
                    for (var p = match.getParent(); p != null; p = p.getParent()) p.setExpanded(true);
                    treeView.getSelectionModel().select(match);
                    if (treeView.getScene() != null) treeView.scrollTo(Math.max(0, treeView.getRow(match) - 3));
                    if (target == null) target = "tree";
                }
            }
            if (map.mapped()) {
                var selection = program.getSelectionModel();
                selection.clearSelection();
                var matches = java.util.stream.IntStream.range(0, map.lines().size())
                        .filter(pc -> map.line(pc) == line).toArray();
                if (matches.length > 0) selection.selectIndices(matches[0], java.util.Arrays.copyOfRange(matches, 1, matches.length));
                if (!selection.isEmpty()) {
                    program.scrollTo(selection.getSelectedIndices().getFirst());
                    if (target == null) target = "ir";
                }
            }
            var selected = tabs.getSelectionModel().getSelectedItem();
            if (target != null && (selected == null || !List.of("tokens", "tree", "ir").contains(selected.getId()))) {
                for (var tab : tabs.getTabs()) if (tab.getId().equals(target)) tabs.getSelectionModel().select(tab);
            }
        } finally { linking = false; }
    }

    private TreeItem<SyntaxNode> find(TreeItem<SyntaxNode> item, int line, int column) {
        for (var child : item.getChildren()) {
            var match = find(child, line, column);
            if (match != null) return match;
        }
        var n = item.getValue();
        return n.line() != null && n.line() == line && n.col_start() <= column && column < n.col_end() ? item : null;
    }

    private TreeItem<SyntaxNode> node(SyntaxNode value) {
        var item = new TreeItem<>(value);
        if (value.children() != null) for (var child : value.children()) item.getChildren().add(node(child));
        item.setExpanded(true);
        return item;
    }

    private void add(String key, Node content) {
        Tab tab = new Tab(labels.getString(key), content);
        tab.setId(key);
        tab.setGraphic(new FontIcon(switch (key) {
            case "errors" -> "fas-exclamation-circle";
            case "ir" -> "fas-code";
            case "tokens" -> "fas-tags";
            case "tree" -> "fas-sitemap";
            case "reductions" -> "fas-list-ol";
            case "symbols" -> "fas-table";
            case "records" -> "fas-layer-group";
            case "functions" -> "fas-project-diagram";
            case "log" -> "fas-terminal";
            default -> "fas-list";
        }));
        tabs.getTabs().add(tab);
    }

    private <T> TableView<T> table(String key, List<T> items) {
        var table = new TableView<T>();
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        table.getItems().setAll(items);
        add(key, table);
        return table;
    }

    private <T> void column(TableView<T> table, String key, Function<T, String> getter) {
        TableColumn<T, String> col = new TableColumn<>(labels.getString(key));
        col.setCellValueFactory(c -> new ReadOnlyStringWrapper(getter.apply(c.getValue())));
        col.setCellFactory(c -> new CodeCell<>());
        if (table == tokenView) {
            // Reserve room for the localized position headers and give the rest to the regex.
            switch (key) {
                case "line" -> { col.setMinWidth(52); col.setPrefWidth(56); }
                case "column" -> { col.setMinWidth(76); col.setPrefWidth(84); }
                case "type", "value" -> { col.setMinWidth(68); col.setPrefWidth(84); }
                case "rule" -> { col.setMinWidth(132); col.setPrefWidth(216); }
            }
        } else col.setPrefWidth(144);
        if (key.equals("line") || key.equals("column")) col.getStyleClass().add("position-column");
        if (key.equals("type")) col.getStyleClass().add("type-column");
        table.getColumns().add(col);
    }
}
