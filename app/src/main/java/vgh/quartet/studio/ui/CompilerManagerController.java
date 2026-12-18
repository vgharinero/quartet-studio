package vgh.quartet.studio.ui;

import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.stage.DirectoryChooser;
import vgh.quartet.studio.model.CompilerMetadata;
import vgh.quartet.studio.utils.CompilerRegistry;

import java.io.File;
import java.util.List;

public class CompilerManagerController {

    @FXML private ListView<CompilerMetadata> compilerList;

    private final CompilerRegistry registry = new CompilerRegistry();
    private StudioContext context;

    @FXML
    public void initialize() {
        compilerList.setCellFactory(lv -> new ListCell<>() {
            @Override
            protected void updateItem(CompilerMetadata item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setGraphic(null);
                } else {
                    VBox root = new VBox(5);
                    Label name = new Label(item.name());
                    name.setStyle("-fx-font-weight: bold;");
                    
                    Label detail = new Label(item.language() + " v" + item.version() + " by " + item.author());
                    detail.getStyleClass().add("section-title");
                    
                    HBox box = new HBox(10, name, new Region(), detail);
                    HBox.setHgrow(box.getChildren().get(1), Priority.ALWAYS);
                    
                    if (context != null && item.equals(context.getActiveCompiler())) {
                        Label active = new Label("ACTIVE");
                        active.setStyle("-fx-text-fill: -fx-accent-green; -fx-font-size: 10; -fx-font-weight: bold;");
                        box.getChildren().add(active);
                    }
                    
                    root.getChildren().add(box);
                    setGraphic(root);
                }
            }
        });

        compilerList.getSelectionModel().selectedItemProperty().addListener((obs, oldV, newV) -> {
            if (newV != null && context != null) {
                context.setActiveCompiler(newV);
                compilerList.refresh();
            }
        });

        refreshList();
    }

    public void setContext(StudioContext context) {
        this.context = context;
        refreshList();
    }

    private void refreshList() {
        List<CompilerMetadata> compilers = registry.listCompilers();
        compilerList.setItems(FXCollections.observableArrayList(compilers));
    }

    @FXML
    private void handleLoad() {
        DirectoryChooser chooser = new DirectoryChooser();
        chooser.setTitle("Select Compiler Folder");
        File folder = chooser.showDialog(compilerList.getScene().getWindow());
        if (folder != null) {
            try {
                registry.registerCompiler(folder);
                refreshList();
            } catch (Exception e) {
                alert("Load Failed", e.getMessage());
            }
        }
    }

    @FXML
    private void handleCreate() {
        TextInputDialog dialog = new TextInputDialog("MyCompiler");
        dialog.setTitle("Create New Compiler");
        dialog.setHeaderText("Scaffold a new compiler project");
        dialog.setContentText("Name:");
        dialog.showAndWait().ifPresent(name -> {
            // Scaffold logic...
            alert("Scaffold", "Scaffolding " + name + " (stub)");
        });
    }

    private void alert(String title, String context) {
        Alert a = new Alert(Alert.AlertType.INFORMATION);
        a.setTitle(title);
        a.setContentText(context);
        a.showAndWait();
    }
}
