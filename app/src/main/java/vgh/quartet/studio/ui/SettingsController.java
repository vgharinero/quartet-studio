package vgh.quartet.studio.ui;

import javafx.fxml.FXML;
import javafx.scene.control.ComboBox;
import javafx.scene.control.TextField;
import javafx.stage.FileChooser;

import java.io.File;

public class SettingsController {

    @FXML private TextField pythonPathField;
    @FXML private ComboBox<String> themeCombo;

    @FXML
    public void initialize() {
        themeCombo.getItems().addAll("Mocha (Dark)", "Latte (Light)");
        themeCombo.getSelectionModel().select(0);
        
        // Load settings from context in a real impl
        pythonPathField.setText("python");
    }

    @FXML
    private void handleBrowse() {
        FileChooser chooser = new FileChooser();
        chooser.setTitle("Select Python Executable");
        File file = chooser.showOpenDialog(pythonPathField.getScene().getWindow());
        if (file != null) {
            pythonPathField.setText(file.getAbsolutePath());
        }
    }

    @FXML
    private void handleSave() {
        // Save logic to settings.json
        System.out.println("Saving Python path: " + pythonPathField.getText());
    }

    @FXML
    private void handleReset() {
        pythonPathField.setText("python");
    }
}
