package vgh.quartet.studio.ui;

import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.concurrent.Task;
import javafx.css.PseudoClass;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.layout.HBox;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.stage.FileChooser;
import javafx.util.Duration;
import org.fxmisc.richtext.CodeArea;
import org.fxmisc.richtext.event.MouseOverTextEvent;
import org.fxmisc.richtext.LineNumberFactory;
import vgh.quartet.studio.model.CompilerMetadata;
import vgh.quartet.studio.model.RunResult;
import vgh.quartet.studio.runtime.ExecutionContext;
import vgh.quartet.studio.runtime.ExecutionFault;
import vgh.quartet.studio.utils.*;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;
import java.util.prefs.Preferences;

public class MainController {
    @FXML private Button compile, run, pause, step, sourceStep, restart, scan, lexer, guide, diagnostics;
    @FXML private Button previous, following, hideFind;
    @FXML private Label filename, memoryTitle, outputTitle, status, counter, position, dialect, lexerTitle, lexerDescription;
    @FXML private StackPane editorPane, start;
    @FXML private VBox workbench;
    @FXML private HBox languageSlot, footerLanguage, findBar;
    @FXML private TextField query;
    @FXML private Separator executionDivider;
    @FXML private SplitPane panels, execution;
    @FXML private MenuBar menuBar;
    @FXML private javafx.scene.image.ImageView logo;

    @FXML private Button preferences;
    private CheckMenuItem reducedMotion;
    private boolean displayNumbers;
    private int currentFont;
    private String activeProject;
    @FXML private MenuButton projectName, recent;
    private WorkspaceLayout layout;
    private AnalysisTabs analysis;
    private DebugMap mapping = DebugMap.EMPTY;
    private final Set<Integer> breakpoints = new HashSet<>();
    private int stoppedAt = -1;
    private StudioMenus menus;
    private Menu runMenu;
    private CheckMenuItem runtimePanel;
    private final StudioMotion motion = new StudioMotion();
    private RunEngine.Invocation lastRun;
    private SourceHighlights highlights;
    private final Label hover = new Label();
    @FXML private Label chooseTitle, prefixDescription, lavaDescription, customTitle, startHint;
    @FXML private Button back, regex, prefix, lava, browse, openIr, importStart;
    @FXML private TabPane tabs;
    @FXML private ChoiceBox<String> language;
    @FXML private ChoiceBox<String> calcStage;
    private static final List<String> CALC_STAGES = List.of("lexer", "parser", "semantics", "codegen");
    @FXML private ListView<String> memory;
    @FXML private TextArea output;

    private final WorksheetEditor document = new WorksheetEditor();
    private final CodeArea editor = document.input;
    private final ExecutionMarker marker = new ExecutionMarker(editor);
    private final ListView<String> program = new ListView<>();
    private final StarterProjects starters = new StarterProjects();
    private final CompilerRegistry registry = new CompilerRegistry();
    private final Timeline clock = new Timeline(new KeyFrame(Duration.millis(90), e -> tick()));
    private final Preferences settings = Preferences.userNodeForPackage(MainController.class);
    private final Set<String> changed = new HashSet<>();
    private StudioSettings options = StudioSettings.load(settings);
    private static final PseudoClass SUCCESS = PseudoClass.getPseudoClass("success");
    private static final PseudoClass CURRENT = PseudoClass.getPseudoClass("current");
    private static final PseudoClass FAILED = PseudoClass.getPseudoClass("failed");
    private ResourceBundle labels;
    private CompilerMetadata compiler;
    private RunResult result;
    private ExecutionContext ctx;
    private String message = "welcome", detail = "", saved = "";
    private Path source;
    private boolean busy, fault, bundledProject, projectTests;
    private ExecutionFault executionFault;
    private int steps;
    private int last = -1;

