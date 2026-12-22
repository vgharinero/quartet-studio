package vgh.quartet.studio.ui;

import javafx.animation.KeyFrame;
import javafx.animation.PauseTransition;
import javafx.animation.Timeline;
import javafx.concurrent.Task;
import javafx.css.PseudoClass;
import javafx.fxml.FXML;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.stage.FileChooser;
import javafx.util.Duration;
import org.fxmisc.richtext.CodeArea;
import org.fxmisc.richtext.event.MouseOverTextEvent;
import org.kordamp.ikonli.javafx.FontIcon;
import vgh.quartet.studio.QuartetStudioApp;
import vgh.quartet.studio.ir.Quad;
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
    @FXML private Label filename, memoryTitle, outputTitle, status, counter, position, dialect;
    @FXML private StackPane editorPane, start;
    @FXML private VBox workbench;
    @FXML private HBox languageSlot, footerLanguage, findBar;
    @FXML private TextField query;
    @FXML private Label matchCount;
    private EditorFind search;
    @FXML private Region header, executionDivider;
    @FXML private HBox startActions, workspaceActions, projectSlot;
    @FXML private FontIcon modified;
    private final FontIcon successIcon = new FontIcon("fas-check-circle");
    private final FontIcon failureIcon = new FontIcon("fas-exclamation-circle");
    private final FontIcon runningIcon = statusIcon("fas-play", "running");
    private final FontIcon pauseIcon = statusIcon("fas-pause", "paused");
    private final FontIcon breakpointIcon = statusIcon("fas-circle", "breakpoint");
    private final FontIcon limitIcon = statusIcon("fas-exclamation-triangle", "paused");
    private final FontIcon busyIcon = statusIcon("fas-hourglass-half", "busy");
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
    private StudioMenus menus;
    private StudioDialog exerciseGuide;
    private Menu runMenu;
    private CheckMenuItem runtimePanel;
    private final StudioMotion motion = new StudioMotion();
    private final Label hover = new Label();
    @FXML private Label chooseTitle, startHint;
    @FXML private Button back, regex, prefix, lava, browse, openIr, importStart;
    @FXML private TabPane tabs, sourceTabs;
    @FXML private HBox singleSource;
    private SourceDocument current = new SourceDocument();
    private MenuItem undo, redo;
    private int untitledCount;
    private boolean switchingSource;
    @FXML private StudioSelect<String> language, calcStage;
    private static final List<String> CALC_STAGES = List.of("lexer", "parser", "semantics", "codegen");
    @FXML private TableView<RuntimeTables.MemoryEntry> memory;
    @FXML private TextArea output;

    private final TableView<Quad> program = new TableView<>();
    private RuntimeTables runtimeTables;
    @FXML private Label outputEmpty;
    @FXML private Button copyOutput;
    private final PauseTransition copied = new PauseTransition(Duration.seconds(1.2));
    private final StarterProjects starters = new StarterProjects();
    private final CompilerRegistry registry = new CompilerRegistry();
    private final Timeline clock = new Timeline(new KeyFrame(Duration.millis(90), e -> tick()));
    private final Preferences settings = Preferences.userNodeForPackage(MainController.class);
    private StudioSettings options = StudioSettings.load(settings);
    private static final PseudoClass SUCCESS = PseudoClass.getPseudoClass("success");
    private static final PseudoClass FAILED = PseudoClass.getPseudoClass("failed");
    private ResourceBundle labels;
    private CompilerMetadata compiler;
    private boolean busy, bundledProject, projectTests;

    @FXML public void initialize() {

        layout = new WorkspaceLayout(settings, panels, execution);
        configureMenus();
        menuBar.setUseSystemMenuBar(System.getProperty("os.name").startsWith("Mac"));
        header.widthProperty().addListener(o -> updateHeader());
        var projectHint = new Tooltip();
        projectHint.textProperty().bind(projectName.textProperty());
        projectName.setTooltip(projectHint);
        start.sceneProperty().addListener((o, old, scene) -> StudioTheme.apply(scene, options.theme()));
        javafx.application.Platform.getPreferences().colorSchemeProperty().addListener((o, old, value) -> {
            if (options.theme() == StudioSettings.Theme.SYSTEM) StudioTheme.apply(start.getScene(), options.theme());
        });
        motion.tabs(tabs);
        tabs.widthProperty().addListener(o -> {
            if (analysis != null) analysis.updateDensity();
        });
        for (var card : List.of(lexer, prefix, lava, regex)) motion.lift(card);
        search = new EditorFind(findBar, query, matchCount, previous, following, hideFind);
        applyPreferences(options);
        hover.setVisible(false);
        hover.setManaged(false);
        hover.setMouseTransparent(true);
        hover.setWrapText(true);
        hover.getStyleClass().add("source-hint");
        editorPane.getChildren().addAll(current.document.view(), hover);
        setupDocument(current);
        sourceTabs.getTabs().add(current);
        updateSourceStrip();
        sourceTabs.getSelectionModel().selectedItemProperty().addListener((o, old, selected) -> {
            if (selected instanceof SourceDocument next && next != current) activate(next);
        });
        editorPane.addEventFilter(javafx.scene.input.KeyEvent.KEY_PRESSED, event -> {
            if (findBar.isVisible() && event.getCode() == javafx.scene.input.KeyCode.ESCAPE) {
                search.hide();
                event.consume();
            }
        });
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
        runtimeTables = new RuntimeTables(program, memory);
        outputEmpty.visibleProperty().bind(output.textProperty().isEmpty());
        copyOutput.disableProperty().bind(output.textProperty().isEmpty());
        copied.setOnFinished(e -> ((FontIcon) copyOutput.getGraphic()).setIconLiteral("far-copy"));
        execution.widthProperty().addListener(o -> updateOutputTitle());
        program.getSelectionModel().setSelectionMode(SelectionMode.MULTIPLE);
        program.getSelectionModel().selectedIndexProperty().addListener((o, old, index) -> {
            if (analysis == null || analysis.linking()) return;
            int row = current.mapping.line(index.intValue()) - 1;
            if (row < 0) return;
            current.editor.selectRange(row, 0, row, current.editor.getParagraph(row).length());
            current.editor.requestFollowCaret();
        });
        calcStage.getItems().setAll(CALC_STAGES);
        calcStage.getSelectionModel().selectFirst();
        calcStage.valueProperty().addListener((o, previous, next) -> {
            if (!switchingSource && next != null && "example:first-lexer".equals(activeProject)) {
                current.breakpoints.clear();
                clearResult();
                showStatus("ready");
            }
        });
        StudioSelect.configureLanguages(language);
        language.valueProperty().addListener((o, prev, code) -> {
            if (code == null) return;
            settings.put("language", code);
            options = StudioSettings.load(settings);
            localize(code);
        });
        String locale = settings.get("language", Locale.getDefault().getLanguage());
        language.setValue("es".equals(locale) ? "es" : "en");
        showStart(true);
    }

    private void setupDocument(SourceDocument file) {
        var document = file.document;
        var editor = file.editor;
        file.setOnCloseRequest(event -> {
            if (busy || playing() || !canDiscard(file)) event.consume();
        });
        file.setOnClosed(event -> {
            file.dispose();
            updateSourceStrip();
        });
        for (var area : List.of(editor, document.rules)) {
            area.setMouseOverTextDelay(java.time.Duration.ofMillis(300));
            area.addEventHandler(MouseOverTextEvent.MOUSE_OVER_TEXT_BEGIN, e -> {
                if (current != file || file.highlights == null) return;
                int index = document.offset(area) + e.getCharacterIndex();
                var point = e.getScreenPosition();
                showHint(file.highlights.hint(index), file.highlights.isError(index), point.getX(), point.getY());
            });
            area.addEventHandler(MouseOverTextEvent.MOUSE_OVER_TEXT_END, e -> hover.setVisible(false));
        }
        editor.setOnMouseClicked(e -> {
            if (current != file || analysis == null || file.highlights == null || !e.isStillSincePress()
                    || e.getButton() != javafx.scene.input.MouseButton.PRIMARY) return;
            var point = editor.sceneToLocal(e.getSceneX(), e.getSceneY());
            editor.hit(point.getX(), point.getY()).getCharacterIndex().ifPresent(index -> {
                int row = editor.offsetToPosition(index, org.fxmisc.richtext.model.TwoDimensional.Bias.Forward).getMajor();
                int offset = index - editor.getAbsolutePosition(row, 0);
                int col = editor.getParagraph(row).getText().codePointCount(0, offset);
                if (document.isSplit()) {
                    document.linkToken(file.highlights.tokenAt(document.offset(editor) + index), file.highlights);
                }
                analysis.selectSource(document.linesBefore(editor) + row + 1, col, file.mapping, program);
            });
        });
        document.rules.setOnMouseClicked(e -> {
            if (current != file || analysis == null || file.highlights == null || !e.isStillSincePress()
                    || e.getButton() != javafx.scene.input.MouseButton.PRIMARY) return;
            var point = document.rules.sceneToLocal(e.getSceneX(), e.getSceneY());
            document.rules.hit(point.getX(), point.getY()).getCharacterIndex().ifPresent(index -> {
                int row = document.rules.offsetToPosition(index, org.fxmisc.richtext.model.TwoDimensional.Bias.Forward).getMajor();
                selectRule(file, row);
            });
        });
        document.rules.setOnKeyReleased(e -> {
            switch (e.getCode()) {
                case UP, DOWN, PAGE_UP, PAGE_DOWN -> selectRule(file, document.rules.getCurrentParagraph());
                default -> { }
            }
        });
        document.active.addListener((o, old, area) -> {
            if (current != file) return;
            search.targetChanged(area);
            updatePosition();
        });
        for (var area : List.of(editor, document.rules)) {
            area.caretPositionProperty().addListener(o -> { if (current == file) updatePosition(); });
            area.textProperty().addListener((o, old, text) -> {
                if (current != file) return;
                file.breakpoints.clear();
                file.marker.invalidate();
                clearResult();
                if (area == document.rules) resetGutter();
                showStatus(compiler == null ? "welcome" : "ready");
            });
        }
    }

    private void selectRule(SourceDocument file, int row) {
        if (current != file || analysis == null || file.highlights == null) return;
        var document = file.document;
        var first = document.linkRule(row, file.highlights);
        analysis.selectRule(first);
        if (first != null) document.input.showParagraphInViewport(first.line() - 1 - document.linesBefore(document.input));
    }

    private void configureMenus() {
        menus = new StudioMenus(menuBar);
        Menu file = menus.add("fileMenu");
        menus.action(file, "project", "Shortcut+Shift+O", this::openProject);
        menus.action(file, "newSource", "Shortcut+N", this::newSource);
        menus.action(file, "open", "Shortcut+O", this::openSource);
        menus.action(file, "openIr", null, this::openQuartets);
        menus.action(file, "importFolder", null, this::importResults);
        file.getItems().add(new SeparatorMenuItem());
        menus.action(file, "saveNow", "Shortcut+S", this::saveCurrent);
        menus.action(file, "save", "Shortcut+Shift+S", this::saveSource);
        file.getItems().add(new SeparatorMenuItem());
        menus.action(file, "closeSource", "Shortcut+W", this::closeSource);
        menus.action(file, "closeProject", "Shortcut+Shift+W", this::closeProject);
        menus.action(file, "quit", "Shortcut+Q", () -> {
            if (canDiscard()) start.getScene().getWindow().hide();
        });

        Menu editMenu = menus.add("editMenu");
        undo = menus.action(editMenu, "undo", "Shortcut+Z", () -> current.document.active.get().undo());
        redo = menus.action(editMenu, "redo", "Shortcut+Shift+Z", () -> current.document.active.get().redo());
        bindHistory();
        editMenu.getItems().add(new SeparatorMenuItem());
        menus.action(editMenu, "cut", "Shortcut+X", () -> current.document.active.get().cut());
        menus.action(editMenu, "copy", "Shortcut+C", () -> {
            if (tabs.getScene().getFocusOwner() instanceof ReductionTable trace) trace.copySelection();
            else if (tabs.getScene().getFocusOwner() instanceof DiagnosticList list) list.copySelection();
            else if (tabs.getScene().getFocusOwner() instanceof CompilerLog log) log.copy();
            else current.document.active.get().copy();
        });
        menus.action(editMenu, "paste", "Shortcut+V", () -> current.document.active.get().paste());
        menus.action(editMenu, "selectAll", "Shortcut+A", () -> {
            if (tabs.getScene().getFocusOwner() instanceof ReductionTable trace) trace.getSelectionModel().selectAll();
            else if (tabs.getScene().getFocusOwner() instanceof DiagnosticList list) list.getSelectionModel().selectAll();
            else if (tabs.getScene().getFocusOwner() instanceof CompilerLog log) log.selectAll();
            else current.document.active.get().selectAll();
        });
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
            if (analyzing()) populateAnalysis();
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
        menus.action(runMenu, "toggleBreakpoint", "F9", () -> toggleBreakpoint(current.editor.getCurrentParagraph() + 1));
        menus.action(runMenu, "clearBreakpoints", null, () -> {
            current.breakpoints.clear();
            resetGutter();
            refresh();
        });

        Menu help = menus.add("helpMenu");
        menus.action(help, "exercise", "F1", this::showGuide);
        menus.action(help, "docs", null, () -> StudioHelp.gettingStarted(start.getScene().getWindow(), labels));
        menus.action(help, "about", null, () -> StudioHelp.about(start.getScene().getWindow(), labels));
    }

    @SuppressWarnings("deprecation") // JavaFX 25 exposes extended headers as a preview API.
    public void prepareWindow(javafx.stage.Stage stage) {
        stage.addEventFilter(javafx.scene.input.KeyEvent.KEY_PRESSED, event -> {
            if (event.getCode() == javafx.scene.input.KeyCode.TAB && event.isControlDown()
                    && workbench.isVisible() && sourceTabs.isVisible() && !sourceTabs.isDisabled()) {
                var selection = sourceTabs.getSelectionModel();
                int index = selection.getSelectedIndex() + (event.isShiftDown() ? -1 : 1);
                selection.select(Math.floorMod(index, sourceTabs.getTabs().size()));
                event.consume();
            }
        });
        stage.addEventHandler(javafx.stage.WindowEvent.WINDOW_HIDDEN, e -> layout.save());
        boolean nativeFrame = options.nativeFrame() || Boolean.getBoolean("quartet.nativeFrame");
        if (!nativeFrame) {
            stage.initStyle(javafx.stage.StageStyle.EXTENDED);
            javafx.scene.layout.HeaderBar.setPrefButtonHeight(stage, 52);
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
            var item = recentItem(path);
            item.setMnemonicParsing(false);
            item.setOnAction(e -> openRecent(path));
            recent.getItems().add(item);
            i++;
        }
        if (removed != null) while (i < 5) settings.remove("recent." + i++);
        recent.setManaged(!paths.isEmpty());
        recent.setVisible(!paths.isEmpty());
    }

    private MenuItem recentItem(String path) {
        String example = switch (path) {
            case "example:first-lexer" -> tr("lexerTitle") + " · Calc";
            case "example:regex" -> tr("regex");
            case "example:prefix" -> "Prefix";
            case "example:lava" -> "Lava";
            default -> null;
        };
        var folder = new File(path);
        String name = example != null ? example : folder.getName();
        var text = new VBox(2, new Label(name.isBlank() ? path : name));
        text.setMinWidth(0);
        if (example == null && folder.getParent() != null) {
            var parent = new Label(folder.getParent());
            parent.setTextOverrun(OverrunStyle.LEADING_ELLIPSIS);
            parent.getStyleClass().add("recent-path");
            text.getChildren().add(parent);
        }
        var icon = new FontIcon(example != null ? "fas-book-open" : "fas-folder-open");
        var row = new HBox(12, icon, text);
        row.setAlignment(Pos.CENTER_LEFT);
        row.getStyleClass().add("recent-project");
        if (example == null) Tooltip.install(row, new Tooltip(path));
        var item = new CustomMenuItem(row);
        item.setText(example != null ? example : path);
        return item;
    }

    private void rememberProject() {
        if (options.reopen() && activeProject != null) settings.put("recentProject", activeProject);
        else settings.remove("recentProject");
    }

    private void preview(StudioSettings next) {
        StudioTheme.apply(start.getScene(), next.theme());
        if (exerciseGuide != null) StudioTheme.apply(exerciseGuide.getDialogPane().getScene(), next.theme());
        motion.setReduced(next.reduced());
        applyEditorPreferences(next);
    }

    private void applyEditorPreferences(StudioSettings next) {
        displayNumbers = next.numbers();
        currentFont = next.font();
        for (var area : List.of(current.editor, current.document.rules)) {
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
                language.setValue(value.language());
                rememberProject();
            }
        } catch (IOException e) {
            pickerError("fileError", e.getMessage());
        } finally {
            applyPreferences(options);
            refresh();
        }
    }

    @FXML private void showGuide() {
        if (compiler == null) return;
        if (exerciseGuide != null) {
            exerciseGuide.getDialogPane().getScene().getWindow().requestFocus();
            return;
        }
        exerciseGuide = StudioHelp.exercise(start.getScene().getWindow(), labels, compiler.name(),
                compiler.guideFor(labels.getLocale()), bundledProject);
        exerciseGuide.setOnHidden(event -> exerciseGuide = null);
        exerciseGuide.show();
    }

    private void showFind() {
        var document = current.document;
        if (document.isSplit() && current.highlights != null) {
            document.linkToken(null, current.highlights);
            analysis.selectRule(null);
        }
        search.show(document.active.get());
    }

    private void closeProject() {
        if (busy || playing() || !canDiscard()) return;
        resetSources();
        clearResult();
        compiler = null;
        current.source = null;
        current.lastRun = null;
        projectTests = bundledProject = false;
        activeProject = null;
        rememberProject();
        current.saved = "";
        current.document.load("", false);
        search.hide();
        showStart(true);
        back.setManaged(false);
        back.setVisible(false);
        showStatus("welcome");
    }

    @FXML private void copyOutput() {
        var content = new javafx.scene.input.ClipboardContent();
        content.putString(output.getText());
        if (javafx.scene.input.Clipboard.getSystemClipboard().setContent(content)) {
            ((FontIcon) copyOutput.getGraphic()).setIconLiteral("fas-check");
            copied.playFromStart();
        }
    }

    @FXML private void showErrors() {
        tabs.getTabs().stream().filter(t -> "errors".equals(t.getId())).findFirst()
                .ifPresent(t -> tabs.getSelectionModel().select(t));
    }

    private void updatePosition() {
        var area = current.document.active.get();
        int row = area.getCurrentParagraph();
        int offset = area.getCaretColumn();
        String line = area.getParagraph(row).getText();
        position.setText(tr("ln") + " " + (current.document.linesBefore(area) + row + 1) + "   " + tr("col") + " "
                + line.codePointCount(0, Math.min(offset, line.length())));
    }

    private String tr(String key) { return labels.getString(key); }

    private void updateOutputTitle() {
        outputTitle.setText(tr(execution.getWidth() < 232 ? "outputShort" : "outputTitle"));
    }

    private static void example(Button button, String icon, String name, String description, String code) {
        var symbol = new StackPane(new FontIcon(icon));
        symbol.getStyleClass().add("example-icon");
        var title = new Label(name);
        title.getStyleClass().add("example-title");
        var gap = new Region();
        HBox.setHgrow(gap, Priority.ALWAYS);
        var snippet = new Label(code);
        snippet.getStyleClass().add("snippet");
        var heading = new HBox(8, title, gap, snippet);
        heading.setAlignment(Pos.CENTER_LEFT);
        var detail = new Label(description);
        detail.getStyleClass().add("example-description");
        detail.setWrapText(true);
        var text = new VBox(4, heading, detail);
        text.setAlignment(Pos.CENTER_LEFT);
        HBox.setHgrow(text, Priority.ALWAYS);
        var row = new HBox(12, symbol, text);
        row.setAlignment(Pos.CENTER_LEFT);
        row.setMouseTransparent(true);
        button.setGraphic(row);
        button.setAccessibleText(name + " · " + description);
    }

    private void localize(String code) {
        if (exerciseGuide != null) exerciseGuide.close();
        labels = ResourceBundle.getBundle("vgh.quartet.studio.ui.Messages", Locale.forLanguageTag(code),
                ResourceBundle.Control.getNoFallbackControl(ResourceBundle.Control.FORMAT_PROPERTIES));
        menus.localize(labels);
        for (var tab : sourceTabs.getTabs()) ((SourceDocument) tab).updateTitle(labels);
        current.document.localize(labels);
        calcStage.setAccessibleText(tr("calcStage"));
        calcStage.setBadges(stage -> Integer.toString(CALC_STAGES.indexOf(stage) + 1),
                stage -> tr("stage." + stage));
        for (var node : List.of(compile, run, pause, step, sourceStep, restart, memoryTitle, chooseTitle,
                startHint, browse, openIr, back, scan))
            node.setText(tr(node.getId()));
        search.localize(labels);
        iconHint(preferences, "preferences");
        iconHint(guide, "exercise");
        iconHint(previous, "prevMatch");
        previous.getTooltip().setText(tr("prevMatch") + "  ·  ⇧↵");
        iconHint(following, "nextMatch");
        following.getTooltip().setText(tr("nextMatch") + "  ·  ↵");
        iconHint(hideFind, "close");
        updateRecents(null, null);
        resetGutter();
        updatePosition();
        example(lexer, "fas-highlighter", tr("lexerTitle"), tr("lexerDescription"), "score2 = score + 1");
        example(prefix, "fas-sitemap", "Prefix", tr("prefixDescription"), "+ 3 * 4 5");
        example(lava, "fas-code", "Lava", tr("lavaDescription"), "while (x < 3) { … }");
        example(regex, "fas-flask", tr("regex"), tr("regexDescription"), "NUMBER = [0-9]+");
        regex.setTooltip(new Tooltip(tr("regexHint")));
        importStart.setText(tr("importFolder"));
        browse.setTooltip(new Tooltip(tr("trust")));
        language.setAccessibleText(tr("language"));
        runtimeTables.localize(labels);
        updateOutputTitle();
        output.setAccessibleText(tr("outputTitle"));
        outputEmpty.setText(tr("noOutput"));
        iconHint(copyOutput, "copyOutput");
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

    private void inspectProject(boolean showLast) {
        inspectProject(showLast, null);
    }

    private void inspectProject(boolean showLast, ProjectInspector.Location target) {
        if (compiler == null || isQuartets()) return;
        hover.setVisible(false);
        try {
            new ProjectInspector(labels, motion).show(start.getScene().getWindow(), compiler, bundledProject, current.lastRun, showLast, target);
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

    private void updateHeader() {
        // Reserve space for the execution controls, window buttons and a draggable gap.
        // Keep the menu stable when running a compiler adds/removes the debugger buttons.
        double width = header.getWidth();
        boolean compact = workbench.isVisible() && width < 1240;
        menus.compact(compact);
        double reserved = compact || menuBar.isUseSystemMenuBar() ? 800 : 1072;
        projectName.setMaxWidth(Math.clamp(width - reserved, 160, 344));
    }

    private void showStart(boolean choosing) {
        boolean returning = choosing && (workbench.isVisible() || back.isVisible());
        if (choosing == workbench.isVisible()) motion.reveal(choosing ? start : workbench);
        HBox slot = choosing ? languageSlot : footerLanguage;
        if (language.getParent() != slot) {
            ((HBox) language.getParent()).getChildren().remove(language);
            slot.getChildren().add(language);
        }
        for (var node : List.of(workbench, projectSlot, workspaceActions)) {
            node.setVisible(!choosing);
            node.setManaged(!choosing);
        }
        startActions.setVisible(choosing);
        startActions.setManaged(choosing);
        updateHeader();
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
        if (!bundled && !StudioDialog.trust(start.getScene().getWindow(), labels,
                next.getAbsoluteEntryPoint().toString())) return;
        if (!canDiscard()) return;
        Path folder = next.rootDir().toPath();
        Path sample = folder.resolve("example." + next.extensions().getFirst());
        try {
            // Read before changing the active project. A failed open leaves the old editor intact.
            boolean example = Files.isRegularFile(sample) && !Files.isSymbolicLink(sample);
            String input = example ? Files.readString(sample) : "";
            if (exerciseGuide != null) exerciseGuide.close();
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
            ProjectFiles.startIn(chooser, sourceDirectory(current.source));
        }
        if (!standalone && compiler != null) {
            var files = chooser.showOpenMultipleDialog(start.getScene().getWindow());
            if (files != null) for (File file : files) openSource(file.toPath());
            return;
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

    private File sourceDirectory(Path path) {
        if (path != null && (!bundledProject || !path.getParent().equals(compiler.rootDir().toPath())))
            return path.getParent().toFile();
        if (compiler == null) return null;
        if (!bundledProject) return compiler.rootDir();
        // Never offer to save a student's work in the temporary example directory.
        File examples = new File("compilers", compiler.language().toLowerCase(Locale.ROOT));
        return examples.isDirectory() ? examples : new File(System.getProperty("user.home"));
    }

    private void pickerError(String key, String reason) {
        StudioDialog.error(start.getScene().getWindow(), labels, key, reason);
    }

    private void bindHistory() {
        var document = current.document;
        var editor = current.editor;
        undo.disableProperty().bind(javafx.beans.binding.Bindings.createBooleanBinding(
                () -> !document.active.get().isUndoAvailable() || !editor.isEditable(), document.active,
                editor.undoAvailableProperty(), document.rules.undoAvailableProperty(), editor.editableProperty()));
        redo.disableProperty().bind(javafx.beans.binding.Bindings.createBooleanBinding(
                () -> !document.active.get().isRedoAvailable() || !editor.isEditable(), document.active,
                editor.redoAvailableProperty(), document.rules.redoAvailableProperty(), editor.editableProperty()));
    }

    private void updateSourceStrip() {
        boolean multiple = sourceTabs.getTabs().size() > 1;
        sourceTabs.setManaged(multiple);
        sourceTabs.setVisible(multiple);
        singleSource.setManaged(!multiple);
        singleSource.setVisible(!multiple);
    }

    private void resetSources() {
        for (var tab : List.copyOf(sourceTabs.getTabs())) {
            if (tab != current) {
                sourceTabs.getTabs().remove(tab);
                ((SourceDocument) tab).dispose();
            }
        }
        current.breakpoints.clear();
        current.untitledNumber = untitledCount = 0;
        updateSourceStrip();
    }

    private String blankSource() {
        // Keep both editable regions visible on a new regex worksheet.
        return "example:regex".equals(activeProject) ? "---\n" : "";
    }

    private void newSource() {
        addSource(null, blankSource());
    }

    private SourceDocument findOpen(Path path) {
        for (var tab : sourceTabs.getTabs()) {
            if (tab instanceof SourceDocument file && file.matches(path)) return file;
        }
        return null;
    }

    private void openSource(Path path) {
        if (busy || playing() || compiler == null) return;
        path = path.toAbsolutePath().normalize();
        var open = findOpen(path);
        if (open != null) {
            sourceTabs.getSelectionModel().select(open);
            return;
        }
        try {
            addSource(path, Files.readString(path));
        } catch (IOException e) { pickerError("fileError", e.getMessage()); }
    }

    private void addSource(Path path, String input) {
        var file = new SourceDocument();
        file.source = path;
        if (path == null) file.untitledNumber = ++untitledCount;
        file.stage = calcStage.getValue();
        file.message = "ready";
        file.document.load(input, "example:regex".equals(activeProject) && !file.isQuartets());
        file.saved = file.document.text();
        setupDocument(file);
        file.updateTitle(labels);
        sourceTabs.getTabs().add(file);
        updateSourceStrip();
        sourceTabs.getSelectionModel().select(file);
        if (file.isQuartets()) compile();
    }

    private void activate(SourceDocument next) {
        var selected = tabs.getSelectionModel().getSelectedItem();
        current.selectedAnalysis = selected == null ? null : selected.getId();
        current.stage = calcStage.getValue();
        current.output = output.getText();
        current.memory = List.copyOf(memory.getItems());
        search.hide();
        hover.setVisible(false);
        analysis = null;
        current = next;
        editorPane.getChildren().set(0, next.document.view());
        next.document.localize(labels);
        bindHistory();
        switchingSource = true;
        try {
            calcStage.setValue(next.stage);
        } finally { switchingSource = false; }
        applyEditorPreferences(options);
        output.setText(next.output);
        memory.getItems().setAll(next.memory);
        program.getSelectionModel().clearSelection();
        program.getItems().clear();
        if (next.result != null)
            runtimeTables.showProgram(next.result.quads());
        populateAnalysis();
        int instruction = next.stoppedAt >= 0 ? next.stoppedAt : next.last;
        runtimeTables.mark(instruction);
        if (instruction >= 0) program.scrollTo(instruction);
        tabs.getTabs().stream().filter(tab -> tab.getId().equals(next.selectedAnalysis))
                .findFirst().ifPresent(tabs.getSelectionModel()::select);
        refresh();
        updatePosition();
        next.document.active.get().requestFocus();
    }

    private void closeSource() {
        if (busy || playing()) return;
        if (sourceTabs.getTabs().size() == 1) {
            if (compiler == null) closeProject();
            else if (canDiscard(current)) setSource(null, blankSource());
            return;
        }
        var closing = current;
        if (!canDiscard(closing)) return;
        sourceTabs.getTabs().remove(closing);
        closing.dispose();
        updateSourceStrip();
    }

    public boolean canDiscard() {
        // Keep every tab intact until the last prompt is accepted.
        for (var tab : List.copyOf(sourceTabs.getTabs()))
            if (!canDiscard((SourceDocument) tab)) return false;
        return true;
    }

    private boolean canDiscard(SourceDocument file) {
        if (!file.dirty()) return true;
        String path = needsSaveAs(file) ? file.getText() : file.source.toString();
        return switch (StudioDialog.unsaved(start.getScene().getWindow(), labels, path)) {
            case SAVE -> {
                saveCurrent(file);
                yield !file.dirty();
            }
            case DISCARD -> true;
            case CANCEL -> false;
        };
    }

    private void saveCurrent() { saveCurrent(current); }

    private boolean needsSaveAs(SourceDocument file) {
        return file.source == null || bundledProject && file.source.startsWith(compiler.rootDir().toPath());
    }

    private void saveCurrent(SourceDocument file) {
        if (needsSaveAs(file))
            saveSource(file);
        else writeSource(file, file.source);
    }

    private void saveSource() { saveSource(current); }

    private void saveSource(SourceDocument file) {
        var chooser = ProjectFiles.source(labels, compiler, file.isQuartets());
        chooser.setTitle(tr("save"));
        ProjectFiles.startIn(chooser, sourceDirectory(file.source));
        if (file.source != null) chooser.setInitialFileName(file.source.getFileName().toString());
        else if (compiler != null) chooser.setInitialFileName("example." + compiler.extensions().getFirst());
        File target = chooser.showSaveDialog(start.getScene().getWindow());
        if (target != null) writeSource(file, target.toPath());
    }

    private void writeSource(SourceDocument file, Path path) {
        var open = findOpen(path);
        if (open != null && open != file) {
            pickerError("alreadyOpen", path.toString());
            return;
        }
        try {
            boolean oldMode = file.isQuartets();
            String text = file.document.text();
            file.source = Files.writeString(path, text);
            file.saved = text;
            if (oldMode != file.isQuartets()) {
                if (file == current) clearResult();
                else file.clearAnalysis();
                file.lastRun = null;
                file.message = "ready";
                file.detail = "";
                file.failed = false;
            }
            file.updateTitle(labels);
            refresh();
        } catch (IOException e) { pickerError("fileError", e.getMessage()); }
    }

    private void setSource(Path path, String input) {
        resetSources();
        clearResult();
        current.lastRun = null;
        search.hide();
        current.source = path;
        current.document.load(input, "example:regex".equals(activeProject) && !isQuartets());
        current.document.localize(labels);
        resetGutter();
        current.saved = current.document.text();
        resumeWorkspace();
        if (isQuartets()) compile();
        else showStatus(compiler == null ? "welcome" : "ready");
        current.editor.requestFocus();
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
            current.lastRun = null;
            display(imported);
        } catch (IOException | RuntimeException e) { pickerError("importError", e.getMessage()); }
    }

    private boolean isQuartets() { return current.isQuartets(); }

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
        var dialog = new ProjectTestDialog(start.getScene().getWindow(), selected.name(), labels, motion);
        dialog.setOnHidden(e -> {
            task.cancel();
            busy = false;
            refresh();
        });
        task.setOnSucceeded(e -> dialog.results(task.getValue()));
        task.setOnFailed(e -> dialog.failed(task.getException()));
        dialog.show();
        Thread.startVirtualThread(task);
    }

    @FXML private void compile() { analyze(false); }
    @FXML private void scan() { analyze(true); }

    private void analyze(boolean lexerOnly) {
        if (busy) return;
        clearResult();
        if (isQuartets()) {
            display(ResultLoader.fromQuartets(current.document.text()));
            return;
        }
        if (compiler == null) return;
        busy = true;
        String activity = switch (activeProject == null ? "" : activeProject) {
            case "example:regex" -> "testingRules";
            case "example:first-lexer" -> "lexer".equals(calcStage.getValue()) ? "scanning" : "busy";
            default -> lexerOnly ? "scanning" : "busy";
        };
        showStatus(activity);
        populateAnalysis();
        var selected = compiler;
        String text = current.document.text();
        List<String> arguments = "example:first-lexer".equals(activeProject)
                ? List.of("--stage", calcStage.getValue()) : List.of();
        var engine = options.engine();
        // Resolve files once on the compiler thread, never while rendering or hovering over a log.
        record AnalysisResult(RunResult result, Map<Path, Path> targets) {}
        Task<AnalysisResult> task = new Task<>() {
            @Override protected AnalysisResult call() throws IOException {
                var result = engine.run(selected, text, lexerOnly, arguments);
                return new AnalysisResult(result, CompilerLog.hasTrace(result.rawOutput())
                        ? ProjectInspector.linkTargets(selected) : Map.of());
            }
        };
        task.setOnSucceeded(e -> {
            busy = false;
            current.lastRun = engine.invocation();
            current.traceTargets = task.getValue().targets();
            try { display(task.getValue().result()); }
            catch (RuntimeException ex) {
                current.clearAnalysis();
                current.compilerFailure = new DiagnosticList.Failure("invalidOutput",
                        Objects.toString(ex.getMessage(), ""), options.timeout());
                populateAnalysis();
                error("failed", "");
            }
        });
        task.setOnFailed(e -> {
            busy = false;
            current.lastRun = engine.invocation();
            var cause = task.getException();
            String key = cause instanceof RunEngine.CompileTimeout ? "timeout"
                    : cause instanceof RunEngine.LaunchFailure ? "launchFailed" : "invalidOutput";
            String reason = cause instanceof RunEngine.CompileTimeout ? "" : Objects.toString(cause.getMessage(), "");
            current.compilerFailure = new DiagnosticList.Failure(key, reason, options.timeout());
            populateAnalysis();
            error("failed", "");
        });
        Thread.startVirtualThread(task);
    }

    private void clearResult() {
        clock.stop();
        boolean hadResult = current.result != null || current.compilerFailure != null;
        current.clearAnalysis();
        runtimeTables.mark(-1);
        hover.setVisible(false);
        output.clear();
        memory.getItems().clear();
        if (hadResult) {
            resetGutter();
            program.getItems().clear();
            populateAnalysis();
        }
    }

    private boolean analyzing() {
        return busy && switch (current.message) {
            case "busy", "scanning", "testingRules" -> true;
            default -> false;
        };
    }

    private void populateAnalysis() {
        analysis = new AnalysisTabs(tabs, labels, this::showDiagnostic, this::showToken);
        // Imported reports have no verified connection to this compiler's files.
        var log = current.result == null || current.result.rawOutput().isBlank() ? null
                : new CompilerLog(current.result.rawOutput(), labels, current.traceTargets,
                        target -> inspectProject(false, target));
        var activity = analyzing() ? motion.analysisActivity(current.getText()) : null;
        analysis.populate(current.result, program, current.compilerFailure, log, activity);
    }

    private void display(RunResult next) {
        current.result = next;
        if (next.sourceCode() != null && next.sourceCode().equals(current.document.text())) {
            current.mapping = DebugMap.of(next);
            if (current.mapping.mapped()) current.breakpoints.removeIf(line -> !current.mapping.executable(line));
            current.highlights = new SourceHighlights(next, compiler);
            current.document.highlight(current.highlights, next);
            resetGutter();
        }
        runtimeTables.showProgram(next.quads());
        populateAnalysis();
        if (next.hasErrors()) error("failed", "");
        else if (!next.quads().isEmpty()) restart();
        else showStatus("partial");
    }

    @FXML private void restart() {
        clock.stop();
        current.ctx = null;
        current.steps = 0;
        current.last = current.stoppedAt = -1;
        current.fault = false;
        output.clear();
        memory.getItems().clear();
        runtimeTables.mark(-1);
        program.scrollTo(0);
        current.marker.clear();
        try {
            current.ctx = new ExecutionContext(current.result.quads());
            current.ctx.setOut(output::appendText);
            showStatus("compiled");
        } catch (RuntimeException e) { executionError(e); }
    }

    @FXML private void run() { clock.play(); showStatus("running"); }
    @FXML private void pause() { clock.stop(); showStatus("paused"); }

    private void toggleBreakpoint(int line) {
        if (!current.mapping.executable(line)) return;
        if (!current.breakpoints.add(line)) current.breakpoints.remove(line);
        current.editor.recreateParagraphGraphic(line - 1);
        refresh();
    }

    private void tick() {
        if (current.ctx == null || !current.ctx.hasNext()) { clock.stop(); return; }
        int pc = current.ctx.getPc();
        if (current.stoppedAt != pc && current.mapping.entersLine(current.last, pc) && current.breakpoints.contains(current.mapping.line(pc))) {
            clock.stop();
            current.stoppedAt = pc;
            markInstruction(pc, current.mapping.line(pc));
            showStatus("breakpoint");
        } else step();
    }

    private void markInstruction(int pc, int sourceLine) {
        runtimeTables.mark(pc);
        if (options.follow() && program.getItems().size() * program.getFixedCellSize() > program.getHeight() - 28)
            program.scrollTo(Math.max(0, pc - 3));
        current.marker.show(sourceLine, options.follow());
    }

    @FXML private void step() { advance(false); }
    @FXML private void sourceStep() { advance(true); }

    private void advance(boolean bySource) {
        if (current.ctx == null || !current.ctx.hasNext() || current.fault || current.steps >= options.limit()) return;
        try {
            current.stoppedAt = -1;
            int group = current.mapping.group(current.ctx.getPc());
            int sourceLine = current.mapping.line(current.ctx.getPc());
            var before = new HashMap<>(current.ctx.getMemory());
            do {
                int pc = current.ctx.getPc();
                current.ctx.step();
                current.last = pc;
                current.steps++;
            } while (bySource && current.ctx.hasNext() && current.steps < options.limit()
                    && current.mapping.sameStep(group, current.last, current.ctx.getPc())
                    && !(current.mapping.entersLine(current.last, current.ctx.getPc()) && current.breakpoints.contains(current.mapping.line(current.ctx.getPc()))));
            // An implicit loop back-edge can be the last quartet of a source step.
            markInstruction(current.last, bySource ? sourceLine : current.mapping.line(current.last));
            memory.getItems().setAll(RuntimeTables.MemoryEntry.snapshot(before, current.ctx.getMemory()));
            if (!current.ctx.hasNext() || current.steps >= options.limit()) {
                clock.stop();
                showStatus(current.ctx.hasNext() ? "limit" : "finished");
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
        resetGutter(current.editor);
        resetGutter(current.document.rules);
    }

    private void resetGutter(CodeArea area) {
        var file = current;
        int offset = file.document.linesBefore(area);
        area.setParagraphGraphicFactory(row -> {
            int line = offset + row + 1;
            String hint = file.highlights == null ? null : file.highlights.gutter(line);
            boolean executable = area == file.editor && file.mapping.executable(line);
            var gutter = new SourceGutter(area, row, offset, currentFont, displayNumbers);
            if (area == file.editor && file.marker.marks(row)) gutter.markExecution();
            if (hint != null) {
                gutter.markError(hint);
                gutter.setOnMouseEntered(e -> showHint(hint, true, e.getScreenX(), e.getScreenY()));
                gutter.setOnMouseExited(e -> hover.setVisible(false));
            } else if (executable) {
                gutter.enableBreakpoint(file.breakpoints.contains(line));
                String action = tr("toggleBreakpoint") + "  ·  F9";
                gutter.setAccessibleText(file.breakpoints.contains(line)
                        ? tr("breakpoint").replace("{line}", Integer.toString(line)) : action);
                Tooltip.install(gutter, new Tooltip(action));
            }
            if (hint != null || executable) {
                gutter.setOnMouseClicked(e -> {
                    if (e.getButton() != javafx.scene.input.MouseButton.PRIMARY) return;
                    hover.setVisible(false);
                    if (hint != null) analysis.selectDiagnostic(line);
                    else toggleBreakpoint(line);
                    e.consume();
                });
            }
            return gutter;
        });
    }

    private void showDiagnostic(RunResult.ErrorRecord error) {
        if (current.highlights == null) return;
        IndexRange range = current.highlights.range(error);
        if (range == null) return;
        current.document.select(range.getStart(), range.getEnd());
    }

    private void showToken(RunResult.TokenRecord token) {
        if (current.result == null || current.result.sourceCode() == null) return;
        if (token == null) {
            current.editor.deselect();
            return;
        }
        int row = token.line() - 1 - current.document.linesBefore(current.editor);
        if (row < 0 || row >= current.editor.getParagraphs().size()) {
            current.editor.deselect();
            return;
        }
        IndexRange range = tokenRange(current.editor.getParagraph(row).getText(), token);
        if (range == null) {
            current.editor.deselect();
            return;
        }
        if (current.document.isSplit() && current.highlights != null) {
            current.document.active.set(current.editor);
            current.document.linkToken(token, current.highlights);
        }
        current.editor.selectRange(row, range.getStart(), row, range.getEnd());
        current.editor.requestFollowCaret();
    }

    static IndexRange tokenRange(String text, RunResult.TokenRecord token) {
        // PLY counts Unicode code points. RichTextFX indexes UTF-16 code units.
        int start = token.col_start(), end = token.col_end();
        if (start < 0 || end <= start || end > text.codePointCount(0, text.length())) return null;
        return new IndexRange(text.offsetByCodePoints(0, start), text.offsetByCodePoints(0, end));
    }

    private void executionError(RuntimeException e) {
        current.fault = true;
        current.executionFault = e instanceof ExecutionFault f ? f : null;
        String position = current.ctx == null ? "" : "#" + (current.ctx.getPc() + 1);
        error("runtime", current.executionFault == null ? position + " " + e.getMessage() : position);
    }

    private static FontIcon statusIcon(String glyph, String style) {
        var icon = new FontIcon(glyph);
        icon.getStyleClass().add(style);
        return icon;
    }

    private void showStatus(String key) {
        current.message = key;
        current.detail = "";
        current.failed = false;
        refresh();
    }

    private void error(String key, String reason) {
        current.message = key;
        current.detail = reason == null || reason.isBlank() ? "" : " · " + reason;
        current.failed = true;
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
        if (!hasGuide && exerciseGuide != null) exerciseGuide.close();
        guide.setVisible(hasGuide);
        guide.setManaged(hasGuide);
        dialect.setText(isQuartets() ? tr("ir") : compiler == null ? "" : compiler.language());
        int errors = current.compilerFailure != null ? 1 : current.result == null ? 0 : current.result.errors().size();
        diagnostics.setVisible((current.result != null || current.compilerFailure != null) && workbench.isVisible());
        diagnostics.setManaged(diagnostics.isVisible());
        diagnostics.setText(errors + " " + tr(errors == 1 ? "errorOne" : "errorMany"));
        diagnostics.pseudoClassStateChanged(FAILED, errors > 0);
        diagnostics.setDisable(errors == 0);
        ((FontIcon) diagnostics.getGraphic()).setIconLiteral(
                errors == 0 ? "fas-check-circle" : "fas-exclamation-circle");
        boolean canScan = compiler != null && compiler.supportsLexer() && !isQuartets();
        scan.setVisible(canScan);
        scan.setManaged(canScan);
        boolean executable = isQuartets() || current.result != null && !current.result.quads().isEmpty();
        boolean showRuntime = executable && runtimePanel.isSelected();
        runtimePanel.setDisable(!executable || !workbench.isVisible());
        layout.showRuntime(showRuntime);
        sourceStep.setText(tr(current.mapping.hasStatements() ? "sourceStep" : "lineStep"));
        for (var node : List.of(run, pause, step, sourceStep, restart, executionDivider)) {
            boolean show = executable && (node != sourceStep || current.mapping.mapped() && !isQuartets());
            node.setVisible(show);
            node.setManaged(show);
        }
        current.updateTitle(labels);
        filename.setText(current.getText());
        boolean dirty = current.dirty();
        modified.setVisible(dirty);
        modified.setManaged(dirty);
        filename.setAccessibleText(filename.getText() + (dirty ? " · " + tr("modified") : ""));
        String explanation = "runtime".equals(current.message) && current.executionFault != null
                ? " · " + current.executionFault.describe(labels.getLocale()) : "";
        String summary = tr(current.message);
        if ("limit".equals(current.message)) summary = summary.replace("{limit}", Integer.toString(options.limit()));
        if ("breakpoint".equals(current.message)) summary = summary.replace("{line}", Integer.toString(current.mapping.line(current.stoppedAt)));
        status.setText(start.isVisible() ? "Quartet Studio " + QuartetStudioApp.VERSION : summary + current.detail + explanation);
        if (status.getTooltip() == null) {
            var tip = new Tooltip();
            tip.setWrapText(true);
            tip.setMaxWidth(480);
            status.setTooltip(tip);
        }
        status.getTooltip().setText(errors > 0 && analysis != null && workbench.isVisible()
                ? analysis.firstDiagnostic() : status.getText());
        boolean success = "compiled".equals(current.message) || "partial".equals(current.message) || "finished".equals(current.message);
        boolean failed = current.failed;
        status.pseudoClassStateChanged(FAILED, failed);
        status.pseudoClassStateChanged(SUCCESS, success);
        var icon = failed ? failureIcon : success ? successIcon : switch (current.message) {
            case "running" -> runningIcon;
            case "paused" -> pauseIcon;
            case "limit" -> limitIcon;
            case "breakpoint" -> breakpointIcon;
            case "busy", "scanning", "testingRules" -> busyIcon;
            default -> null;
        };
        status.setGraphic(workbench.isVisible() ? icon : null);
        counter.setText(current.ctx == null ? "" : tr("steps") + "  " + current.steps +
                (current.ctx.hasNext() ? "     " + tr("next") + "  " + (current.ctx.getPc() + 1) : ""));
        boolean locked = busy || playing();
        current.editor.setEditable(!locked && workbench.isVisible());
        current.document.rules.setEditable(current.editor.isEditable());
        boolean active = workbench.isVisible();
        menus.enable(!locked, "project", "openIr", "importFolder");
        sourceTabs.setDisable(locked);
        menus.enable(!locked && active && compiler != null, "newSource");
        menus.enable(!locked && active, "closeSource", "open", "save", "saveNow", "cut", "paste");
        menus.enable(!locked && (active || back.isVisible()), "closeProject");
        menus.enable(!locked && hasProject, "inspect");
        menus.enable(!locked && hasProject && current.lastRun != null, "lastRun");
        menus.enable(!locked && hasProject && projectTests, "tests");
        menus.enable(hasGuide, "exercise");
        menus.enable(active, "resetLayout", "copy", "selectAll", "find");
        preferences.setDisable(locked);
        menus.enable(!locked, "preferences");
        runMenu.setDisable(!active);
        projectName.setDisable(locked);
        scan.setDisable(!active || locked || !canScan);
        compile.setDisable(!active || locked || (compiler == null && !isQuartets()));
        boolean ready = active && !locked && current.ctx != null && current.ctx.hasNext() && !current.fault && current.steps < options.limit();
        run.setDisable(!ready);
        step.setDisable(!ready);
        sourceStep.setDisable(!ready || !sourceStep.isVisible());
        menus.enable(active && current.mapping.mapped(), "toggleBreakpoint");
        menus.enable(active && !current.breakpoints.isEmpty(), "clearBreakpoints");
        pause.setDisable(!playing());
        restart.setDisable(!active || current.ctx == null);
    }
}
