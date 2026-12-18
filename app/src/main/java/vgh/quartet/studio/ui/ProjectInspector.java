package vgh.quartet.studio.ui;

import com.google.gson.GsonBuilder;
import com.google.gson.JsonParser;
import javafx.geometry.Orientation;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.stage.Modality;
import javafx.stage.Stage;
import javafx.stage.Window;
import org.fxmisc.flowless.VirtualizedScrollPane;
import org.fxmisc.richtext.CodeArea;
import org.fxmisc.richtext.LineNumberFactory;
import vgh.quartet.studio.model.CompilerMetadata;
import vgh.quartet.studio.utils.RunEngine.Invocation;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.nio.file.attribute.BasicFileAttributes;
import java.util.*;

/** Inspect a project without importing or evaluating its Python modules. */
final class ProjectInspector {
    private static final int MAX_BYTES = 512 * 1024;
    private static final Set<String> SKIP = Set.of("venv", "node_modules", "__pycache__", "build", "target");
    private final ResourceBundle labels;

    private final StudioMotion motion;

    ProjectInspector(ResourceBundle labels, StudioMotion motion) {
        this.labels = labels;
        this.motion = motion;
    }

    private String tr(String key) { return labels.getString(key); }

    void show(Window owner, CompilerMetadata compiler, boolean bundled, Invocation last, boolean showLast) throws IOException {
        var stage = new Stage();
        stage.initOwner(owner);
        if (owner instanceof Stage parent) stage.getIcons().setAll(parent.getIcons());
        stage.initModality(Modality.WINDOW_MODAL);
        stage.setTitle(tr("inspect") + " · " + compiler.name());
        var title = new Label(compiler.name());
        title.getStyleClass().add("brand");
        var origin = new Label(tr(bundled ? "bundled" : "localProject"));
        origin.getStyleClass().add("project");
        var bar = new HBox(12, title, new Separator(Orientation.VERTICAL), origin);
        bar.getStyleClass().add("masthead");
        bar.setAlignment(javafx.geometry.Pos.CENTER_LEFT);

        Path root = compiler.rootDir().toPath().toRealPath();
        Path entry = compiler.getAbsoluteEntryPoint().toPath().toRealPath();
        var project = files(root, projectFiles(root, entry), root.relativize(entry), "projectFiles");
        String explanation = tr(compiler.entryPoint().endsWith(".py") ? "pythonFlow" : "executableFlow")
                .replace("{entry}", compiler.entryPoint());
        var help = new Button(tr("howItWorks"), new org.kordamp.ikonli.javafx.FontIcon("fas-info-circle"));
        help.setOnAction(e -> {
            var dialog = new Alert(Alert.AlertType.INFORMATION, explanation, ButtonType.OK);
            StudioTheme.own(dialog, stage);
            dialog.setHeaderText(compiler.name());
            dialog.setTitle(tr("howItWorks"));
            dialog.showAndWait();
        });
        var gap = new Region();
        HBox.setHgrow(gap, Priority.ALWAYS);
        bar.getChildren().addAll(gap, help);
        var sections = new TabPane();
        sections.setId("inspectorTabs");
        sections.setTabClosingPolicy(TabPane.TabClosingPolicy.UNAVAILABLE);
        sections.getTabs().add(new Tab(tr("projectFiles"), project));
        var runTab = new Tab(tr("lastRun"));
        sections.getTabs().add(runTab);
        if (last == null) {
            runTab.setContent(new StackPane(note(tr("noRun"))));
        } else {
            String code = last.exitCode() == null ? tr("noExit") : last.exitCode().toString();
            var details = new TextArea(tr("exit") + "  " + code + "\n" + tr("workingDir") + "  "
                    + last.directory() + "\n" + tr("arguments") + "  "
                    + new GsonBuilder().disableHtmlEscaping().create().toJson(last.arguments()));
            details.setId("invocation");
            details.getStyleClass().add("mono");
            details.setEditable(false);
            details.setWrapText(true);
            details.setPrefRowCount(5);
            details.setMinHeight(Region.USE_PREF_SIZE);
            var command = new TitledPane(tr("arguments") + "     ·     " + tr("exit") + "  " + code, details);
            command.setExpanded(false);
            command.setAnimated(false);
            var page = new VBox(command);
            try (var stream = Files.list(last.output())) {
                var output = stream.filter(f -> Files.isRegularFile(f, LinkOption.NOFOLLOW_LINKS))
                        .map(Path::getFileName).sorted().toList();
                var selected = output.stream().filter(f -> f.toString().startsWith("source.")).findFirst().orElse(null);
                var results = files(last.output(), output, selected, "runFiles");
                page.getChildren().add(results);
                VBox.setVgrow(results, Priority.ALWAYS);
            } catch (IOException e) {
                page.getChildren().add(note(tr("fileError") + " · " + e.getMessage()));
            }
            runTab.setContent(page);
        }
        if (showLast) sections.getSelectionModel().select(runTab);
        motion.tabs(sections);
        var close = new Button(tr("close"));
        close.setOnAction(e -> stage.close());
        close.setCancelButton(true);
        var caption = new Label(tr("readOnly"), new org.kordamp.ikonli.javafx.FontIcon("fas-lock"));
        caption.getStyleClass().add("sub");
        caption.setTooltip(new Tooltip(tr("snapshot")));
        caption.setWrapText(true);
        caption.setMaxWidth(Double.MAX_VALUE);
        var bottom = new HBox(12, caption, close);
        HBox.setHgrow(caption, Priority.ALWAYS);
        bottom.setAlignment(javafx.geometry.Pos.CENTER_LEFT);
        bottom.getStyleClass().add("footer");
        var layout = new BorderPane(sections, bar, null, bottom, null);
        layout.getStyleClass().add("workspace");
        stage.setScene(new Scene(layout, Math.min(1000, owner.getWidth() - 36), Math.min(720, owner.getHeight() - 54)));
        StudioTheme.inherit(stage.getScene(), owner);
        stage.setMinWidth(700);
        stage.setMinHeight(440);
        motion.reveal(layout);
        stage.show();
    }

