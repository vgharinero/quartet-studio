package vgh.quartet.studio.ui;

import javafx.fxml.FXML;
import javafx.scene.control.Toggle;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.ToggleGroup;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

import java.util.HashMap;
import java.util.Map;

public class MainController {

    @FXML private VBox sidebar;
    @FXML private StackPane contentArea;

    @FXML private ToggleButton dashboardBtn;
    @FXML private ToggleButton compilerBtn;
    @FXML private ToggleButton editorBtn;
    @FXML private ToggleButton interpreterBtn;
    @FXML private ToggleButton historyBtn;
    @FXML private ToggleButton settingsBtn;
    @FXML private ToggleButton testingBtn;

    private final StudioContext context = new StudioContext();
    private final Map<ToggleButton, javafx.scene.Node> panels = new HashMap<>();

    @FXML
    public void initialize() {
        dashboardBtn.setToggleGroup(navGroup);
        compilerBtn.setToggleGroup(navGroup);
        editorBtn.setToggleGroup(navGroup);
        interpreterBtn.setToggleGroup(navGroup);
        historyBtn.setToggleGroup(navGroup);
        settingsBtn.setToggleGroup(navGroup);
        testingBtn.setToggleGroup(navGroup);

        if (Boolean.getBoolean("quartet.teacher")) {
            testingBtn.setVisible(true);
        }

        navGroup.selectedToggleProperty().addListener((obs, oldVal, newVal) -> {
            if (newVal == null) {
                if (oldVal != null) oldVal.setSelected(true);
            } else {
                handleNavigation((ToggleButton) newVal);
            }
        });

        // Eager load or Lazy load panels? Let's lazy load.
        dashboardBtn.setSelected(true);
    }

    private void handleNavigation(ToggleButton btn) {
        if (!panels.containsKey(btn)) {
            loadPanel(btn);
        }
        contentArea.getChildren().setAll(panels.get(btn));
    }

    private void loadPanel(ToggleButton btn) {
        String fxml = switch (btn.getId()) {
            case "dashboardBtn"   -> "/vgh/quartet/studio/ui/DashboardView.fxml";
            case "compilerBtn"    -> "/vgh/quartet/studio/ui/CompilerManagerView.fxml";
            case "editorBtn"      -> "/vgh/quartet/studio/ui/CodeEditorView.fxml";
            case "interpreterBtn" -> "/vgh/quartet/studio/ui/InterpreterView.fxml";
            case "settingsBtn"    -> "/vgh/quartet/studio/ui/SettingsView.fxml";
            default -> null;
        };


        if (fxml == null) {
            panels.put(btn, new javafx.scene.control.Label("Placeholder: " + btn.getId()));
            return;
        }

        try {
            javafx.fxml.FXMLLoader loader = new javafx.fxml.FXMLLoader(getClass().getResource(fxml));
            javafx.scene.Node node = loader.load();
            
            // Inject context
            Object controller = loader.getController();
            if (controller instanceof CodeEditorController c) c.setContext(context);
            if (controller instanceof CompilerManagerController c) c.setContext(context);
            // if (controller instanceof InterpreterController c) c.setContext(context);
            
            panels.put(btn, node);
        } catch (java.io.IOException e) {
            e.printStackTrace();
        }
    }
}