    @FXML public void initialize() {
        editor.setId("editor");
        layout = new WorkspaceLayout(settings, panels, execution);
        configureMenus();
        menuBar.setUseSystemMenuBar(System.getProperty("os.name").startsWith("Mac"));
        start.sceneProperty().addListener((o, old, scene) -> StudioTheme.apply(scene, options.theme()));
        javafx.application.Platform.getPreferences().colorSchemeProperty().addListener((o, old, value) -> {
            if (options.theme() == StudioSettings.Theme.SYSTEM) StudioTheme.apply(start.getScene(), options.theme());
        });
        motion.tabs(tabs);
        for (var card : List.of(lexer, prefix, lava)) motion.lift(card);
        query.textProperty().addListener(o -> query.pseudoClassStateChanged(FAILED, false));
        findBar.addEventFilter(javafx.scene.input.KeyEvent.KEY_PRESSED, event -> {
            if (event.getCode() == javafx.scene.input.KeyCode.ESCAPE) {
                hideFind();
                event.consume();
            } else if (event.isShiftDown() && event.getCode() == javafx.scene.input.KeyCode.ENTER) {
                findPrevious();
                event.consume();
            }
        });
        applyPreferences(options);
        hover.setVisible(false);
        hover.setManaged(false);
        hover.setMouseTransparent(true);
        hover.setWrapText(true);
        hover.getStyleClass().add("source-hint");
        editorPane.getChildren().addAll(document.view(), hover);
        for (var area : List.of(editor, document.rules)) {
            area.setMouseOverTextDelay(java.time.Duration.ofMillis(300));
            area.addEventHandler(MouseOverTextEvent.MOUSE_OVER_TEXT_BEGIN, e -> {
                if (highlights == null) return;
                int index = document.offset(area) + e.getCharacterIndex();
                var point = e.getScreenPosition();
                showHint(highlights.hint(index), highlights.isError(index), point.getX(), point.getY());
            });
            area.addEventHandler(MouseOverTextEvent.MOUSE_OVER_TEXT_END, e -> hover.setVisible(false));
        }
        editorPane.setOnMouseExited(e -> hover.setVisible(false));
        editorPane.addEventFilter(javafx.scene.input.ScrollEvent.SCROLL, e -> {
            hover.setVisible(false);
            if (!e.isShortcutDown() || e.getDeltaY() == 0) return;
            settings.putInt("font", Math.clamp(currentFont + (e.getDeltaY() > 0 ? 1 : -1), 11, 28));
            options = StudioSettings.load(settings);
            preview(options);
            e.consume();
        });
        editorPane.addEventFilter(javafx.scene.input.MouseEvent.MOUSE_PRESSED, e -> hover.setVisible(false));
        editorPane.widthProperty().addListener(o -> hover.setVisible(false));
        editorPane.heightProperty().addListener(o -> hover.setVisible(false));
        clock.setCycleCount(Timeline.INDEFINITE);
        program.setId("program");
        program.getSelectionModel().setSelectionMode(SelectionMode.MULTIPLE);
        program.getSelectionModel().selectedIndexProperty().addListener((o, old, index) -> {
            if (analysis == null || analysis.linking()) return;
            int row = mapping.line(index.intValue()) - 1;
            if (row < 0) return;
            editor.selectRange(row, 0, row, editor.getParagraph(row).length());
            editor.requestFollowCaret();
        });
        editor.setOnMouseClicked(e -> {
            if (analysis == null || highlights == null || !e.isStillSincePress()
                    || e.getButton() != javafx.scene.input.MouseButton.PRIMARY) return;
            var point = editor.sceneToLocal(e.getSceneX(), e.getSceneY());
            editor.hit(point.getX(), point.getY()).getCharacterIndex().ifPresent(index -> {
                int row = editor.offsetToPosition(index, org.fxmisc.richtext.model.TwoDimensional.Bias.Forward).getMajor();
                int offset = index - editor.getAbsolutePosition(row, 0);
                int col = editor.getParagraph(row).getText().codePointCount(0, offset);
                analysis.selectSource(document.linesBefore(editor) + row + 1, col, mapping, program);
            });
        });
        program.getStyleClass().add("mono");
        program.setCellFactory(list -> new ListCell<>() {
            @Override protected void updateItem(String text, boolean empty) {
                super.updateItem(text, empty);
                boolean active = !empty && getIndex() == (stoppedAt >= 0 ? stoppedAt : last);
                pseudoClassStateChanged(CURRENT, active);
                setText(empty ? null : (active ? "▶ " : "  ") + String.format("%2d   ", getIndex() + 1) + text);
            }
        });
        memory.setCellFactory(list -> new ListCell<>() {
            @Override protected void updateItem(String text, boolean empty) {
                super.updateItem(text, empty);
                setText(empty ? null : text);
                pseudoClassStateChanged(CURRENT, !empty && changed.contains(text));
            }
        });
        calcStage.getItems().setAll(CALC_STAGES);
        calcStage.getSelectionModel().selectFirst();
        calcStage.valueProperty().addListener((o, previous, next) -> {
            if (next != null && "example:first-lexer".equals(activeProject)) {
                breakpoints.clear();
                clearResult();
                showStatus("ready");
            }
        });
        language.getItems().setAll("English", "Español");
        language.getSelectionModel().selectedIndexProperty().addListener((o, prev, index) -> {
            String code = index.intValue() == 1 ? "es" : "en";
            settings.put("language", code);
            options = StudioSettings.load(settings);
            localize(code);
        });
        String locale = settings.get("language", Locale.getDefault().getLanguage());
        language.getSelectionModel().select("es".equals(locale) ? 1 : 0);
        document.active.addListener(o -> updatePosition());
        for (var area : List.of(editor, document.rules)) {
            area.caretPositionProperty().addListener(o -> updatePosition());
            area.textProperty().addListener((o, old, text) -> {
                breakpoints.clear();
                marker.invalidate();
                clearResult();
                if (area == document.rules) resetGutter();
                showStatus(compiler == null ? "welcome" : "ready");
            });
        }
        showStart(true);
    }

    private void configureMenus() {
        menus = new StudioMenus(menuBar);
        Menu file = menus.add("fileMenu");
        menus.action(file, "project", "Shortcut+Shift+O", this::openProject);
        menus.action(file, "open", "Shortcut+O", this::openSource);
        menus.action(file, "openIr", null, this::openQuartets);
        menus.action(file, "importFolder", null, this::importResults);
        file.getItems().add(new SeparatorMenuItem());
        menus.action(file, "saveNow", "Shortcut+S", this::saveCurrent);
        menus.action(file, "save", "Shortcut+Shift+S", this::saveSource);
        file.getItems().add(new SeparatorMenuItem());
        menus.action(file, "closeProject", "Shortcut+Shift+W", this::closeProject);
        menus.action(file, "quit", "Shortcut+Q", () -> {
            if (canDiscard()) start.getScene().getWindow().hide();
        });

        Menu editMenu = menus.add("editMenu");
        menus.action(editMenu, "undo", "Shortcut+Z", () -> document.active.get().undo())
                .disableProperty().bind(javafx.beans.binding.Bindings.createBooleanBinding(
                        () -> !document.active.get().isUndoAvailable() || !editor.isEditable(), document.active,
                        editor.undoAvailableProperty(), document.rules.undoAvailableProperty(), editor.editableProperty()));
        menus.action(editMenu, "redo", "Shortcut+Shift+Z", () -> document.active.get().redo())
                .disableProperty().bind(javafx.beans.binding.Bindings.createBooleanBinding(
                        () -> !document.active.get().isRedoAvailable() || !editor.isEditable(), document.active,
                        editor.redoAvailableProperty(), document.rules.redoAvailableProperty(), editor.editableProperty()));
        editMenu.getItems().add(new SeparatorMenuItem());
        menus.action(editMenu, "cut", "Shortcut+X", () -> document.active.get().cut());
        menus.action(editMenu, "copy", "Shortcut+C", () -> document.active.get().copy());
        menus.action(editMenu, "paste", "Shortcut+V", () -> document.active.get().paste());
        menus.action(editMenu, "selectAll", "Shortcut+A", () -> document.active.get().selectAll());
        menus.action(editMenu, "find", "Shortcut+F", this::showFind);

        editMenu.getItems().add(new SeparatorMenuItem());
        menus.action(editMenu, "preferences", "Shortcut+Comma", this::showSettings);
        Menu view = menus.add("viewMenu");
        runtimePanel = menus.option(view, "runtimePanel", true, value -> refresh());
        menus.action(view, "resetLayout", null, () -> {
            runtimePanel.setSelected(true);
            layout.reset();
        });
        view.getItems().add(new SeparatorMenuItem());
        menus.action(view, "language", null, language::show);
        boolean reduced = settings.getBoolean("reduceMotion", false);
        motion.setReduced(reduced);
        reducedMotion = menus.option(view, "reduceMotion", reduced, value -> {
            motion.setReduced(value);
            settings.putBoolean("reduceMotion", value);
            options = StudioSettings.load(settings);
        });

        Menu project = menus.add("projectMenu");
        menus.action(project, "inspect", "Shortcut+I", () -> inspectProject(false));
        menus.action(project, "lastRun", null, () -> inspectProject(true));
        menus.action(project, "tests", "Shortcut+Shift+T", this::runTests);
        menus.projectPicker(projectName, "inspect", "lastRun", "tests", "", "project", "closeProject");

        runMenu = menus.add("runMenu");
        menus.tool(runMenu, scan, "Shift+F7");
        menus.tool(runMenu, compile, "F7");
        runMenu.getItems().add(new SeparatorMenuItem());
        menus.tool(runMenu, run, "F5");
        menus.tool(runMenu, pause, "F6");
        menus.tool(runMenu, sourceStep, "F8");
        menus.tool(runMenu, step, "F10");
        menus.tool(runMenu, restart, "Shift+F5");
        runMenu.getItems().add(new SeparatorMenuItem());
        menus.action(runMenu, "toggleBreakpoint", "F9", () -> toggleBreakpoint(editor.getCurrentParagraph() + 1));
        menus.action(runMenu, "clearBreakpoints", null, () -> {
            breakpoints.clear();
            resetGutter();
            refresh();
        });

        Menu help = menus.add("helpMenu");
        menus.action(help, "exercise", "F1", this::showGuide);
        menus.action(help, "docs", null, () -> information("docs", tr("quickStart")));
        menus.action(help, "about", null, () -> information("about", tr("aboutText")));
    }

