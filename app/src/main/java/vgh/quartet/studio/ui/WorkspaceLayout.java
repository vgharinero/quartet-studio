package vgh.quartet.studio.ui;

import javafx.scene.control.SplitPane;
import java.util.prefs.Preferences;

/** Keep independent widths for analysis and debugging. */
final class WorkspaceLayout {
    private final Preferences prefs;
    private final SplitPane panels, execution;

    WorkspaceLayout(Preferences prefs, SplitPane panels, SplitPane execution) {
        this.prefs = prefs;
        this.panels = panels;
        this.execution = execution;
    }

    void save() {
        if (panels.getWidth() <= 0) return;
        var positions = panels.getDividerPositions();
        if (positions.length == 1) prefs.putDouble("editorWidth", positions[0]);
        if (positions.length == 2) {
            prefs.putDouble("debugWidth", positions[0]);
            prefs.putDouble("runtimeStart", positions[1]);
            prefs.putDouble("memoryHeight", execution.getDividerPositions()[0]);
        }
    }

    void showRuntime(boolean visible) {
        if (visible == panels.getItems().contains(execution)) return;
        save();
        if (visible) panels.getItems().add(execution);
        else panels.getItems().remove(execution);
        restore();
    }

    void reset() {
        for (var key : new String[]{"editorWidth", "debugWidth", "runtimeStart", "memoryHeight"}) prefs.remove(key);
        restore();
    }

    private void restore() {
        if (panels.getItems().contains(execution)) {
            panels.setDividerPositions(prefs.getDouble("debugWidth", .35), prefs.getDouble("runtimeStart", .76));
            execution.setDividerPositions(prefs.getDouble("memoryHeight", .58));
        } else panels.setDividerPositions(prefs.getDouble("editorWidth", .46));
    }
}
