package vgh.quartet.studio.ui;

import javafx.geometry.Pos;
import javafx.scene.control.Label;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.scene.text.Text;
import javafx.scene.text.TextFlow;
import javafx.stage.Modality;
import javafx.stage.Window;
import vgh.quartet.studio.QuartetStudioApp;

import java.util.ResourceBundle;
import java.util.regex.Pattern;

import static vgh.quartet.studio.ui.StudioDialog.icon;
import static vgh.quartet.studio.ui.StudioDialog.label;

final class StudioHelp {
    private static final Pattern CODE = Pattern.compile("`([^`\\r\\n]+)`");

    private StudioHelp() {}

    static void gettingStarted(Window owner, ResourceBundle labels) {
        var dialog = new StudioDialog(owner, labels, labels.getString("docs"),
                icon("fas-book-open", "info"), "", Modality.WINDOW_MODAL);
        dialog.getDialogPane().setPrefWidth(576);
        for (String section : new String[]{"lexerTitle", "regex", "project", "run"}) {
            dialog.add(new VBox(6, label(labels.getString(section), "help-title"),
                    formatted(labels.getString("quickStart." + section))));
        }
        dialog.closeAction();
        dialog.showAndWait();
    }

    static void about(Window owner, ResourceBundle labels) {
        var image = QuartetStudioApp.class.getResource("quartet.png");
        var logo = new ImageView(new Image(image.toExternalForm(), 40, 40, true, true));
        var dialog = new StudioDialog(owner, labels, "Quartet Studio", logo, QuartetStudioApp.VERSION, Modality.WINDOW_MODAL);
        dialog.setTitle(labels.getString("about"));
        for (String paragraph : labels.getString("aboutText").split("\n\n"))
            dialog.add(label(paragraph, "dialog-message"));
        dialog.closeAction();
        dialog.showAndWait();
    }

    static StudioDialog exercise(Window owner, ResourceBundle labels, String name, String guide, boolean bundled) {
        var dialog = new StudioDialog(owner, labels, labels.getString("exercise"),
                icon("fas-book-open", "info"), name, Modality.NONE);
        dialog.setTitle(labels.getString("exercise") + " · " + name);
        if (bundled) {
            int number = 1;
            for (String step : guide.split("\n\n")) {
                var index = new Label(Integer.toString(number++));
                index.getStyleClass().add("exercise-index");
                var text = formatted(step);
                HBox.setHgrow(text, Priority.ALWAYS);
                var row = new HBox(12, index, text);
                row.setAlignment(Pos.TOP_LEFT);
                dialog.add(row);
            }
        } else {
            // A project's guide is plain text, including any code or punctuation it contains.
            dialog.add(label(guide, "dialog-message"));
        }
        dialog.closeAction();
        return dialog;
    }

    static void howItWorks(Window owner, ResourceBundle labels, String name, String text) {
        var dialog = new StudioDialog(owner, labels, labels.getString("howItWorks"),
                icon("fas-info-circle", "info"), name, Modality.WINDOW_MODAL);
        dialog.add(label(text, "dialog-message"));
        dialog.closeAction();
        dialog.showAndWait();
    }

    private static TextFlow formatted(String message) {
        var flow = new TextFlow();
        flow.getStyleClass().add("help-text");
        flow.setAccessibleText(message.replace("`", ""));
        var matches = CODE.matcher(message);
        int start = 0;
        while (matches.find()) {
            if (matches.start() > start) flow.getChildren().add(new Text(message.substring(start, matches.start())));
            var code = new Label(matches.group(1));
            code.getStyleClass().add("inline-code");
            flow.getChildren().add(code);
            start = matches.end();
        }
        if (start < message.length()) flow.getChildren().add(new Text(message.substring(start)));
        return flow;
    }
}
