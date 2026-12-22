package vgh.quartet.studio.ui;

import javafx.animation.*;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressBar;
import javafx.scene.control.TabPane;
import javafx.scene.layout.VBox;
import javafx.util.Duration;
import org.kordamp.ikonli.javafx.FontIcon;

/** Short, interruptible transitions. Never delay an action or animate a debugger step. */
final class StudioMotion {
    private boolean reduced;
    private static final Object ACTIVE = new Object();

    void setReduced(boolean reduced) { this.reduced = reduced; }

    VBox analysisActivity(String filename) {
        var box = activity(filename);
        box.getStyleClass().add("analysis-activity");
        // Clear the idle prompt at once, but avoid flashing progress for fast compilers.
        var delay = new PauseTransition(Duration.millis(200));
        box.setVisible(false);
        delay.setOnFinished(event -> box.setVisible(true));
        box.sceneProperty().addListener((o, old, scene) -> {
            if (scene == null) delay.stop();
            else if (!box.isVisible()) delay.playFromStart();
        });
        return box;
    }

    VBox activity(String message) {
        var label = new Label(message);
        label.setAccessibleText(message);
        var box = new VBox(12, label);
        box.setAlignment(Pos.CENTER);
        box.getStyleClass().add("activity");
        if (reduced) {
            label.setGraphic(new FontIcon("fas-hourglass-half"));
        } else {
            var progress = new ProgressBar();
            progress.setAccessibleText(message);
            progress.setMaxWidth(ProgressBar.USE_PREF_SIZE);
            box.getChildren().add(progress);
        }
        return box;
    }

    void reveal(Node node) {
        if (reduced) return;
        animate(node, 0.84, 3, 0, 145);
    }

    void tabs(TabPane tabs) {
        tabs.getSelectionModel().selectedItemProperty().addListener((obs, old, tab) -> {
            if (!reduced && old != null && tab != null && tab.getContent() != null)
                animate(tab.getContent(), 0.8, 0, 0, 110);
        });
    }

    void lift(Node card) {
        card.hoverProperty().addListener((obs, old, over) -> {
            if (!reduced || card.getTranslateY() != 0)
                animate(card, 1, card.getTranslateY(), over && !reduced ? -2 : 0, 130);
        });
    }

    private void animate(Node node, double opacity, double from, double to, int millis) {
        if (node.getProperties().remove(ACTIVE) instanceof Animation previous) previous.stop();
        node.setOpacity(opacity);
        node.setTranslateY(from);
        var motion = new Timeline(new KeyFrame(Duration.millis(millis),
                new KeyValue(node.opacityProperty(), 1, Interpolator.EASE_OUT),
                new KeyValue(node.translateYProperty(), to, Interpolator.EASE_OUT)));
        node.getProperties().put(ACTIVE, motion);
        motion.setOnFinished(e -> node.getProperties().remove(ACTIVE));
        motion.play();
    }
}
