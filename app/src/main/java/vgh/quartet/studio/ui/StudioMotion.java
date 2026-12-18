package vgh.quartet.studio.ui;

import javafx.animation.*;
import javafx.scene.Node;
import javafx.scene.control.TabPane;
import javafx.util.Duration;

/** Short, interruptible transitions. Never delay an action or animate a debugger step. */
final class StudioMotion {
    private boolean reduced;
    private static final Object ACTIVE = new Object();

    void setReduced(boolean reduced) { this.reduced = reduced; }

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
