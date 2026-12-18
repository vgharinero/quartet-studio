package vgh.quartet.studio.ui;

import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.scene.Node;
import javafx.scene.control.*;
import vgh.quartet.studio.model.RunResult;
import vgh.quartet.studio.model.RunResult.*;

import java.util.List;
import java.util.ResourceBundle;
import java.util.function.Function;
import java.util.function.Consumer;
import java.util.stream.Collectors;

/** Each analysis artifact is optional. A lexer doesn't need a dummy program. */
final class AnalysisTabs {
    private final TabPane tabs;
    private final ResourceBundle labels;
    private final Consumer<ErrorRecord> showDiagnostic;
    private final Consumer<TokenRecord> showToken;
    private TableView<TokenRecord> tokenView;
    private TreeView<SyntaxNode> treeView;
    private boolean linking;

    AnalysisTabs(TabPane tabs, ResourceBundle labels, Consumer<ErrorRecord> showDiagnostic, Consumer<TokenRecord> showToken) {
        this.tabs = tabs;
        this.labels = labels;
        this.showDiagnostic = showDiagnostic;
        this.showToken = showToken;
    }

    void populate(RunResult result, ListView<String> program) {
        tabs.getTabs().clear();
        if (result != null) {
            if (result.hasErrors()) {
                var errors = new ListView<ErrorRecord>();
                errors.getItems().setAll(result.errors());
                errors.setCellFactory(v -> new ListCell<>() {
                    @Override protected void updateItem(ErrorRecord e, boolean empty) {
                        super.updateItem(e, empty);
                        if (empty || e == null) { setText(null); return; }
                        String phase = e.phase() == null ? "" : e.phase();
                        if (List.of("lexical", "syntax", "semantic", "exit").contains(phase)) phase = labels.getString(phase);
                        String pos = e.line() > 0 ? "  " + e.line() + ":" + e.col() : "";
                        setText(phase + pos + "  " + e.message());
                        setWrapText(true);
                    }
                });
                errors.getSelectionModel().selectedItemProperty().addListener((o, prev, e) -> {
                    if (e != null) showDiagnostic.accept(e);
                });
                add("errors", errors);
            }
            if (!result.quads().isEmpty()) add("ir", program);
            if (result.tokensProvided()) {
                var tokens = table("tokens", result.tokens());
                tokenView = tokens;
                tokens.setPlaceholder(new Label(labels.getString("zeroTokens")));
                column(tokens, "line", t -> Integer.toString(t.line()));
                column(tokens, "column", t -> t.col_start() + "–" + t.col_end());
                column(tokens, "type", TokenRecord::type);
                column(tokens, "value", TokenRecord::value);
                if (result.tokens().stream().anyMatch(t -> t.rule() != null))
                    column(tokens, "rule", TokenRecord::rule);
                tokens.getSelectionModel().selectedItemProperty().addListener((o, prev, t) -> {
                    if (!linking && t != null) showToken.accept(t);
                });
            }
            if (result.tree() != null) {
                treeView = new TreeView<>(node(result.tree()));
                treeView.getSelectionModel().selectedItemProperty().addListener((o, prev, item) -> {
                    if (linking || item == null) return;
                    var n = item.getValue();
                    if (n.line() != null)
                        showToken.accept(new TokenRecord("", n.label(), n.line(), n.col_start(), n.col_end()));
                });
                add("tree", treeView);
            }
            if (!result.reductions().isEmpty()) {
                var list = new ListView<String>();
                list.getItems().setAll(result.reductions());
                add("reductions", list);
            }
            if (result.tables() != null) tables(result.tables());
            if (!result.rawOutput().isBlank()) {
                TextArea log = new TextArea(result.rawOutput());
                log.setEditable(false);
                log.setWrapText(true);
                add("log", log);
            }
        }
        if (tabs.getTabs().isEmpty()) {
            var hint = new Label(labels.getString(result == null ? "idle" : result.sourceCode() == null ? "empty" : "silent"));
            hint.setWrapText(true);
            hint.getStyleClass().add("empty-results");
            add("results", new javafx.scene.layout.StackPane(hint));
        }
        tabs.getSelectionModel().selectFirst();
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
                view.getItems().setAll(data.rows());
                for (int i = 0; i < data.columns().size(); i++) {
                    int field = i;
                    var col = new TableColumn<List<String>, String>(data.columns().get(i));
                    col.setCellValueFactory(c -> new ReadOnlyStringWrapper(c.getValue().get(field)));
                    view.getColumns().add(col);
                }
                var tab = new Tab(data.name(), view);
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

    boolean linking() { return linking; }

    void selectSource(int line, int column, DebugMap map, ListView<String> program) {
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
                    treeView.scrollTo(treeView.getRow(match));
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
        col.setPrefWidth(switch (key) { case "line" -> 55; case "column" -> 85; default -> 145; });
        table.getColumns().add(col);
    }
}
