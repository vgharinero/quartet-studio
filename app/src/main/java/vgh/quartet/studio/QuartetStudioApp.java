package vgh.quartet.studio;

import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Stage;

import java.io.IOException;
import java.net.URL;

public class QuartetStudioApp extends Application {

    @Override
    public void start(Stage primaryStage) throws Exception {
        primaryStage.setTitle("Quartet Studio");

        FXMLLoader loader = new FXMLLoader(getClass().getResource("/vgh/quartet/studio/ui/MainView.fxml"));
        Parent root = loader.load();

        Scene scene = new Scene(root, 1280, 800);
        
        // Load CSS
        URL styleUrl = getClass().getResource("/vgh/quartet/studio/style/studio.css");
        if (styleUrl != null) {
            scene.getStylesheets().add(styleUrl.toExternalForm());
        }

        primaryStage.setScene(scene);
        primaryStage.show();
    }

    public static void main(String[] args) {
        launch(args);
    }
}