    @SuppressWarnings("deprecation") // JavaFX 25 exposes extended headers as a preview API.
    public void prepareWindow(javafx.stage.Stage stage) {
        stage.addEventHandler(javafx.stage.WindowEvent.WINDOW_HIDDEN, e -> layout.save());
        boolean nativeFrame = options.nativeFrame() || Boolean.getBoolean("quartet.nativeFrame");
        if (!nativeFrame) {
            stage.initStyle(javafx.stage.StageStyle.EXTENDED);
            javafx.scene.layout.HeaderBar.setPrefButtonHeight(stage, 44);
            javafx.scene.layout.HeaderBar.setDragType(logo, javafx.scene.layout.HeaderDragType.DRAGGABLE);
        }
        logo.setManaged(!nativeFrame);
        logo.setVisible(!nativeFrame);
    }

    public void restoreProject() {
        if (!options.reopen()) return;
        openRecent(settings.get("recentProject", ""));
    }

    private static String recentId(String id) {
        // Early previews used "lexer" for the .mini playground.
        return "example:lexer".equals(id) ? "example:regex" : id;
    }

    private void openRecent(String id) {
        String recent = recentId(id);
        if (recent.isBlank()) return;
        if (Set.of("example:first-lexer", "example:regex", "example:prefix", "example:lava").contains(recent)) {
            openExample(recent.substring("example:".length()));
            return;
        }
        try {
            switchLocalProject(registry.readProject(Path.of(recent)));
        } catch (IOException | java.nio.file.InvalidPathException ex) {
            if (recent.equals(settings.get("recentProject", ""))) settings.remove("recentProject");
            updateRecents(null, recent);
            pickerError("invalid", ex.getMessage());
        }
    }

    private void updateRecents(String opened, String removed) {
        var paths = new LinkedHashSet<String>();
        if (opened != null) paths.add(opened);
        for (int i = 0; i < 5; i++) {
            String path = recentId(settings.get("recent." + i, ""));
            if (!path.isBlank() && !path.equals(removed)) paths.add(path);
        }
        recent.getItems().clear();
        recent.setText(tr("recent"));
        int i = 0;
        for (String path : paths) {
            if (i == 5) break;
            if (opened != null || removed != null) settings.put("recent." + i, path);
            String name = switch (path) {
                case "example:first-lexer" -> tr("lexerTitle") + " · Calc";
                case "example:regex" -> tr("regex");
                case "example:prefix" -> "Prefix";
                case "example:lava" -> "Lava";
                default -> path;
            };
            var item = new MenuItem(name);
            item.setMnemonicParsing(false);
            item.setOnAction(e -> openRecent(path));
            recent.getItems().add(item);
            i++;
        }
        if (removed != null) while (i < 5) settings.remove("recent." + i++);
        recent.setManaged(!paths.isEmpty());
        recent.setVisible(!paths.isEmpty());
    }

    private void rememberProject() {
        if (options.reopen() && activeProject != null) settings.put("recentProject", activeProject);
        else settings.remove("recentProject");
    }

    private void preview(StudioSettings next) {
        StudioTheme.apply(start.getScene(), next.theme());
        motion.setReduced(next.reduced());
        displayNumbers = next.numbers();
        currentFont = next.font();
        for (var area : List.of(editor, document.rules)) {
            area.setWrapText(next.wrap());
            area.setStyle("-fx-font-size: " + currentFont + "px;");
            area.getStyleClass().removeIf(name -> name.startsWith("tab-width-"));
            area.getStyleClass().add("tab-width-" + next.tab());
        }
        resetGutter();
    }

    private void applyPreferences(StudioSettings next) {
        options = next;
        preview(next);
        reducedMotion.setSelected(next.reduced());
        clock.setRate(90.0 / next.delay());
    }

    @FXML private void showSettings() {
        if (busy || playing()) return;
        try {
            var value = SettingsController.open(start.getScene().getWindow(), labels, options, this::preview, motion);
            if (value != null) {
                value.save(settings);
                options = value;
                language.getSelectionModel().select("es".equals(value.language()) ? 1 : 0);
                rememberProject();
            }
        } catch (IOException e) {
            pickerError("fileError", e.getMessage());
        } finally {
            applyPreferences(options);
            refresh();
        }
    }

