package vgh.quartet.studio.ui;

import javafx.geometry.Pos;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import org.fxmisc.richtext.CodeArea;
import org.kordamp.ikonli.javafx.FontIcon;

/** One virtualized source row. Markers stay on the first visual line when code wraps. */
final class SourceGutter extends StackPane {
    private final StackPane marker = new StackPane();
    private final StackPane pointer = new StackPane();

    SourceGutter(CodeArea area, int row, int offset, int font, boolean numbers) {
        getStyleClass().add("source-gutter");
        setAlignment(Pos.TOP_LEFT);
        marker.getStyleClass().add("marker-slot");
        pointer.getStyleClass().add("execution-slot");
        var number = new Label();
        number.getStyleClass().add("lineno");
        number.setStyle("-fx-font-size: " + Math.max(10, font - 2) + "px;");
        if (numbers) {
            String line = Integer.toString(row + offset + 1);
            // Reserve two digits for small exercises. Adjust only at powers of ten.
            number.textProperty().bind(area.getParagraphs().sizeProperty().map(count -> {
                int digits = Math.max(2, Integer.toString(offset + count).length());
                return " ".repeat(Math.max(0, digits - line.length())) + line;
            }).conditionOnShowing(number));
        } else {
            // Reserve both marker slots so compiling never shifts the code horizontally.
            getStyleClass().add("compact-gutter");
        }
        var strip = new HBox(marker, number, pointer);
        strip.setAlignment(Pos.CENTER_LEFT);
        strip.setMaxHeight(USE_PREF_SIZE);
        getChildren().add(strip);
    }

    void markExecution() {
        getStyleClass().add("executing-line");
        pointer.getChildren().add(new FontIcon("fas-caret-right"));
    }

    void markError(String hint) {
        getStyleClass().add("error-line");
        marker.getChildren().add(new FontIcon("fas-exclamation-circle"));
        setAccessibleText(hint);
    }

    void enableBreakpoint(boolean active) {
        getStyleClass().add("breakable");
        if (active) getStyleClass().add("breakpoint");
        var dot = new Region();
        dot.getStyleClass().add("breakpoint-dot");
        marker.getChildren().add(dot);
    }
}
