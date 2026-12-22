package vgh.quartet.studio.ui;

import javafx.css.PseudoClass;
import javafx.geometry.Bounds;
import javafx.scene.control.*;
import javafx.scene.input.KeyEvent;
import javafx.scene.layout.Pane;
import javafx.scene.layout.StackPane;
import javafx.scene.shape.CubicCurve;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.scene.text.Text;
import vgh.quartet.studio.model.RunResult.SyntaxNode;

import java.util.IdentityHashMap;
import java.util.Map;
import java.util.function.Function;

/** Ordered, top-down layout. Each sibling gets the width of its entire subtree. */
final class SyntaxDiagram extends ScrollPane {
    private static final int HEIGHT = 40, LEVEL = 88;
    private static final PseudoClass PATH = PseudoClass.getPseudoClass("ancestor");
    private static final PseudoClass SELECTED = PseudoClass.getPseudoClass("selected");
    private static final PseudoClass COMPACT = PseudoClass.getPseudoClass("compact");
    private final TreeView<SyntaxNode> outline;
    private final Pane canvas = new Pane();
    private final Map<TreeItem<SyntaxNode>, Vertex> vertices = new IdentityHashMap<>();
    private final Function<SyntaxNode, String> describe;
    private TreeItem<SyntaxNode> selected;
    private int bottom;
    private boolean compact;

    private static final class Vertex {
        final Button button;
        final CubicCurve edge = new CubicCurve();
        final double textWidth;
        int width, span, gap, childrenWidth;

        Vertex(String label) {
            button = new Button(label);
            var text = new Text(label);
            text.setFont(Font.font("JetBrains Mono NL", FontWeight.BOLD, 16));
            textWidth = text.getLayoutBounds().getWidth();
        }
    }

    SyntaxDiagram(TreeView<SyntaxNode> outline, Function<SyntaxNode, String> describe) {
        this.outline = outline;
        this.describe = describe;
        getStyleClass().add("syntax-diagram");
        var root = outline.getRoot();
        create(root);
        int naturalWidth = arrange(false);
        widthProperty().addListener((o, previous, width) -> {
            boolean tight = width.doubleValue() < naturalWidth;
            if (width.doubleValue() > 0 && compact != tight) arrange(tight);
        });
        canvas.setMinSize(USE_PREF_SIZE, USE_PREF_SIZE);
        canvas.setMaxSize(USE_PREF_SIZE, USE_PREF_SIZE);
        setContent(new StackPane(canvas));
        setFitToWidth(true);
        setFitToHeight(true);
        setPannable(true);
        setHvalue(0.5);
        setFocusTraversable(true);
        addEventFilter(KeyEvent.KEY_PRESSED, this::navigate);
        viewportBoundsProperty().addListener((o, old, view) -> {
            // A pan also moves the viewport. Only recenter on resize or a new selection.
            if (old.getWidth() != view.getWidth() || old.getHeight() != view.getHeight()) reveal();
        });
    }

    private void create(TreeItem<SyntaxNode> item) {
        var node = item.getValue();
        String label = node.label().replace("\n", "\\n").replace("\r", "\\r").replace("\t", "\\t");
        var vertex = new Vertex(label);
        vertices.put(item, vertex);
        var button = vertex.button;
        button.setMnemonicParsing(false);
        button.setFocusTraversable(false);
        button.getStyleClass().addAll("syntax-node", item.isLeaf() ? "leaf" : "branch");
        button.setAccessibleText(describe.apply(node));
        var tip = new Tooltip(button.getAccessibleText());
        tip.setWrapText(true);
        tip.setMaxWidth(440);
        button.setTooltip(tip);
        button.setOnAction(e -> {
            requestFocus();
            if (item == selected) outline.getSelectionModel().clearSelection();
            outline.getSelectionModel().select(item);
        });
        vertex.edge.getStyleClass().add("tree-edge");
        vertex.edge.setMouseTransparent(true);
        if (item.getParent() != null) canvas.getChildren().add(vertex.edge);
        button.setManaged(false);
        canvas.getChildren().add(button);
        item.getChildren().forEach(this::create);
    }