    private void information(String title, String text) {
        var alert = new Alert(Alert.AlertType.INFORMATION, text, ButtonType.OK);
        StudioTheme.own(alert, start.getScene().getWindow());
        alert.setTitle("Quartet Studio");
        alert.setHeaderText(tr(title));
        alert.getDialogPane().setPrefWidth(510);
        alert.showAndWait();
    }

    @FXML private void showGuide() {
        if (compiler != null) information("exercise", compiler.guideFor(labels.getLocale()));
    }

    private void showFind() {
        findBar.setManaged(true);
        findBar.setVisible(true);
        String selected = document.active.get().getSelectedText();
        if (!selected.isEmpty() && !selected.contains("\n")) query.setText(selected);
        query.requestFocus();
        query.selectAll();
    }

    @FXML private void hideFind() {
        findBar.setVisible(false);
        findBar.setManaged(false);
        query.clear();
        document.active.get().requestFocus();
    }

    @FXML private void findNext() { find(false); }
    @FXML private void findPrevious() { find(true); }

    private void find(boolean backwards) {
        var area = document.active.get();
        String term = query.getText();
        if (term.isEmpty()) return;
        String text = area.getText();
        int start = backwards ? text.lastIndexOf(term, area.getSelection().getStart() - 1)
                : text.indexOf(term, area.getSelection().getEnd());
        if (start < 0) start = backwards ? text.lastIndexOf(term) : text.indexOf(term);
        query.pseudoClassStateChanged(FAILED, start < 0);
        if (start < 0) return;
        area.selectRange(start, start + term.length());
        area.requestFollowCaret();
    }

    private void closeProject() {
        if (busy || playing() || !canDiscard()) return;
        clearResult();
        compiler = null;
        source = null;
        lastRun = null;
        projectTests = bundledProject = false;
        activeProject = null;
        rememberProject();
        saved = "";
        document.load("", false);
        hideFind();
        showStart(true);
        back.setManaged(false);
        back.setVisible(false);
        showStatus("welcome");
    }

    private void saveCurrent() {
        if (source == null || bundledProject && source.startsWith(compiler.rootDir().toPath())) saveSource();
        else writeSource(source);
    }

    @FXML private void showErrors() {
        tabs.getTabs().stream().filter(t -> "errors".equals(t.getId())).findFirst()
                .ifPresent(t -> tabs.getSelectionModel().select(t));
    }

    private void updatePosition() {
        var area = document.active.get();
        int row = area.getCurrentParagraph();
        int offset = area.getCaretColumn();
        String line = area.getParagraph(row).getText();
        position.setText(tr("ln") + " " + (document.linesBefore(area) + row + 1) + "   " + tr("col") + " "
                + line.codePointCount(0, Math.min(offset, line.length())));
    }

    private String tr(String key) { return labels.getString(key); }

    private void localize(String code) {
        labels = ResourceBundle.getBundle("vgh.quartet.studio.ui.Messages", Locale.forLanguageTag(code),
                ResourceBundle.Control.getNoFallbackControl(ResourceBundle.Control.FORMAT_PROPERTIES));
        menus.localize(labels);
        document.localize(labels);
        calcStage.setAccessibleText(tr("calcStage"));
        calcStage.setConverter(new javafx.util.StringConverter<>() {
            public String toString(String stage) {
                return stage == null ? "" : (CALC_STAGES.indexOf(stage) + 1) + " · " + tr("stage." + stage);
            }
            public String fromString(String text) { throw new UnsupportedOperationException(); }
        });
        for (var node : List.of(compile, run, pause, step, sourceStep, restart, memoryTitle, outputTitle, chooseTitle,
                prefixDescription, lavaDescription, customTitle, startHint, browse, openIr, back, scan, lexerTitle, lexerDescription, regex))
            node.setText(tr(node.getId()));
        query.setPromptText(tr("find"));
        iconHint(preferences, "preferences");
        iconHint(guide, "exercise");
        iconHint(previous, "prevMatch");
        iconHint(following, "nextMatch");
        iconHint(hideFind, "close");
        updateRecents(null, null);
        resetGutter();
        updatePosition();
        lexer.setAccessibleText(tr("lexerTitle") + " · " + tr("lexerDescription"));
        regex.setTooltip(new Tooltip(tr("regexHint")));
        prefix.setAccessibleText("Prefix · " + tr("prefixDescription"));
        lava.setAccessibleText("Lava · " + tr("lavaDescription"));
        importStart.setText(tr("importFolder"));
        browse.setTooltip(new Tooltip(tr("trust")));
        language.setAccessibleText(tr("language"));
        memory.setPlaceholder(new Label(tr("noValues")));
        Tab selected = tabs.getSelectionModel().getSelectedItem();
        populateAnalysis();
        if (selected != null) tabs.getTabs().stream().filter(t -> t.getId().equals(selected.getId()))
                .findFirst().ifPresent(t -> tabs.getSelectionModel().select(t));
        refresh();
    }

    private void iconHint(Button button, String key) {
        button.setAccessibleText(tr(key));
        button.setTooltip(new Tooltip(tr(key)));
    }

    private void inspectProject(boolean last) {
        if (compiler == null || isQuartets()) return;
        hover.setVisible(false);
        try {
            new ProjectInspector(labels, motion).show(start.getScene().getWindow(), compiler, bundledProject, lastRun, last);
        } catch (IOException e) {
            pickerError("fileError", e.getMessage());
        }
    }

    private void openProject() {
        if (start.isVisible()) browseProject();
        else showStart(true);
    }

    @FXML private void resumeWorkspace() {
        showStart(false);
    }

    private void showStart(boolean choosing) {
        boolean returning = choosing && (workbench.isVisible() || back.isVisible());
        if (choosing == workbench.isVisible()) motion.reveal(choosing ? start : workbench);
        HBox slot = choosing ? languageSlot : footerLanguage;
        if (language.getParent() != slot) {
            ((HBox) language.getParent()).getChildren().remove(language);
            slot.getChildren().add(language);
        }
        workbench.setVisible(!choosing);
        workbench.setManaged(!choosing);
        for (var node : List.of(position, dialect, counter)) {
            node.setVisible(!choosing);
            node.setManaged(!choosing);
        }
        start.setVisible(choosing);
        start.setManaged(choosing);
        back.setVisible(returning);
        back.setManaged(returning);
        refresh();
    }

