package vgh.quartet.studio.ui;

import com.google.gson.JsonPrimitive;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.stage.Modality;
import javafx.stage.Stage;
import javafx.stage.Window;
import org.fxmisc.flowless.VirtualizedScrollPane;
import org.fxmisc.richtext.StyleClassedTextArea;
import org.fxmisc.richtext.model.StyleSpansBuilder;
import org.kordamp.ikonli.javafx.FontIcon;
import vgh.quartet.studio.utils.ProjectTests.Result;

import java.util.Collection;
import java.util.List;
import java.util.ResourceBundle;

/** Display a project's saved cases without changing their order or running them again. */
final class ProjectTestDialog extends Stage {
    private final ResourceBundle labels;
    private final BorderPane pane = new BorderPane();
    private final Label count = new Label();
    private final Button close = new Button();
    private final double maxReportHeight;

    ProjectTestDialog(Window owner, String project, ResourceBundle labels, StudioMotion motion) {
        this.labels = labels;
        initOwner(owner);
        initModality(Modality.WINDOW_MODAL);
        if (owner instanceof Stage parent) getIcons().setAll(parent.getIcons());
        setTitle(labels.getString("tests") + " · " + project);

        var title = new Label(project, new FontIcon("fas-vial"));
        title.getStyleClass().add("brand");
        var gap = new Region();
        HBox.setHgrow(gap, Priority.ALWAYS);
        count.setMinWidth(Region.USE_PREF_SIZE);
        count.getStyleClass().add("test-count");
        var header = new HBox(12, title, gap, count);
        header.getStyleClass().add("masthead");
        header.setAlignment(Pos.CENTER_LEFT);
        pane.setTop(header);

        var running = motion.activity(labels.getString("testing"));
        running.setPrefHeight(112);
        pane.setCenter(running);

        close.setText(labels.getString("cancel"));
        close.setCancelButton(true);
        close.setOnAction(e -> close());
        var footer = new HBox(close);
        footer.setAlignment(Pos.CENTER_RIGHT);
        footer.getStyleClass().add("footer");
        pane.setBottom(footer);
        pane.getStyleClass().addAll("workspace", "project-tests");
        pane.setPrefWidth(576);
        maxReportHeight = Math.clamp(owner.getHeight() - 172, 180, 480);
        setScene(new Scene(pane));
        StudioTheme.inherit(getScene(), owner);
        setMinWidth(360);
        setMinHeight(176);
    }

    void results(List<Result> results) {
        long passed = results.stream().filter(Result::passed).count();
        count.setText(labels.getString("passed"));
        var ratio = new Label(passed + " / " + results.size());
        ratio.getStyleClass().add(passed == results.size() ? "all-passed" : "has-failures");
        count.setContentDisplay(ContentDisplay.RIGHT);
        count.setGraphic(ratio);
        var report = new Report();
        for (var result : results) {
            if (!report.text.isEmpty()) report.add("\n", "");
            report.add(result.passed() ? "✓  " : "✗  ", result.passed() ? "test-pass" : "test-fail");
            report.add(result.name(), "test-name");
            if (!result.passed()) mismatch(report, result.mismatch());
        }
        finish(report);
    }

    void failed(Throwable failure) {
        var report = new Report();
        report.add("✗  ", "test-fail");
        report.add(labels.getString("testRunFailed"), "test-name");
        report.add("\n   " + (failure.getMessage() == null ? failure.toString() : failure.getMessage()), "test-detail");
        finish(report);
    }

    private void mismatch(Report report, String raw) {
        // Only split the runner's unambiguous "field · expected ≠ actual" format.
        int fieldEnd = raw.indexOf(" · ");
        int split = raw.indexOf(" ≠ ");
        String key = switch (fieldEnd < 0 ? "" : raw.substring(0, fieldEnd)) {
            case "tokenTypes" -> "testTokenTypes";
            case "errors" -> "errors";
            case "reductions" -> "reductions";
            case "output" -> "outputTitle";
            default -> null;
        };
        if (key == null || split < fieldEnd + 3 || split != raw.lastIndexOf(" ≠ ")) {
            report.add("\n   " + raw, "test-detail");
            return;
        }
        report.add("   ·   " + labels.getString(key), "test-field");
        String expected = labels.getString("testExpected"), actual = labels.getString("testActual");
        int width = Math.max(expected.length(), actual.length()) + 2;
        report.add("\n" + expected + " ".repeat(width - expected.length()), "test-caption");
        report.add(value(key, raw.substring(fieldEnd + 3, split)), "test-detail");
        report.add("\n" + actual + " ".repeat(width - actual.length()), "test-caption");
        report.add(value(key, raw.substring(split + 3)), "test-actual");
    }

    private String value(String key, String text) {
        // In output comparisons the difference may be just a trailing newline.
        return key.equals("outputTitle") ? new JsonPrimitive(text).toString() : text;
    }

    private void finish(Report report) {
        var area = new StyleClassedTextArea();
        area.setId("testReport");
        area.setEditable(false);
        area.setAccessibleText(getTitle());
        area.setWrapText(true);
        area.replaceText(report.text.toString());
        area.setStyleSpans(0, report.styles.create());
        for (int i = 0; i < area.getParagraphs().size(); i++) {
            var line = area.getParagraph(i);
            if (line.length() > 0 && line.getStyleOfChar(0).contains("test-caption"))
                area.setParagraphStyle(i, List.of(line.getStyleOfChar(line.length() - 1).contains("test-actual")
                        ? "actual-line" : "expected-line"));
        }
        area.getUndoManager().forgetHistory();
        area.moveTo(0);
        area.scrollYToPixel(0);
        var scroll = new VirtualizedScrollPane<>(area);
        scroll.getStyleClass().add("report-scroll");
        scroll.setPrefHeight(Math.clamp(24 + area.getParagraphs().size() * 34.0, 120, maxReportHeight));
        pane.setCenter(scroll);
        close.setText(labels.getString("close"));
        sizeToScene();
    }

    private static final class Report {
        private final StringBuilder text = new StringBuilder();
        private final StyleSpansBuilder<Collection<String>> styles = new StyleSpansBuilder<>();

        void add(String value, String style) {
            if (value.isEmpty()) return;
            String normalized = value.replace("\r\n", "\n").replace('\r', '\n');
            text.append(normalized);
            styles.add(style.isEmpty() ? List.of() : List.of(style), normalized.length());
        }
    }
}