    private Label note(String text) {
        var note = new Label(text);
        note.setWrapText(true);
        note.setMaxWidth(Double.MAX_VALUE);
        note.setMinHeight(Region.USE_PREF_SIZE);
        note.getStyleClass().add("project-guide");
        return note;
    }

    private VBox files(Path root, List<Path> names, Path selected, String id) {
        var list = new ListView<Path>();
        list.setId(id);
        list.getItems().setAll(names);
        list.setMinWidth(170);
        var preview = new CodeArea();
        preview.setId(id + "Preview");
        preview.setParagraphGraphicFactory(LineNumberFactory.get(preview));
        preview.setEditable(false);
        preview.setWrapText(false);
        var path = new TextField(root.toString());
        path.setEditable(false);
        path.getStyleClass().add("preview-path");
        var split = new SplitPane(list, new VirtualizedScrollPane<>(preview));
        split.setDividerPositions(0.27);
        split.setMinHeight(0);
        split.setPrefHeight(200);
        list.getSelectionModel().selectedItemProperty().addListener((o, old, name) -> {
            if (name == null) return;
            path.setText(root.resolve(name).toString());
            path.end();
            try {
                String text = read(root, name);
                preview.replaceText(text.isEmpty() ? tr("emptyFile") : text);
            } catch (IOException e) {
                preview.replaceText(tr("fileError") + " · " + e.getMessage());
            }
            preview.getUndoManager().forgetHistory();
            preview.moveTo(0);
            preview.scrollYToPixel(0);
            preview.scrollXToPixel(0);
        });
        if (selected != null && names.contains(selected)) list.getSelectionModel().select(selected);
        else list.getSelectionModel().selectFirst();
        VBox.setVgrow(split, Priority.ALWAYS);
        return new VBox(path, split);
    }

    static List<Path> projectFiles(Path root, Path entry) throws IOException {
        if (!entry.startsWith(root)) throw new IOException(entry.toString());
        Set<Path> files = new LinkedHashSet<>();
        files.add(root.relativize(entry));
        files.add(Path.of("compiler.json"));
        var others = new TreeSet<Path>();
        Files.walkFileTree(root, Set.of(), 6, new SimpleFileVisitor<>() {
            @Override public FileVisitResult preVisitDirectory(Path dir, BasicFileAttributes attrs) {
                String name = dir.getFileName() == null ? "" : dir.getFileName().toString();
                if (!root.equals(dir) && (name.startsWith(".") || SKIP.contains(name)))
                    return FileVisitResult.SKIP_SUBTREE;
                return FileVisitResult.CONTINUE;
            }

            @Override public FileVisitResult visitFile(Path file, BasicFileAttributes attrs) {
                String name = file.getFileName().toString();
                if (attrs.isRegularFile() && !name.startsWith(".") && (name.endsWith(".py")
                        || name.equals("tests.json") || name.startsWith("example.") || name.startsWith("README")))
                    others.add(root.relativize(file));
                return others.size() >= 250 ? FileVisitResult.TERMINATE : FileVisitResult.CONTINUE;
            }

            @Override public FileVisitResult visitFileFailed(Path file, IOException e) {
                return FileVisitResult.CONTINUE;
            }
        });
        files.addAll(others);
        return List.copyOf(files);
    }

    static String read(Path root, Path relative) throws IOException {
        var file = root.resolve(relative).toRealPath();
        if (!file.startsWith(root.toRealPath()) || !Files.isRegularFile(file)) throw new IOException(relative.toString());
        try (var in = Files.newInputStream(file)) {
            byte[] data = in.readNBytes(MAX_BYTES + 1);
            if (data.length > MAX_BYTES) throw new IOException(relative + " > 512 KiB");
            String raw = new String(data, StandardCharsets.UTF_8);
            if (raw.indexOf(0) >= 0) throw new IOException(relative + " · UTF-8");
            if (relative.toString().endsWith(".json") && !raw.isBlank() && !raw.contains("\n")) {
                try {
                    return new GsonBuilder().disableHtmlEscaping().setPrettyPrinting().create().toJson(JsonParser.parseString(raw));
                } catch (RuntimeException ignored) {
                    // A malformed report is especially useful to inspect verbatim.
                }
            }
            return raw;
        }
    }
}
