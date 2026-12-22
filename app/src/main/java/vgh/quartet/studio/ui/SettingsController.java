package vgh.quartet.studio.ui;

import javafx.css.PseudoClass;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.HBox;
import javafx.stage.FileChooser;
import javafx.stage.Modality;
import javafx.stage.Stage;
import javafx.stage.Window;
import org.kordamp.ikonli.javafx.FontIcon;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ResourceBundle;
import java.util.function.Consumer;

public final class SettingsController {
    private static final PseudoClass FAILED = PseudoClass.getPseudoClass("failed");

    @FXML private StudioSelect<StudioSettings.Theme> theme;
    @FXML private StudioSelect<String> locale;
    @FXML private CheckBox reduced, nativeFrame, reopen, numbers, wrap, follow;
    @FXML private Spinner<Integer> font, tab, timeout, delay, limit;
    @FXML private HBox preview;
    @FXML private Label sampleNumbers, sampleCode, validation;
    @FXML private Tab compilerTab;
    @FXML private TextField python;
    @FXML private TabPane preferencesTabs;
    @FXML private Button saveOptions;
    @FXML private ResourceBundle resources;
    private final Tooltip pythonError = new Tooltip();
    private final Stage window = new Stage();
    private Consumer<StudioSettings> previewChanges;
    private StudioSettings accepted;
    private boolean updating;

    static StudioSettings open(Window owner, ResourceBundle labels, StudioSettings initial,
                               Consumer<StudioSettings> preview, StudioMotion motion) throws IOException {
        var loader = new FXMLLoader(SettingsController.class.getResource("SettingsView.fxml"), labels);
        var scene = new Scene(loader.load());
        SettingsController form = loader.getController();
        form.previewChanges = preview;
        form.window.initOwner(owner);
        form.window.initModality(Modality.WINDOW_MODAL);
        form.window.setTitle(labels.getString("preferences"));
        form.window.setResizable(false);
        form.window.setScene(scene);
        StudioTheme.inherit(scene, owner);
        if (owner instanceof Stage parent) form.window.getIcons().setAll(parent.getIcons());
        form.load(initial);
        motion.tabs(form.preferencesTabs);
        motion.reveal(scene.getRoot());
        form.window.showAndWait();
        return form.accepted;
    }

    @FXML private void initialize() {
        theme.getItems().setAll(StudioSettings.Theme.values());
        theme.setButtonCell(themeCell());
        theme.setCellFactory(view -> themeCell());
        StudioSelect.configureLanguages(locale);
        spinner(font, 11, 28, 1);
        spinner(tab, 1, 8, 1);
        spinner(timeout, 1, 300, 1);
        spinner(delay, 20, 2000, 10);
        spinner(limit, 1, 1000000, 1000);
        for (var toggle : new CheckBox[]{reduced, nativeFrame, reopen, numbers, wrap, follow}) {
            var label = (Label) toggle.getParent().getChildrenUnmodifiable().getFirst();
            label.setLabelFor(toggle);
            toggle.setAccessibleText(label.getText());
            label.setOnMouseClicked(e -> {
                if (e.isStillSincePress() && e.getButton() == javafx.scene.input.MouseButton.PRIMARY) toggle.fire();
            });
        }
        for (var control : new CheckBox[]{reduced, numbers, wrap})
            control.selectedProperty().addListener((o, old, value) -> updatePreview());
        theme.valueProperty().addListener((o, old, value) -> updatePreview());
        pythonError.setText(validation.getText());
        python.textProperty().addListener((o, old, value) -> validatePython());
    }

    private ListCell<StudioSettings.Theme> themeCell() {
        return new ListCell<>() {
            private final FontIcon icon = new FontIcon();

            @Override protected void updateItem(StudioSettings.Theme value, boolean empty) {
                super.updateItem(value, empty);
                if (empty || value == null) {
                    setText(null);
                    setGraphic(null);
                    return;
                }
                setText(resources.getString(value.name().toLowerCase(java.util.Locale.ROOT)));
                icon.setIconLiteral(switch (value) {
                    case SYSTEM -> "fas-desktop";
                    case LIGHT -> "fas-sun";
                    case DARK -> "fas-moon";
                });
                setGraphic(icon);
            }
        };
    }

