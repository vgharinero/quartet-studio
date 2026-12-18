package vgh.quartet.studio.ui;

import org.fxmisc.richtext.CodeArea;

import java.util.List;

/** A debugger marker is independent of both text selection and the caret. */
final class ExecutionMarker {
    private final CodeArea editor;
    private int row = -1;

    ExecutionMarker(CodeArea editor) { this.editor = editor; }

    boolean marks(int index) { return index == row; }

    void show(int line) { show(line, true); }

    void show(int line, boolean follow) {
        if (line < 1 || line > editor.getParagraphs().size()) {
            clear();
            return;
        }
        if (row == line - 1) return;
        clear();
        row = line - 1;
        editor.setParagraphStyle(row, List.of("executing"));
        editor.recreateParagraphGraphic(row);
        if (follow) editor.showParagraphInViewport(row);
    }

    void clear() {
        if (row < 0) return;
        int old = row;
        row = -1;
        if (old < editor.getParagraphs().size()) {
            editor.setParagraphStyle(old, List.of());
            editor.recreateParagraphGraphic(old);
        }
    }

    void invalidate() {
        if (row < 0) return;
        // An edit can shift or split the marked paragraph before the listener runs.
        // Only scan for displaced styles once, on the first edit after a step.
        row = -1;
        for (int i = 0; i < editor.getParagraphs().size(); i++) {
            if (editor.getParagraph(i).getParagraphStyle().contains("executing"))
                editor.setParagraphStyle(i, List.of());
        }
    }
}
