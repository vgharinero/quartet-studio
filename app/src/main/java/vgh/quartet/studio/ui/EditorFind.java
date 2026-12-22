package vgh.quartet.studio.ui;

import javafx.beans.value.ChangeListener;
import javafx.css.PseudoClass;
import javafx.scene.control.*;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.layout.HBox;
import org.fxmisc.richtext.CodeArea;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.ResourceBundle;

/** Literal search in the active source region. Never move the caret in response to a source edit. */
final class EditorFind {
    private static final int COMPACT_WIDTH = 280;
    private static final PseudoClass FAILED = PseudoClass.getPseudoClass("failed");
    private static final PseudoClass COMPACT = PseudoClass.getPseudoClass("compact");
    private final HBox bar;
    private final TextField query;
    private final Label count;
    private final Button previous, following;
    private final List<Integer> starts = new ArrayList<>();
    private final ChangeListener<String> edited = (o, old, text) -> rebuild(false);
    private final ChangeListener<IndexRange> moved = (o, old, range) -> updateCount();
    private CodeArea area;
    private IndexRange preview;
    private ResourceBundle labels;

    EditorFind(HBox bar, TextField query, Label count, Button previous, Button following, Button close) {
        this.bar = bar;
        this.query = query;
        this.count = count;
        this.previous = previous;
        this.following = following;
        query.textProperty().addListener((o, old, value) -> rebuild(true));
        query.setOnAction(e -> navigate(false));
        var icon = bar.lookup(".find-icon");
        icon.managedProperty().bind(bar.widthProperty().greaterThanOrEqualTo(COMPACT_WIDTH));
        icon.visibleProperty().bind(icon.managedProperty());
        previous.setOnAction(e -> navigate(true));
        following.setOnAction(e -> navigate(false));
        close.setOnAction(e -> hide());
        bar.widthProperty().addListener((o, old, width) -> {
            bar.pseudoClassStateChanged(COMPACT, width.doubleValue() < COMPACT_WIDTH);
            updateCount();
        });
        bar.addEventFilter(KeyEvent.KEY_PRESSED, event -> {
            if (event.getCode() == KeyCode.ESCAPE) {
                hide();
                event.consume();
            } else if (event.isShiftDown() && event.getCode() == KeyCode.ENTER) {
                navigate(true);
                event.consume();
            }
        });
    }

    void localize(ResourceBundle labels) {
        this.labels = labels;
        query.setPromptText(labels.getString("find"));
        query.setAccessibleText(query.getPromptText());
        updateCount();
    }

    void show(CodeArea target) {
        bar.setManaged(true);
        bar.setVisible(true);
        targetChanged(target);
        String selected = target.getSelectedText();
        if (!selected.isEmpty() && !selected.contains("\n")) query.setText(selected);
        query.requestFocus();
        query.selectAll();
    }

    void targetChanged(CodeArea target) {
        if (!bar.isVisible() || target == area) return;
        detach();
        area = target;
        area.textProperty().addListener(edited);
        area.selectionProperty().addListener(moved);
        rebuild(false);
    }

    private void detach() {
        if (area == null) return;
        area.textProperty().removeListener(edited);
        area.selectionProperty().removeListener(moved);
        area = null;
        preview = null;
    }

    void hide() {
        if (area == null) return;
        var target = area;
        detach();
        starts.clear();
        bar.setVisible(false);
        bar.setManaged(false);
        query.clear();
        target.requestFocus();
    }

    private void rebuild(boolean follow) {
        if (area == null) return;
        starts.clear();
        String term = query.getText();
        if (!term.isEmpty()) {
            String text = area.getText();
            for (int i = text.indexOf(term); i >= 0; i = text.indexOf(term, i + term.length()))
                starts.add(i);
        }
        previous.setDisable(starts.isEmpty());
        following.setDisable(starts.isEmpty());
        if (follow && !starts.isEmpty()) select(insertion(area.getSelection().getStart()));
        else if (follow && area.getSelection().equals(preview)) area.deselect();
        if (starts.isEmpty() || !follow) preview = null;
        updateCount();
    }

    private int insertion(int position) {
        int i = Collections.binarySearch(starts, position);
        return i >= 0 ? i : -i - 1;
    }

    private void navigate(boolean backwards) {
        if (starts.isEmpty()) return;
        var range = area.getSelection();
        select(backwards ? insertion(range.getStart()) - 1 : insertion(range.getEnd()));
    }

    private void select(int index) {
        int start = starts.get(Math.floorMod(index, starts.size()));
        area.selectRange(start, start + query.getLength());
        preview = area.getSelection();
        area.requestFollowCaret();
        query.requestFocus();
    }

    private void updateCount() {
        if (area == null || labels == null) return;
        boolean searching = !query.getText().isEmpty();
        boolean missing = searching && starts.isEmpty();
        bar.pseudoClassStateChanged(FAILED, missing);
        count.setManaged(searching);
        count.setVisible(searching);
        String text = "";
        if (missing) text = labels.getString("noMatches");
        else if (searching) {
            var range = area.getSelection();
            int found = Collections.binarySearch(starts, range.getStart());
            String current = found >= 0 && range.getLength() == query.getLength() ? Integer.toString(found + 1) : "–";
            text = current + " / " + starts.size();
        }
        String compact = missing ? "0" : text.replace(" ", "");
        count.setText(bar.getWidth() < COMPACT_WIDTH ? compact : text);
        count.setAccessibleText(text);
        query.setAccessibleHelp(text);
    }
}