    private void spinner(Spinner<Integer> control, int min, int max, int step) {
        var values = new SpinnerValueFactory.IntegerSpinnerValueFactory(min, max, min, step);
        values.setConverter(new javafx.util.converter.IntegerStringConverter() {
            @Override public Integer fromString(String text) {
                try { return Math.clamp(Integer.parseInt(text.trim()), min, max); }
                catch (NumberFormatException ex) { return values.getValue(); }
            }
        });
        control.setValueFactory(values);
        control.setEditable(true);
        control.getStyleClass().add(Spinner.STYLE_CLASS_SPLIT_ARROWS_HORIZONTAL);
        control.valueProperty().addListener((o, old, value) -> updatePreview());
    }

    private void load(StudioSettings s) {
        updating = true;
        theme.setValue(s.theme());
        locale.setValue(s.language());
        reduced.setSelected(s.reduced());
        nativeFrame.setSelected(s.nativeFrame());
        reopen.setSelected(s.reopen());
        font.getValueFactory().setValue(s.font());
        tab.getValueFactory().setValue(s.tab());
        numbers.setSelected(s.numbers());
        wrap.setSelected(s.wrap());
        python.setText(s.python());
        timeout.getValueFactory().setValue(s.timeout());
        delay.getValueFactory().setValue(s.delay());
        limit.getValueFactory().setValue(s.limit());
        follow.setSelected(s.follow());
        updating = false;
        validatePython();
        updatePreview();
    }

    private StudioSettings read() {
        return new StudioSettings(theme.getValue(), locale.getValue(), reduced.isSelected(),
                nativeFrame.isSelected(), font.getValue(), tab.getValue(), numbers.isSelected(), wrap.isSelected(),
                python.getText().strip(), timeout.getValue(), delay.getValue(), limit.getValue(),
                follow.isSelected(), reopen.isSelected());
    }

    private void updatePreview() {
        if (updating || previewChanges == null) return;
        var s = read();
        preview.setStyle("-fx-font-size: " + s.font() + "px;");
        sampleNumbers.setVisible(s.numbers());
        sampleNumbers.setManaged(s.numbers());
        sampleCode.setText("if (score > 0) {\n" + " ".repeat(s.tab()) + "print(score);\n}");
        StudioTheme.apply(window.getScene(), s.theme());
        previewChanges.accept(s);
    }

    private void validatePython() {
        String text = python.getText().strip();
        boolean valid;
        try {
            Path path = Path.of(text);
            valid = text.isEmpty() || path.isAbsolute() && Files.isRegularFile(path) && Files.isExecutable(path);
        } catch (java.nio.file.InvalidPathException e) { valid = false; }
        boolean invalid = !valid;
        if (validation.isVisible() == invalid) return;
        validation.setVisible(invalid);
        python.pseudoClassStateChanged(FAILED, invalid);
        var icon = (FontIcon) compilerTab.getGraphic();
        icon.setIconLiteral(valid ? "fas-cogs" : "fas-exclamation-circle");
        icon.pseudoClassStateChanged(FAILED, invalid);
        compilerTab.setTooltip(valid ? null : pythonError);
        saveOptions.setDisable(invalid);
    }

    @FXML private void browse() {
        var chooser = new FileChooser();
        chooser.setTitle(resources.getString("python"));
        var file = chooser.showOpenDialog(window);
        if (file != null) python.setText(file.getAbsolutePath());
    }

    @FXML private void reset() { load(StudioSettings.defaults()); }
    @FXML private void cancel() { window.close(); }
    @FXML private void save() {
        for (var spinner : java.util.List.of(font, tab, timeout, delay, limit)) spinner.commitValue();
        accepted = read();
        window.close();
    }
}
