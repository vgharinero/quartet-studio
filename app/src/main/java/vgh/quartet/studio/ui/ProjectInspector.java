package vgh.quartet.studio.ui;

import com.google.gson.GsonBuilder;
import com.google.gson.JsonParser;
import javafx.application.Platform;
import javafx.beans.binding.Bindings;
import javafx.beans.property.SimpleStringProperty;
import javafx.beans.property.StringProperty;
import javafx.beans.value.ObservableValue;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.stage.Modality;
import javafx.stage.Stage;
import javafx.stage.Window;
import org.fxmisc.flowless.VirtualizedScrollPane;
import org.fxmisc.richtext.CodeArea;
import org.fxmisc.richtext.LineNumberFactory;
import org.kordamp.ikonli.javafx.FontIcon;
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

    record Location(Path file, int line) {}

    /** Only exact paths from the inspector are eligible. Never guess based on a basename. */
    static Map<Path, Path> linkTargets(CompilerMetadata compiler) {
        try {
            var directory = compiler.rootDir().toPath().toAbsolutePath().normalize();
            var root = directory.toRealPath();
            var entries = new HashMap<Path, Path>();
            for (var file : projectFiles(root, compiler.getAbsoluteEntryPoint().toPath().toRealPath())) {
                if (!Files.isRegularFile(root.resolve(file), LinkOption.NOFOLLOW_LINKS)) continue;
                entries.put(file, file);
                entries.put(root.resolve(file), file);
                entries.put(directory.resolve(file), file);
            }
            return Map.copyOf(entries);
        } catch (IOException | SecurityException ignored) {
            return Map.of(); // A missing project must not hide the compiler's output.
        }
    }

    void show(Window owner, CompilerMetadata compiler, boolean bundled, Invocation last, boolean showLast,
              Location target) throws IOException {
        var stage = new Stage();
        stage.initOwner(owner);
        if (owner instanceof Stage parent) stage.getIcons().setAll(parent.getIcons());
        stage.initModality(Modality.WINDOW_MODAL);
        stage.setTitle(tr("inspect") + " · " + compiler.name());
        var title = new Label(compiler.name(), new FontIcon("fas-code"));
        title.getStyleClass().add("brand");
        var origin = new Label(tr(bundled ? "bundled" : "localProject"));
        origin.getStyleClass().add("project");
        var bar = new HBox(12, title, origin);
        bar.getStyleClass().addAll("masthead", "actions");
        bar.setAlignment(Pos.CENTER_LEFT);

        Path root = compiler.rootDir().toPath().toRealPath();
        Path entry = compiler.getAbsoluteEntryPoint().toPath().toRealPath();
        var names = projectFiles(root, entry);
        if (target != null && !names.contains(target.file())) throw new IOException(target.file().toString());
        var projectPath = new SimpleStringProperty("");
        var runPath = new SimpleStringProperty("");
        var project = files(root, names, target == null ? root.relativize(entry) : target.file(),
                "projectFiles", target == null ? 0 : target.line(), projectPath);
        String explanation = tr(compiler.entryPoint().endsWith(".py") ? "pythonFlow" : "executableFlow")
                .replace("{entry}", compiler.entryPoint());
        var help = new Button(tr("howItWorks"), new FontIcon("fas-info-circle"));
        help.setMinWidth(Region.USE_PREF_SIZE);
        help.setOnAction(e -> StudioHelp.howItWorks(stage, labels, compiler.name(), explanation));
        var gap = new Region();
        HBox.setHgrow(gap, Priority.ALWAYS);
        bar.getChildren().addAll(gap, help);
        var sections = new TabPane();
        sections.setId("inspectorTabs");
        sections.setTabClosingPolicy(TabPane.TabClosingPolicy.UNAVAILABLE);
        var filesTab = new Tab(tr("projectFiles"), project);
        filesTab.setGraphic(new FontIcon("fas-folder-open"));
        var runTab = new Tab(tr("lastRun"));
        runTab.setGraphic(new FontIcon("fas-history"));
        sections.getTabs().addAll(filesTab, runTab);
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
            var command = new TitledPane(tr("arguments"), details);
            var exit = new Label(last.exitCode() == null ? code : tr("exit") + " " + code);
            exit.getStyleClass().add("sub");
            command.setContentDisplay(ContentDisplay.RIGHT);
            command.setGraphic(exit);
            command.setExpanded(false);
            command.setAnimated(false);
            var page = new VBox(command);
            try (var stream = Files.list(last.output())) {
                var output = stream.filter(f -> Files.isRegularFile(f, LinkOption.NOFOLLOW_LINKS))
                        .map(Path::getFileName).sorted().toList();
                var selected = output.stream().filter(f -> f.toString().startsWith("source.")).findFirst().orElse(null);
                var results = files(last.output(), output, selected, "runFiles", 0, runPath);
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
        close.setMinWidth(Region.USE_PREF_SIZE);
        var caption = new Label(tr("readOnly"), new FontIcon("fas-lock"));
        caption.getStyleClass().add("sub");
        caption.setTooltip(new Tooltip(tr("snapshot")));
        caption.setMinWidth(Region.USE_PREF_SIZE);
        var path = pathDisplay(Bindings.when(runTab.selectedProperty()).then(runPath).otherwise(projectPath));
        var bottom = new HBox(12, caption, path, close);
        HBox.setHgrow(path, Priority.ALWAYS);
        bottom.setAlignment(Pos.CENTER_LEFT);
        bottom.getStyleClass().add("footer");
        var layout = new BorderPane(sections, bar, null, bottom, null);
        layout.getStyleClass().addAll("workspace", "inspector");
        stage.setScene(new Scene(layout, Math.min(1000, owner.getWidth() - 36), Math.min(720, owner.getHeight() - 54)));
        StudioTheme.inherit(stage.getScene(), owner);
        stage.setMinWidth(700);
        stage.setMinHeight(440);
        motion.reveal(layout);
        stage.show();
    }

    /** Show the filename even for very long paths. Focus exposes the full selectable text. */
    private StackPane pathDisplay(ObservableValue<String> value) {
        var field = new TextField();
        field.setEditable(false);
        field.textProperty().bind(value);
        field.getStyleClass().add("preview-path");
        field.setMinWidth(0);
        field.setMaxWidth(Double.MAX_VALUE);
        var label = new Label();
        label.textProperty().bind(value);
        label.setTextOverrun(OverrunStyle.LEADING_ELLIPSIS);
        label.setMinWidth(0);
        label.setMaxWidth(Double.MAX_VALUE);
        label.setMouseTransparent(true);
        label.getStyleClass().add("preview-path");
        label.visibleProperty().bind(field.focusedProperty().not());
        field.opacityProperty().bind(Bindings.when(field.focusedProperty()).then(1).otherwise(0));
        var tip = new Tooltip();
        tip.textProperty().bind(value);
        tip.getStyleClass().add("code-tooltip");
        tip.setWrapText(true);
        tip.setMaxWidth(560);
        field.setTooltip(tip);
        var pane = new StackPane(field, label);
        pane.setPrefWidth(0);
        pane.visibleProperty().bind(field.textProperty().isNotEmpty());
        return pane;
    }

    private Label note(String text) {
        var note = new Label(text);
        note.setWrapText(true);
        note.setMaxWidth(Double.MAX_VALUE);
        note.setMinHeight(Region.USE_PREF_SIZE);
        note.getStyleClass().add("project-guide");
        return note;
    }

    private static final class FileCell extends ListCell<Path> {
        private final FontIcon icon = new FontIcon();
        private final StackPane slot = new StackPane(icon);
        private final Tooltip fullName = new Tooltip();

        FileCell() {
            slot.setPrefWidth(16);
            setPrefWidth(0); // Keep the filename visible when a nested path is too wide.
            setTextOverrun(OverrunStyle.LEADING_ELLIPSIS);
            tooltipProperty().bind(textTruncatedProperty().map(clipped -> clipped ? fullName : null));
        }

        @Override protected void updateItem(Path item, boolean empty) {
            super.updateItem(item, empty);
            if (empty || item == null) {
                setText(null);
                setGraphic(null);
                return;
            }
            String name = item.getFileName().toString();
            icon.setIconLiteral(switch (name) {
                case "compiler.json" -> "fas-sliders-h";
                case "tests.json" -> "fas-vial";
                case "console.txt" -> "fas-terminal";
                default -> name.endsWith(".json") || name.startsWith("README") ? "far-file-alt" : "far-file-code";
            });
            setText(item.toString());
            fullName.setText(item.toString());
            setGraphic(slot);
        }
    }

    private SplitPane files(Path root, List<Path> names, Path selected, String id, int line, StringProperty path) {
        var list = new ListView<Path>();
        list.setId(id);
        list.getItems().setAll(names);
        list.setMinWidth(160);
        list.setCellFactory(view -> new FileCell());
        list.setAccessibleText(tr(id.equals("projectFiles") ? "projectFiles" : "lastRun"));
        var preview = new CodeArea();
        preview.setId(id + "Preview");
        preview.setParagraphGraphicFactory(LineNumberFactory.get(preview));
        preview.setEditable(false);
        preview.setWrapText(false);
        var split = new SplitPane(list, new VirtualizedScrollPane<>(preview));
        split.setDividerPositions(0.23);
        split.setMinHeight(0);
        split.setPrefHeight(200);
        list.getSelectionModel().selectedItemProperty().addListener((o, old, name) -> {
            if (name == null) return;
            path.set(root.resolve(name).toString());
            preview.setAccessibleText(name.toString());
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
        if (line > 0) {
            // The project may have changed since this run. Don't clamp a stale line to another one.
            int row = line - 1;
            list.scrollTo(selected);
            if (row < preview.getParagraphs().size()) {
                preview.selectRange(row, 0, row, preview.getParagraph(row).length());
                Platform.runLater(() -> {
                    preview.requestFocus();
                    preview.showParagraphAtCenter(row);
                });
            }
        }
        return split;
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
