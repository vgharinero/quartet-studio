package vgh.quartet.studio;

import java.awt.*;
import java.io.IOException;
import java.nio.file.Path;
import java.util.List;
import javax.swing.*;

import vgh.quartet.studio.ir.Quad;
import vgh.quartet.studio.ui.ErrorDialog;
import vgh.quartet.studio.ui.FilePickerDialog;
import vgh.quartet.studio.ui.InterpreterVisualizer;
import vgh.quartet.studio.utils.QuadLoader;
import vgh.quartet.studio.utils.QuadLoader.LoadResult;

public class Main {

    public static void main(String[] args) {
        // Kill every default border the Metal LAF reinstalls on core Swing components
        javax.swing.border.Border none = BorderFactory.createEmptyBorder();
        UIManager.put("ScrollPane.border",         none);
        UIManager.put("ScrollPane.viewportBorder", none);
        UIManager.put("SplitPane.border",          none);
        UIManager.put("SplitPaneDivider.border",   none);
        UIManager.put("Table.scrollPaneBorder",    none);
        // Menu items are fully custom-painted in Widgets — no UIManager overrides needed

        SwingUtilities.invokeLater(() -> {
            new MainFrame().setVisible(true);
        });
    }

    // ── Public helpers used by InterpreterVisualizer menu ─────────────────────

    /** Open the native OS file picker. Returns null if cancelled or on error. */
    public static List<Quad> openFilePicker(Frame owner) {
        FileDialog fd = new FileDialog(owner, "Open .quartets file", FileDialog.LOAD);
        fd.setFilenameFilter((dir, name) -> name.endsWith(".quartets"));
        fd.setVisible(true);
        if (fd.getFile() == null) return null;
        return loadFromPath(owner, Path.of(fd.getDirectory(), fd.getFile()));
    }

    /** Open the bundled-example picker dialog. Returns null if cancelled. */
    public static List<Quad> openPicker(Frame owner) {
        List<String> examples = discoverExamples();
        var result = FilePickerDialog.show(owner, examples);
        if (!result.confirmed()) return null;

        if (result.diskFile() != null) {
            return loadFromPath(owner, result.diskFile());
        }
        int idx = result.bundledIndex();
        if (idx < 0 || idx >= examples.size()) return null;
        return loadFromResource(owner, "/examples/" + examples.get(idx) + ".quartets");
    }

    // ── Private helpers ───────────────────────────────────────────────────────

    private static List<String> discoverExamples() {
        try {
            return QuadLoader.listBundledExamples();
        } catch (IOException e) {
            return List.of(); // graceful degradation — picker will show no examples
        }
    }

    public static List<Quad> loadFromPath(Component parent, Path path) {
        try {
            return handleResult(parent, QuadLoader.fromFile(path), path.toString());
        } catch (IOException e) {
            ErrorDialog.show(parent, "Could not read file",
                    e.getMessage() != null ? e.getMessage() : "Unknown I/O error");
            return null;
        }
    }

    private static List<Quad> loadFromResource(Component parent, String res) {
        try {
            return handleResult(parent, QuadLoader.fromResource(res), res);
        } catch (IOException e) {
            ErrorDialog.show(parent, "Could not load bundled example",
                    e.getMessage() != null ? e.getMessage() : "Unknown I/O error");
            return null;
        }
    }

    private static List<Quad> handleResult(Component parent, LoadResult result, String src) {
        return switch (result) {
            case LoadResult.Success s -> s.quads();
            case LoadResult.Failure f -> {
                StringBuilder sb = new StringBuilder("Failed to parse: ").append(src).append("\n\n");
                for (var err : f.errors()) sb.append(err).append("\n\n");
                ErrorDialog.show(parent, "Parse Error", sb.toString().trim());
                yield null;
            }
        };
    }
}
