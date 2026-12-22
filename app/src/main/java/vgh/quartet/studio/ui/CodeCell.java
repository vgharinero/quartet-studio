package vgh.quartet.studio.ui;

import javafx.scene.control.TableCell;
import javafx.scene.control.Tooltip;

/** Show the full content of clipped analysis and debugger cells. */
class CodeCell<T, V> extends TableCell<T, V> {
    CodeCell() {
        textTruncatedProperty().addListener((o, old, clipped) -> {
            if (!clipped) {
                setTooltip(null);
                return;
            }
            var detail = new Tooltip();
            detail.getStyleClass().add("code-tooltip");
            detail.setMaxWidth(560);
            detail.setWrapText(true);
            detail.textProperty().bind(textProperty());
            setTooltip(detail);
        });
    }

    protected String display(V item) { return item.toString(); }

    @Override protected void updateItem(V item, boolean empty) {
        super.updateItem(item, empty);
        setText(empty || item == null ? null : display(item));
    }
}
