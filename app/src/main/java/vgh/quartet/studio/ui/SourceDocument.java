package vgh.quartet.studio.ui;

import javafx.scene.control.Tab;
import javafx.scene.control.Tooltip;
import org.fxmisc.richtext.CodeArea;
import org.kordamp.ikonli.javafx.FontIcon;
import vgh.quartet.studio.model.RunResult;
import vgh.quartet.studio.runtime.ExecutionContext;
import vgh.quartet.studio.runtime.ExecutionFault;
import vgh.quartet.studio.utils.RunEngine;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.ResourceBundle;
import java.util.Set;

/** One editable source and its last analysis and debug session within the open project. */
final class SourceDocument extends Tab {
    final WorksheetEditor document = new WorksheetEditor();
    final CodeArea editor = document.input;
    final ExecutionMarker marker = new ExecutionMarker(editor);
    final Set<Integer> breakpoints = new HashSet<>();
    private final FontIcon fileIcon = new FontIcon("fas-file-code");
    private final FontIcon dirtyIcon = new FontIcon("fas-circle");
    Path source;
    String saved = "";
    int untitledNumber;
    String stage, selectedAnalysis;
    String message = "welcome", detail = "";
    boolean failed;
    RunEngine.Invocation lastRun;
    RunResult result;
    Map<Path, Path> traceTargets = Map.of();
    DiagnosticList.Failure compilerFailure;
    DebugMap mapping = DebugMap.EMPTY;
    SourceHighlights highlights;
    ExecutionContext ctx;
    ExecutionFault executionFault;
    boolean fault;
    int steps, last = -1, stoppedAt = -1;
    String output = "";
    List<RuntimeTables.MemoryEntry> memory = List.of();

    SourceDocument() {
        editor.setId("editor");
        dirtyIcon.getStyleClass().add("unsaved");
        setTooltip(new Tooltip());
    }

    boolean dirty() { return !saved.equals(document.text()); }

    boolean isQuartets() {
        return source != null && source.toString().toLowerCase(Locale.ROOT).endsWith(".quartets");
    }

    boolean matches(Path path) {
        if (source == null) return false;
        if (source.toAbsolutePath().normalize().equals(path.toAbsolutePath().normalize())) return true;
        try { return Files.isSameFile(source, path); }
        catch (IOException ignored) { return false; } // A new Save As target may not exist yet.
    }

    void updateTitle(ResourceBundle labels) {
        String title = source == null ? labels.getString("untitled") + (untitledNumber > 0 ? " " + untitledNumber : "")
                : source.getFileName().toString();
        boolean dirty = dirty();
        setText(title);
        setGraphic(dirty ? dirtyIcon : fileIcon);
        getTooltip().setText((source == null ? title : source.toAbsolutePath().toString())
                + (dirty ? " · " + labels.getString("modified") : ""));
    }

    void clearAnalysis() {
        marker.clear();
        mapping = DebugMap.EMPTY;
        stoppedAt = last = -1;
        if (highlights != null) {
            highlights = null;
            document.clearLinks();
            editor.clearStyle(0, editor.getLength());
            document.rules.clearStyle(0, document.rules.getLength());
        }
        ctx = null;
        executionFault = null;
        fault = false;
        steps = 0;
        output = "";
        memory = List.of();
        selectedAnalysis = null;
        result = null;
        traceTargets = Map.of();
        compilerFailure = null;
    }

    void dispose() {
        editor.dispose();
        document.rules.dispose();
    }
}
