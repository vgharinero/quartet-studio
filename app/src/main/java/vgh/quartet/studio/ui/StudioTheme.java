package vgh.quartet.studio.ui;

import javafx.application.ColorScheme;
import javafx.application.Platform;
import javafx.scene.Scene;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.paint.Color;
import javafx.scene.text.Font;
import javafx.stage.Window;
import org.kordamp.ikonli.javafx.FontIcon;

final class StudioTheme {
    private static final String BASE = resource("workspace.css");
    private static final String DARK = resource("dark.css");

    // Register the bundled faces once, before measuring tab names or styling a scene.
    static {
        for (String face : new String[]{"Inter-Regular", "Inter-Bold", "JetBrainsMonoNL-Regular", "JetBrainsMonoNL-Bold"}) {
            var url = StudioTheme.class.getResource("/vgh/quartet/studio/fonts/" + face + ".ttf");
            if (url == null || Font.loadFont(url.toExternalForm(), 14) == null)
                System.getLogger(StudioTheme.class.getName()).log(System.Logger.Level.WARNING, "Cannot load font " + face);
        }
    }

    static final Font TAB_FONT = Font.font("Inter", 13);

    private static String resource(String name) {
        return StudioTheme.class.getResource("/vgh/quartet/studio/style/" + name).toExternalForm();
    }

    static Label emptyState(String icon, String message) {
        var hint = new Label(message, new FontIcon(icon));
        hint.getStyleClass().add("empty-state");
        hint.setWrapText(true);
        hint.setAccessibleText(message);
        return hint;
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