    @FXML private void openLexer() { openExample("first-lexer"); }
    @FXML private void openRegex() { openExample("regex"); }
    @FXML private void openPrefix() { openExample("prefix"); }
    @FXML private void openLava() { openExample("lava"); }

    private void openExample(String name) {
        try {
            var folder = starters.folder(name);
            switchProject(registry.readProject(folder), true, "example:" + name);
        } catch (IOException e) {
            pickerError("fileError", e.getMessage());
        }
    }

    @FXML private void browseProject() {
        var chooser = ProjectFiles.manifest(labels);
        ProjectFiles.startIn(chooser, new File(settings.get("projectDir", "compilers")));
        File file = chooser.showOpenDialog(start.getScene().getWindow());
        if (file == null) return;
        if (!file.getName().equals("compiler.json")) {
            pickerError("invalid", file.toString());
            return;
        }
        try {
            switchLocalProject(registry.readProject(file.toPath().getParent()));
        } catch (IOException e) {
            pickerError("invalid", e.getMessage());
        }
    }

    private void switchLocalProject(CompilerMetadata next) {
        switchProject(next, false, next.rootDir().getAbsolutePath());
    }

    private void switchProject(CompilerMetadata next, boolean bundled, String identifier) {
        if (!bundled) {
            var accept = new ButtonType(tr("project"), ButtonBar.ButtonData.OK_DONE);
            var cancel = new ButtonType(tr("cancel"), ButtonBar.ButtonData.CANCEL_CLOSE);
            var confirm = new Alert(Alert.AlertType.CONFIRMATION, tr("trust"), accept, cancel);
            confirm.setTitle(tr("project"));
            confirm.setHeaderText(next.getAbsoluteEntryPoint().toString());
            StudioTheme.own(confirm, start.getScene().getWindow());
            if (confirm.showAndWait().orElse(cancel) != accept) return;
        }
        if (!canDiscard()) return;
        Path folder = next.rootDir().toPath();
        Path sample = folder.resolve("example." + next.extensions().getFirst());
        try {
            // Read before changing the active project. A failed open leaves the old editor intact.
            boolean example = Files.isRegularFile(sample) && !Files.isSymbolicLink(sample);
            String input = example ? Files.readString(sample) : "";
            compiler = next;
            activeProject = identifier;
            calcStage.getSelectionModel().selectFirst();
            updateRecents(identifier, null);
            rememberProject();
            projectTests = Files.isRegularFile(folder.resolve("tests.json"));
            bundledProject = bundled;
            if (!bundled && folder.getParent() != null) settings.put("projectDir", folder.getParent().toString());
            setSource(example ? sample : null, input);
        } catch (IOException e) {
            pickerError("fileError", e.getMessage());
        }
    }

    @FXML private void openQuartets() { chooseSource(true); }
    private void openSource() { chooseSource(false); }

    private void chooseSource(boolean standalone) {
        var chooser = ProjectFiles.source(labels, standalone ? null : compiler, standalone || isQuartets());
        chooser.setTitle(tr(standalone ? "openIr" : "open"));
        if (standalone) {
            ProjectFiles.startIn(chooser, new File("core/src/main/resources/examples"));
        } else {
            ProjectFiles.startIn(chooser, sourceDirectory());
        }
        File file = chooser.showOpenDialog(start.getScene().getWindow());
        if (file == null || !canDiscard()) return;
        try {
            String input = Files.readString(file.toPath());
            if (standalone) {
                compiler = null;
                projectTests = false;
                bundledProject = false;
                activeProject = null;
                rememberProject();
            }
            setSource(file.toPath(), input);
        } catch (IOException e) { pickerError("fileError", e.getMessage()); }
    }

    private File sourceDirectory() {
        if (source != null && (!bundledProject || !source.getParent().equals(compiler.rootDir().toPath())))
            return source.getParent().toFile();
        if (compiler == null) return null;
        if (!bundledProject) return compiler.rootDir();
        // Never offer to save a student's work in the temporary example directory.
        File examples = new File("compilers", compiler.language().toLowerCase(Locale.ROOT));
        return examples.isDirectory() ? examples : new File(System.getProperty("user.home"));
    }

    private void pickerError(String key, String reason) {
        var alert = new Alert(Alert.AlertType.ERROR);
        StudioTheme.own(alert, start.getScene().getWindow());
        alert.setTitle("Quartet Studio");
        alert.setHeaderText(tr(key));
        alert.setContentText(reason);
        alert.showAndWait();
    }

    public boolean canDiscard() {
        if (!saved.equals(document.text())) {
            var save = new ButtonType(tr("saveNow"), ButtonBar.ButtonData.YES);
            var discard = new ButtonType(tr("discard"), ButtonBar.ButtonData.OK_DONE);
            var cancel = new ButtonType(tr("cancel"), ButtonBar.ButtonData.CANCEL_CLOSE);
            var alert = new Alert(Alert.AlertType.CONFIRMATION, tr("replace"), save, discard, cancel);
            alert.setTitle("Quartet Studio");
            alert.setHeaderText(filename.getText());
            StudioTheme.own(alert, start.getScene().getWindow());
            var choice = alert.showAndWait().orElse(cancel);
            if (choice == save) {
                saveCurrent();
                return saved.equals(document.text());
            }
            return choice == discard;
        }
        return true;
    }

    private void setSource(Path path, String input) {
        breakpoints.clear();
        clearResult();
        lastRun = null;
        hideFind();
        source = path;
        document.load(input, "example:regex".equals(activeProject) && !isQuartets());
        document.localize(labels);
        resetGutter();
        saved = document.text();
        resumeWorkspace();
        if (isQuartets()) compile();
        else showStatus(compiler == null ? "welcome" : "ready");
        editor.requestFocus();
    }

    private void saveSource() {
        var chooser = ProjectFiles.source(labels, compiler, isQuartets());
        chooser.setTitle(tr("save"));
        ProjectFiles.startIn(chooser, sourceDirectory());
        if (source != null) chooser.setInitialFileName(source.getFileName().toString());
        else if (compiler != null) chooser.setInitialFileName("example." + compiler.extensions().getFirst());
        File file = chooser.showSaveDialog(start.getScene().getWindow());
        if (file != null) writeSource(file.toPath());
    }

