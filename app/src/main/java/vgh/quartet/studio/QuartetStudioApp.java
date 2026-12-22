package vgh.quartet.studio;

import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Stage;
import java.util.Objects;
import vgh.quartet.studio.ui.MainController;

public class QuartetStudioApp extends Application {
    public static final String VERSION = "0.2.0";

    @Override
    public void start(Stage primaryStage) throws Exception {
        primaryStage.setTitle("Quartet Studio");
        primaryStage.getIcons().add(new javafx.scene.image.Image(Objects.requireNonNull(
                QuartetStudioApp.class.getResourceAsStream("quartet.png"))));

        FXMLLoader loader = new FXMLLoader(getClass().getResource("/vgh/quartet/studio/ui/MainView.fxml"));
        Parent root = loader.load();

        Scene scene = new Scene(root, 1280, 800);
        MainController controller = loader.getController();
        controller.prepareWindow(primaryStage);
        primaryStage.setOnCloseRequest(event -> {
            if (!controller.canDiscard()) event.consume();
        });
        primaryStage.setMinWidth(960);
        primaryStage.setMinHeight(540);
        primaryStage.setScene(scene);
        primaryStage.show();
        if (getParameters().getRaw().contains("--smoke-test")) {
            // Exercise FXML, native controls and the bundled resources in the application image.
            javafx.application.Platform.runLater(() -> {
                root.applyCss();
                root.layout();
                if (!primaryStage.isShowing() || !root.lookup("#start").isVisible()
                        || root.lookup("#lava") == null || primaryStage.getIcons().getFirst().isError()) {
                    System.exit(1);
                }
                javafx.application.Platform.exit();
            });
        } else {
            javafx.application.Platform.runLater(controller::restoreProject);
        }
    }

    public static void main(String[] args) {
        System.setProperty("javafx.enablePreview", "true");
        launch(args);
    }
}
