package vgh.quartet.studio.ui;

import javafx.application.ColorScheme;
import javafx.application.Platform;
import javafx.scene.Scene;
import javafx.scene.control.Dialog;
import javafx.scene.paint.Color;
import javafx.stage.Window;

final class StudioTheme {
    private static final String BASE = resource("workspace.css");
    private static final String DARK = resource("dark.css");

    private static String resource(String name) {
        return StudioTheme.class.getResource("/vgh/quartet/studio/style/" + name).toExternalForm();
    }

    static boolean dark(StudioSettings.Theme mode) {
        return mode == StudioSettings.Theme.DARK || mode == StudioSettings.Theme.SYSTEM
                && Platform.getPreferences().getColorScheme() == ColorScheme.DARK;
    }

    static void apply(Scene scene, StudioSettings.Theme mode) {
        if (scene == null) return;
        boolean dark = dark(mode);
        var styles = scene.getStylesheets();
        if (!styles.contains(BASE)) styles.add(BASE);
        if (dark && !styles.contains(DARK)) styles.add(DARK);
        if (!dark) styles.remove(DARK);
        scene.setFill(Color.web(dark ? "#20242c" : "#f5f7fb"));
    }

    static void inherit(Scene scene, Window owner) {
        scene.getStylesheets().setAll(owner.getScene().getStylesheets());
        scene.setFill(owner.getScene().getFill());
    }

    static void own(Dialog<?> dialog, Window owner) {
        dialog.initOwner(owner);
        dialog.getDialogPane().getStyleClass().add("workspace");
        inherit(dialog.getDialogPane().getScene(), owner);
    }
}