    private int arrange(boolean tight) {
        compact = tight;
        pseudoClassStateChanged(COMPACT, tight);
        int inset = tight ? 16 : 24;
        int width = measure(outline.getRoot()) + 2 * inset;
        bottom = 0;
        place(outline.getRoot(), inset, inset, 0);
        canvas.setPrefSize(width, bottom + inset);
        return width;
    }

    private int measure(TreeItem<SyntaxNode> item) {
        Vertex v = vertices.get(item);
        double text = compact ? v.textWidth * 14 / 16 : v.textWidth;
        int padded = (int) Math.ceil(text / 4) * 4 + (compact ? 16 : 24);
        v.width = Math.clamp(padded, compact ? 40 : 52, 200);
        boolean branches = item.getChildren().stream().anyMatch(c -> !c.isLeaf());
        v.gap = compact ? (branches ? 16 : 12) : (branches ? 32 : 24);
        v.childrenWidth = Math.max(0, item.getChildren().size() - 1) * v.gap;
        for (var child : item.getChildren()) v.childrenWidth += measure(child);
        v.span = Math.max(v.width, v.childrenWidth);
        return v.span;
    }

    private void place(TreeItem<SyntaxNode> item, int left, int y, int parentX) {
        Vertex v = vertices.get(item);
        int x = left + v.span / 2;
        if (item.getParent() != null) {
            int mid = y - (LEVEL - HEIGHT) / 2;
            v.edge.setStartX(parentX);
            v.edge.setStartY(y - LEVEL + HEIGHT);
            v.edge.setControlX1(parentX);
            v.edge.setControlY1(mid);
            v.edge.setControlX2(x);
            v.edge.setControlY2(mid);
            v.edge.setEndX(x);
            v.edge.setEndY(y);
        }
        v.button.resizeRelocate(x - v.width / 2, y, v.width, HEIGHT);
        bottom = Math.max(bottom, y + HEIGHT);
        int start = x - v.childrenWidth / 2;
        for (var child : item.getChildren()) {
            place(child, start, y + LEVEL, x);
            start += vertices.get(child).span + v.gap;
        }
    }

    void highlight(TreeItem<SyntaxNode> item) {
        markPath(selected, false);
        selected = item;
        markPath(item, true);
        setAccessibleHelp(item == null ? null : describe.apply(item.getValue()));
        reveal();
    }

    private void markPath(TreeItem<SyntaxNode> item, boolean active) {
        for (var p = item; p != null; p = p.getParent()) {
            var vertex = vertices.get(p);
            vertex.edge.pseudoClassStateChanged(PATH, active);
            vertex.button.pseudoClassStateChanged(p == item ? SELECTED : PATH, active);
        }
    }

    private void reveal() {
        if (selected == null) return;
        Bounds box = vertices.get(selected).button.getBoundsInParent();
        Bounds view = getViewportBounds();
        setHvalue(scroll(getHvalue(), canvas.getPrefWidth(), view.getWidth(), box.getMinX(), box.getMaxX()));
        setVvalue(scroll(getVvalue(), canvas.getPrefHeight(), view.getHeight(), box.getMinY(), box.getMaxY()));
    }

    private static double scroll(double position, double size, double viewport, double min, double max) {
        if (viewport <= 0 || size <= viewport) return position;
        double offset = position * (size - viewport);
        if (min >= offset && max <= offset + viewport) return position;
        return Math.clamp(((min + max) / 2 - viewport / 2) / (size - viewport), 0, 1);
    }

    private void navigate(KeyEvent event) {
        if (event.isShortcutDown() || event.isAltDown()) return;
        if (selected == null && event.getCode().isArrowKey()) {
            outline.getSelectionModel().select(outline.getRoot());
            event.consume();
            return;
        }
        var item = selected == null ? outline.getRoot() : selected;
        var next = switch (event.getCode()) {
            case HOME -> outline.getRoot();
            case UP -> item.getParent();
            case DOWN -> item.isLeaf() ? null : item.getChildren().getFirst();
            case LEFT -> item.previousSibling();
            case RIGHT -> item.nextSibling();
            default -> null;
        };
        if (next != null) {
            outline.getSelectionModel().select(next);
            event.consume();
        }
    }
}