    private void writeSource(Path path) {
        try {
            boolean oldMode = isQuartets();
            source = Files.writeString(path, document.text());
            if (oldMode != isQuartets()) {
                clearResult();
                lastRun = null;
                showStatus("ready");
            }
            saved = document.text();
            refresh();
        } catch (IOException e) { error("fileError", e.getMessage()); }
    }

    @FXML private void importResults() {
        var chooser = new FileChooser();
        chooser.setTitle(tr("chooseResult"));
        chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter(tr("resultFiles"),
                "tokens.json", "tables.json", "reductions.json", "tree.json", "errors.json",
                "lines.json", "statements.json", "quartets.quartets", "console.txt"));
        File file = chooser.showOpenDialog(start.getScene().getWindow());
        if (file == null) return;
        try {
            var imported = ResultLoader.load(file.toPath().getParent(), null, 0);
            clearResult();
            resumeWorkspace();
            lastRun = null;
            display(imported);
        } catch (IOException | RuntimeException e) { pickerError("importError", e.getMessage()); }
    }

    private boolean isQuartets() {
        return source != null && source.toString().toLowerCase(Locale.ROOT).endsWith(".quartets");
    }

    private void runTests() {
        if (busy || compiler == null || playing()) return;
        var selected = compiler;
        var config = options;
        var task = new Task<List<ProjectTests.Result>>() {
            @Override protected List<ProjectTests.Result> call() throws IOException {
                return ProjectTests.run(selected, config.engine(), config.limit());
            }
        };
        busy = true;
        refresh();
        var dialog = new Alert(Alert.AlertType.INFORMATION, "", ButtonType.CANCEL);
        dialog.setTitle(tr("tests"));
        dialog.setHeaderText(tr("testing"));
        StudioTheme.own(dialog, start.getScene().getWindow());
        dialog.setOnHidden(e -> {
            task.cancel();
            busy = false;
            refresh();
        });
        task.setOnSucceeded(e -> {
            var results = task.getValue();
            long passed = results.stream().filter(ProjectTests.Result::passed).count();
            dialog.setHeaderText(tr("passed") + "  " + passed + " / " + results.size());
            var report = new TextArea(String.join("\n", results.stream().map(r ->
                    r.passed() ? "✓  " + r.name() : "✗  " + r.name() + "  ·  " + r.mismatch()).toList()));
            report.setEditable(false);
            report.setWrapText(true);
            report.setPrefRowCount(Math.min(14, results.size() + 3));
            dialog.getDialogPane().setContent(report);
            dialog.getButtonTypes().setAll(ButtonType.CLOSE);
            dialog.getDialogPane().getScene().getWindow().sizeToScene();
        });
        task.setOnFailed(e -> {
            dialog.setHeaderText(tr("failed"));
            dialog.setContentText(task.getException().getMessage());
            dialog.getButtonTypes().setAll(ButtonType.CLOSE);
        });
        dialog.show();
        Thread.startVirtualThread(task);
    }

    @FXML private void compile() { analyze(false); }
    @FXML private void scan() { analyze(true); }

    private void analyze(boolean lexerOnly) {
        if (busy) return;
        clearResult();
        if (isQuartets()) {
            display(ResultLoader.fromQuartets(document.text()));
            return;
        }
        if (compiler == null) return;
        busy = true;
        showStatus("busy");
        var selected = compiler;
        String text = document.text();
        List<String> arguments = "example:first-lexer".equals(activeProject)
                ? List.of("--stage", calcStage.getValue()) : List.of();
        var engine = options.engine();
        Task<RunResult> task = new Task<>() {
            @Override protected RunResult call() throws IOException {
                return engine.run(selected, text, lexerOnly, arguments);
            }
        };
        task.setOnSucceeded(e -> {
            busy = false;
            lastRun = engine.invocation();
            try { display(task.getValue()); }
            catch (RuntimeException ex) { error("failed", ex.getMessage()); }
        });
        task.setOnFailed(e -> {
            busy = false;
            lastRun = engine.invocation();
            String reason = task.getException().getMessage();
            if (task.getException() instanceof RunEngine.CompileTimeout) error("timeout", "");
            else if (task.getException() instanceof RunEngine.LaunchFailure) error("launchFailed", reason);
            else error("invalidOutput", reason);
        });
        Thread.startVirtualThread(task);
    }

    private void clearResult() {
        clock.stop();
        marker.clear();
        mapping = DebugMap.EMPTY;
        stoppedAt = -1;
        hover.setVisible(false);
        if (highlights != null) {
            highlights = null;
            editor.clearStyle(0, editor.getLength());
            document.rules.clearStyle(0, document.rules.getLength());
            resetGutter();
        }
        ctx = null;
        fault = false;
        steps = 0;
        last = -1;
        output.clear();
        memory.getItems().clear();
        changed.clear();
        if (result != null) {
            result = null;
            program.getItems().clear();
            populateAnalysis();
        }
    }

    private void populateAnalysis() {
        analysis = new AnalysisTabs(tabs, labels, this::showDiagnostic, this::showToken);
        analysis.populate(result, program);
    }

    private void display(RunResult next) {
        result = next;
        if (next.sourceCode() != null && next.sourceCode().equals(document.text())) {
            mapping = DebugMap.of(next);
            if (mapping.mapped()) breakpoints.removeIf(line -> !mapping.executable(line));
            highlights = new SourceHighlights(next, compiler);
            document.highlight(highlights);
            resetGutter();
        }
        program.getItems().setAll(next.quads().stream().map(Object::toString).toList());
        populateAnalysis();
        if (next.hasErrors()) {
            var first = next.errors().getFirst();
            if ("exit".equals(first.phase()) && next.rawOutput().contains("No module named 'ply'"))
                error("missingPly", "");
            else error("exit".equals(first.phase()) ? "processFailed" : "failed", first.message());
        } else if (!next.quads().isEmpty()) restart();
        else showStatus("partial");
    }

    @FXML private void restart() {
        clock.stop();
        ctx = null;
        steps = 0;
        last = stoppedAt = -1;
        fault = false;
        output.clear();
        changed.clear();
        memory.getItems().clear();
        program.refresh();
        program.scrollTo(0);
        marker.clear();
        try {
            ctx = new ExecutionContext(result.quads());
            ctx.setOut(output::appendText);
            showStatus("compiled");
        } catch (RuntimeException e) { executionError(e); }
    }

    @FXML private void run() { clock.play(); showStatus("running"); }
    @FXML private void pause() { clock.stop(); showStatus("paused"); }

    private void toggleBreakpoint(int line) {
        if (!mapping.executable(line)) return;
        if (!breakpoints.add(line)) breakpoints.remove(line);
        editor.recreateParagraphGraphic(line - 1);
        refresh();
    }

    private void tick() {
        if (ctx == null || !ctx.hasNext()) { clock.stop(); return; }
        int pc = ctx.getPc();
        if (stoppedAt != pc && mapping.entersLine(last, pc) && breakpoints.contains(mapping.line(pc))) {
            clock.stop();
            stoppedAt = pc;
            markInstruction(pc, mapping.line(pc));
            showStatus("breakpoint");
        } else step();
    }

    private void markInstruction(int pc, int sourceLine) {
        program.refresh();
        if (options.follow() && program.getItems().size() * 36 > program.getHeight())
            program.scrollTo(Math.max(0, pc - 3));
        marker.show(sourceLine, options.follow());
    }

    @FXML private void step() { advance(false); }
    @FXML private void sourceStep() { advance(true); }

    private void advance(boolean bySource) {
        if (ctx == null || !ctx.hasNext() || fault || steps >= options.limit()) return;
        try {
            stoppedAt = -1;
            int group = mapping.group(ctx.getPc());
            int sourceLine = mapping.line(ctx.getPc());
            var before = new HashMap<>(ctx.getMemory());
            do {
                int pc = ctx.getPc();
                ctx.step();
                last = pc;
                steps++;
            } while (bySource && ctx.hasNext() && steps < options.limit()
                    && mapping.sameStep(group, last, ctx.getPc())
                    && !(mapping.entersLine(last, ctx.getPc()) && breakpoints.contains(mapping.line(ctx.getPc()))));
            // An implicit loop back-edge can be the last quartet of a source step.
            markInstruction(last, bySource ? sourceLine : mapping.line(last));
            changed.clear();
            var rows = new ArrayList<String>();
            ctx.getMemory().forEach((ref, value) -> {
                boolean updated = !Objects.equals(before.get(ref), value);
                String old = updated && before.containsKey(ref) ? before.get(ref) + " → " : "";
                String row = ref + "    " + old + value;
                if (updated) changed.add(row);
                rows.add(row);
            });
            Collections.sort(rows);
            memory.getItems().setAll(rows);
            memory.refresh();
            if (!ctx.hasNext() || steps >= options.limit()) {
                clock.stop();
                showStatus(ctx.hasNext() ? "limit" : "finished");
            } else showStatus(playing() ? "running" : "paused");
        } catch (RuntimeException e) {
            clock.stop();
            executionError(e);
        }
    }

    private void showHint(String text, boolean failed, double screenX, double screenY) {
        if (text.isBlank()) return;
        var point = editorPane.screenToLocal(screenX, screenY);
        hover.setText(text);
        hover.pseudoClassStateChanged(FAILED, failed);
        hover.setVisible(true);
        hover.applyCss();
        double width = Math.min(460, editorPane.getWidth() - 16);
        width = Math.min(width, hover.prefWidth(-1));
        double height = Math.min(editorPane.getHeight() - 16, hover.prefHeight(width));
        double x = Math.max(8, Math.min(point.getX() + 10, editorPane.getWidth() - width - 8));
        double y = point.getY() + 18;
        if (y + height > editorPane.getHeight() - 8) y = Math.max(8, point.getY() - height - 18);
        hover.resizeRelocate(Math.floor(x), Math.floor(y), Math.ceil(width), Math.ceil(height));
    }

    private void resetGutter() {
        resetGutter(editor);
        resetGutter(document.rules);
    }

    private void resetGutter(CodeArea area) {
        if (!displayNumbers && !mapping.mapped()) {
            area.setParagraphGraphicFactory(null);
            return;
        }
        var lines = LineNumberFactory.get(area);
        area.setParagraphGraphicFactory(row -> {
            int line = row + document.linesBefore(area) + 1;
            var number = displayNumbers ? lines.apply(row) : new Label();
            if (displayNumbers && line != row + 1) {
                var label = (Label) number;
                label.textProperty().unbind();
                label.setText(Integer.toString(line));
            }
            if (!displayNumbers) number.getStyleClass().addAll("lineno", "compact-gutter");
            number.setStyle("-fx-font-size: " + Math.max(10, currentFont - 2) + "px;");
            if (mapping.executable(row + 1)) {
                number.getStyleClass().add("breakable");
                if (breakpoints.contains(row + 1)) number.getStyleClass().add("breakpoint");
                Tooltip.install(number, new Tooltip(tr("toggleBreakpoint") + "  ·  F9"));
                number.setOnMouseClicked(e -> {
                    if (e.getButton() == javafx.scene.input.MouseButton.PRIMARY) toggleBreakpoint(row + 1);
                    e.consume();
                });
            }
            if (marker.marks(row)) number.getStyleClass().add("executing-line");
            String message = highlights == null ? null : highlights.gutter(line);
            if (message != null) {
                number.getStyleClass().add("error-line");
                number.setOnMouseEntered(e -> showHint(message, true, e.getScreenX(), e.getScreenY()));
                number.setOnMouseExited(e -> hover.setVisible(false));
            }
            return number;
        });
    }

    private void showDiagnostic(RunResult.ErrorRecord error) {
        if (highlights == null) return;
        IndexRange range = highlights.range(error);
        if (range == null) return;
        document.select(range.getStart(), range.getEnd());
    }

    private void showToken(RunResult.TokenRecord token) {
        int row = token.line() - 1 - document.linesBefore(editor);
        if (result == null || result.sourceCode() == null) return;
        if (row < 0 || row >= editor.getParagraphs().size()) {
            editor.deselect();
            return;
        }
        IndexRange range = tokenRange(editor.getParagraph(row).getText(), token);
        if (range == null) {
            editor.deselect();
            return;
        }
        editor.selectRange(row, range.getStart(), row, range.getEnd());
        editor.requestFollowCaret();
    }

    static IndexRange tokenRange(String text, RunResult.TokenRecord token) {
        // PLY counts Unicode code points. RichTextFX indexes UTF-16 code units.
        int start = token.col_start(), end = token.col_end();
        if (start < 0 || end <= start || end > text.codePointCount(0, text.length())) return null;
        return new IndexRange(text.offsetByCodePoints(0, start), text.offsetByCodePoints(0, end));
    }

    private void executionError(RuntimeException e) {
        fault = true;
        executionFault = e instanceof ExecutionFault f ? f : null;
        String position = ctx == null ? "" : "#" + (ctx.getPc() + 1);
        error("runtime", executionFault == null ? position + " " + e.getMessage() : position);
    }

    private void showStatus(String key) {
        message = key;
        detail = "";
        status.pseudoClassStateChanged(FAILED, false);
        refresh();
    }

    private void error(String key, String reason) {
        message = key;
        detail = reason == null || reason.isBlank() ? "" : " · " + reason;
        status.pseudoClassStateChanged(FAILED, true);
        refresh();
    }

    private boolean playing() { return clock.getStatus() == Timeline.Status.RUNNING; }

    private void refresh() {
        projectName.setText(isQuartets() ? tr("ir") : compiler == null ? tr("noProject") : compiler.name());
        boolean calc = "example:first-lexer".equals(activeProject) && !isQuartets();
        calcStage.setVisible(calc);
        calcStage.setManaged(calc);
        calcStage.setDisable(busy || playing());
        String action = switch (activeProject == null ? "" : activeProject) {
            case "example:first-lexer" -> "lexer".equals(calcStage.getValue()) ? "scan" : "compile";
            case "example:regex" -> "testRules";
            default -> "compile";
        };
        compile.setText(tr(isQuartets() ? "validate" : action));
        boolean hasProject = workbench.isVisible() && compiler != null && !isQuartets();
        boolean hasGuide = hasProject && !compiler.guideFor(labels.getLocale()).isBlank();
        guide.setVisible(hasGuide);
        guide.setManaged(hasGuide);
        dialect.setText(isQuartets() ? tr("ir") : compiler == null ? "" : compiler.language());
        int errors = result == null ? 0 : result.errors().size();
        diagnostics.setVisible(result != null && workbench.isVisible());
        diagnostics.setManaged(diagnostics.isVisible());
        diagnostics.setText(errors + " " + tr(errors == 1 ? "errorOne" : "errorMany"));
        diagnostics.pseudoClassStateChanged(FAILED, errors > 0);
        diagnostics.setDisable(errors == 0);
        ((org.kordamp.ikonli.javafx.FontIcon) diagnostics.getGraphic()).setIconLiteral(
                errors == 0 ? "fas-check-circle" : "fas-exclamation-circle");
        boolean canScan = compiler != null && compiler.supportsLexer() && !isQuartets();
        scan.setVisible(canScan);
        scan.setManaged(canScan);
        boolean executable = isQuartets() || result != null && !result.quads().isEmpty();
        boolean showRuntime = executable && runtimePanel.isSelected();
        runtimePanel.setDisable(!executable || !workbench.isVisible());
        layout.showRuntime(showRuntime);
        sourceStep.setText(tr(mapping.hasStatements() ? "sourceStep" : "lineStep"));
        for (var node : List.of(run, pause, step, sourceStep, restart, executionDivider)) {
            boolean show = executable && (node != sourceStep || mapping.mapped() && !isQuartets());
            node.setVisible(show);
            node.setManaged(show);
        }
        filename.setText((saved.equals(document.text()) ? "" : "• ") +
                (source == null ? tr("untitled") : source.getFileName().toString()));
        String explanation = "runtime".equals(message) && executionFault != null
                ? " · " + executionFault.describe(labels.getLocale()) : "";
        String summary = tr(message);
        if ("limit".equals(message)) summary = summary.replace("{limit}", Integer.toString(options.limit()));
        if ("timeout".equals(message)) summary = summary.replace("{timeout}", Integer.toString(options.timeout()));
        if ("breakpoint".equals(message)) summary = summary.replace("{line}", Integer.toString(mapping.line(stoppedAt)));
        status.setText(start.isVisible() ? "Quartet Studio 0.1.1" : summary + detail + explanation);
        if (status.getTooltip() == null) status.setTooltip(new Tooltip());
        status.getTooltip().setText(status.getText());
        status.pseudoClassStateChanged(SUCCESS, "compiled".equals(message) || "partial".equals(message) || "finished".equals(message));
        counter.setText(ctx == null ? "" : tr("steps") + "  " + steps +
                (ctx.hasNext() ? "     " + tr("next") + "  " + (ctx.getPc() + 1) : ""));
        boolean locked = busy || playing();
        editor.setEditable(!locked && workbench.isVisible());
        document.rules.setEditable(editor.isEditable());
        boolean active = workbench.isVisible();
        menus.enable(!locked, "project", "openIr", "importFolder");
        menus.enable(!locked && active, "open", "save", "saveNow", "cut", "paste");
        menus.enable(!locked && (active || back.isVisible()), "closeProject");
        menus.enable(!locked && hasProject, "inspect");
        menus.enable(!locked && hasProject && lastRun != null, "lastRun");
        menus.enable(!locked && hasProject && projectTests, "tests");
        menus.enable(hasGuide, "exercise");
        menus.enable(active, "resetLayout", "copy", "selectAll", "find");
        preferences.setDisable(locked);
        menus.enable(!locked, "preferences");
        runMenu.setDisable(!active);
        projectName.setDisable(locked);
        scan.setDisable(!active || locked || !canScan);
        compile.setDisable(!active || locked || (compiler == null && !isQuartets()));
        boolean ready = active && !locked && ctx != null && ctx.hasNext() && !fault && steps < options.limit();
        run.setDisable(!ready);
        step.setDisable(!ready);
        sourceStep.setDisable(!ready || !sourceStep.isVisible());
        menus.enable(active && mapping.mapped(), "toggleBreakpoint");
        menus.enable(active && !breakpoints.isEmpty(), "clearBreakpoints");
        pause.setDisable(!playing());
        restart.setDisable(!active || ctx == null);
    }
}
