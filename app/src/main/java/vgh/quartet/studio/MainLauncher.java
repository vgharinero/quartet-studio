package vgh.quartet.studio;

import javafx.application.Application;

/**
 * Entry point for the application.
 * Required for non-modular JavaFX execution on some platforms.
 */
public class MainLauncher {
    public static void main(String[] args) {
        System.setProperty("javafx.enablePreview", "true");
        Application.launch(QuartetStudioApp.class, args);
    }
}
