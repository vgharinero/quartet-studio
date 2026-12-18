package vgh.quartet.studio.ui;

import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.stage.FileChooser;
import javafx.stage.Modality;
import javafx.stage.Stage;
import javafx.stage.Window;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ResourceBundle;
import java.util.function.Consumer;

public final class SettingsController {
    @FXML private ChoiceBox<String> theme, locale;
    @FXML private CheckBox reduced, nativeFrame, reopen, numbers, wrap, follow;
    @FXML private Spinner<Integer> font, tab, timeout, delay, limit;
    @FXML private Label preview, validation;
    @FXML private TextField python;
    @FXML private TabPane preferencesTabs;
    @FXML private Button saveOptions;
    @FXML private ResourceBundle resources;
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
        for (String name : new String[]{"system", "light", "dark"}) theme.getItems().add(resources.getString(name));
        locale.getItems().addAll("English", "Español");
        spinner(font, 11, 28, 1);
        spinner(tab, 1, 8, 1);
        spinner(timeout, 1, 300, 1);
        spinner(delay, 20, 2000, 10);
        spinner(limit, 1, 1000000, 1000);
        for (var control : new CheckBox[]{reduced, numbers, wrap})
            control.selectedProperty().addListener((o, old, value) -> updatePreview());
        theme.valueProperty().addListener((o, old, value) -> updatePreview());
        python.textProperty().addListener((o, old, value) -> validatePython());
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
        control.valueProperty().addListener((o, old, value) -> updatePreview());
    }

    private void load(StudioSettings s) {
        updating = true;
        theme.getSelectionModel().select(s.theme().ordinal());
        locale.getSelectionModel().select("es".equals(s.language()) ? 1 : 0);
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
        return new StudioSettings(StudioSettings.Theme.values()[theme.getSelectionModel().getSelectedIndex()],
                locale.getSelectionModel().getSelectedIndex() == 1 ? "es" : "en", reduced.isSelected(),
                nativeFrame.isSelected(), font.getValue(), tab.getValue(), numbers.isSelected(), wrap.isSelected(),
                python.getText().strip(), timeout.getValue(), delay.getValue(), limit.getValue(),
                follow.isSelected(), reopen.isSelected());
    }

    private void updatePreview() {
        if (updating || previewChanges == null) return;
        var s = read();
        preview.setStyle("-fx-font-size: " + s.font() + "px;");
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
        validation.setText(valid ? "" : resources.getString("invalidPython"));
        saveOptions.setDisable(!valid);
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
