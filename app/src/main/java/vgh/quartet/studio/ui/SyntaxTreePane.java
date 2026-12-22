package vgh.quartet.studio.ui;

import javafx.css.PseudoClass;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.scene.shape.HLineTo;
import javafx.scene.shape.Line;
import javafx.scene.shape.MoveTo;
import javafx.scene.shape.Path;
import javafx.scene.shape.QuadCurveTo;
import javafx.scene.shape.SVGPath;
import javafx.scene.shape.VLineTo;
import org.kordamp.ikonli.javafx.FontIcon;
import vgh.quartet.studio.model.RunResult.SyntaxNode;

import java.util.ResourceBundle;

/** Both presentations use the native tree's selection, including source-driven selections. */
final class SyntaxTreePane extends BorderPane {
    private final TreeView<SyntaxNode> outline;
    private final ResourceBundle labels;
    private final Label location = new Label();
    private SyntaxDiagram diagram;

    SyntaxTreePane(TreeView<SyntaxNode> outline, ResourceBundle labels) {
        this.outline = outline;
        this.labels = labels;
        getStyleClass().add("syntax-tree");
        outline.setAccessibleText(labels.getString("treeOutline"));
        outline.setCellFactory(view -> new OutlineCell());
        int count = outline.getExpandedItemCount();
        var summary = new Label(count + " " + labels.getString(count == 1 ? "treeNode" : "treeNodes"));
        summary.setMinWidth(USE_PREF_SIZE);
        location.setMinWidth(0);
        location.getStyleClass().add("tree-location");
        location.visibleProperty().bind(location.textProperty().isNotEmpty());
        var space = new Region();
        HBox.setHgrow(space, Priority.ALWAYS);
        var graph = mode("treeDiagram", "fas-sitemap");
        var list = mode("treeOutline", "fas-list-ul");
        var modes = new HBox(2, graph, list);
        modes.getStyleClass().add("tree-modes");
        var bar = new HBox(12, summary, location, space, modes);
        bar.setAlignment(Pos.CENTER_LEFT);
        bar.getStyleClass().add("tree-tools");
        setTop(bar);
        var group = new ToggleGroup();
        group.getToggles().addAll(graph, list);
        group.selectedToggleProperty().addListener((o, old, selected) -> {
            if (selected == null) {
                group.selectToggle(old);
            } else if (selected == list) {
                setCenter(outline);
                int row = outline.getSelectionModel().getSelectedIndex();
                if (row >= 0) outline.scrollTo(Math.max(0, row - 3));
            } else {
                if (diagram == null) {
                    diagram = new SyntaxDiagram(outline, this::describe);
                    diagram.setAccessibleText(labels.getString("treeDiagram"));
                }
                setCenter(diagram);
                diagram.highlight(outline.getSelectionModel().getSelectedItem());
            }
        });
        outline.getSelectionModel().selectedItemProperty().addListener((o, old, item) -> {
            location.setText(item == null ? "" : position(item.getValue()));
            if (diagram != null && getCenter() == diagram) diagram.highlight(item);
        });
        // Keep large reports on the virtualized outline until a diagram is requested.
        group.selectToggle(count > 80 ? list : graph);
    }

    private ToggleButton mode(String key, String icon) {
        var button = new ToggleButton("", new FontIcon(icon));
        button.setId(key);
        button.setContentDisplay(ContentDisplay.GRAPHIC_ONLY);
        button.setTooltip(new Tooltip(labels.getString(key)));
        button.setAccessibleText(labels.getString(key));
        return button;
    }

    private String position(SyntaxNode node) {
        if (node.line() == null) return "";
        return labels.getString("ln") + " " + node.line() + "   " + labels.getString("col")
                + " " + node.col_start() + "–" + node.col_end();
    }

    private String describe(SyntaxNode node) {
        return node.label() + (node.line() == null ? "" : "   ·   " + position(node));
    }

    private final class OutlineCell extends TreeCell<SyntaxNode> {
        private static final PseudoClass BRANCH = PseudoClass.getPseudoClass("branch");
        private static final int INDENT = 24, HEIGHT = 28;
        private final Tooltip detail = new Tooltip();
        private final Path guides = new Path();
        private final SVGPath tag = new SVGPath();
        private final Pane marks = new Pane(guides, tag);

        OutlineCell() {
            detail.setMaxWidth(440);
            detail.setWrapText(true);
            var chevron = new SVGPath();
            chevron.setContent("M0 0 L4 4 L0 8");
            chevron.getStyleClass().add("outline-chevron");
            var toggle = new StackPane(chevron);
            toggle.setPrefSize(INDENT, HEIGHT);
            setDisclosureNode(toggle);
            setStyle("-fx-indent: " + INDENT + ";");
            // Draw into the disclosure column reserved by TreeCellSkin for every row.
            double center = -INDENT / 2.0 + 0.5;
            var stem = new Line(center, HEIGHT / 2.0 + 8, center, HEIGHT);
            stem.getStyleClass().addAll("outline-guides", "outline-stem");
            marks.getChildren().add(stem);
            marks.setPrefSize(0, HEIGHT);
            marks.setMouseTransparent(true);
            guides.getStyleClass().add("outline-guides");
            tag.setContent("M1 1 H6 L13 8 L8 13 L1 6 Z M4.5 4 A0.5 0.5 0 1 1 3.5 4 A0.5 0.5 0 1 1 4.5 4");
            tag.setTranslateX(-INDENT / 2.0 - 7);
            tag.setTranslateY(HEIGHT / 2.0 - 7);
            tag.getStyleClass().add("outline-tag");
        }

        private void drawGuides(TreeItem<SyntaxNode> item) {
            var lines = guides.getElements();
            lines.clear();
            double x = -INDENT / 2.0 + 0.5;
            double mid = HEIGHT / 2.0 + 0.5;
            for (var p = item; p != null && p.getParent() != null; p = p.getParent()) {
                x -= INDENT;
                boolean last = p == p.getParent().getChildren().getLast();
                if (!last) lines.addAll(new MoveTo(x, 0), new VLineTo(HEIGHT));
                if (p == item) {
                    if (last) lines.addAll(new MoveTo(x, 0), new VLineTo(mid - 4),
                            new QuadCurveTo(x, mid, x + 4, mid));
                    else lines.add(new MoveTo(x, mid));
                    lines.add(new HLineTo(x + INDENT - 12));
                }
            }
        }

        @Override protected void updateItem(SyntaxNode node, boolean empty) {
            super.updateItem(node, empty);
            boolean branch = !empty && node != null && node.children() != null && !node.children().isEmpty();
            pseudoClassStateChanged(BRANCH, branch);
            if (empty || node == null) {
                setGraphic(null);
                setText(null);
                setTooltip(null);
                return;
            }
            tag.setVisible(!branch);
            drawGuides(getTreeItem());
            setGraphic(marks);
            setText(node.label());
            detail.setText(describe(node));
            setTooltip(detail);
        }
    }
}
