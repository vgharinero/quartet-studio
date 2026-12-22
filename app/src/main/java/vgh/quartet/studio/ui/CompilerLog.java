package vgh.quartet.studio.ui;

import javafx.scene.control.Tooltip;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.input.MouseButton;
import org.fxmisc.richtext.CodeArea;
import org.fxmisc.richtext.event.MouseOverTextEvent;
import org.fxmisc.richtext.model.StyleSpansBuilder;

import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.util.*;
import java.util.function.Consumer;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Style known traceback lines in place so selection and copying still use the compiler's text. */
final class CompilerLog extends CodeArea {
    private static final String FRAME =
            "^[ \\t]*File \"(?<path>[^\"\\r\\n]+)\", line (?<line>\\d+)(?:, in .*)?$"
            + "|^[ \\t]+at [^\\r\\n(]*\\((?<location>[^()\\r\\n]+:\\d+)\\)$";
    private static final Pattern TRACE = Pattern.compile("^Traceback \\(most recent call last\\):$|" + FRAME,
            Pattern.MULTILINE);
    private static final Pattern PART = Pattern.compile(FRAME
            + "|^(?:Exception in thread \"[^\"\\r\\n]+\" |Caused by: )?"
            + "(?<type>[\\w.$]*(?:Error|Exception|Interrupt|Exit))(?::.*)?$"
            + "|^[ \\t]+[~^]+[ \\t]*$", Pattern.MULTILINE);
    private static final Pattern LOCATION = Pattern.compile("(.+?):(\\d+)(?::\\d+)?");
    private record Frame(int end, int fileStart, int fileEnd, int lineStart, int lineEnd,
                         ProjectInspector.Location target) {
        boolean contains(int index) {
            return index >= fileStart && index < fileEnd || index >= lineStart && index < lineEnd;
        }
    }
    private final NavigableMap<Integer, Frame> links = new TreeMap<>();
    private String exception = "";

    static boolean hasTrace(String output) { return TRACE.matcher(output).find(); }

    CompilerLog(String output, ResourceBundle labels, Map<Path, Path> targets, Consumer<ProjectInspector.Location> open) {
        super(output);
        setId("compilerLog");
        setAccessibleText(labels.getString("log"));
        setEditable(false);
        String text = getText();
        // Code and its caret annotation must scroll together. Ordinary output can wrap.
        boolean trace = hasTrace(text);
        setWrapText(!trace);
        if (!trace) return;

        var styles = new StyleSpansBuilder<Collection<String>>();
        var part = PART.matcher(text);
        int offset = 0;
        while (part.find()) {
            if (part.start() > offset) styles.add(List.of(), part.start() - offset);
            if (part.group("type") != null) {
                exception = part.group();
                styles.add(List.of("log-error"), part.end("type") - part.start());
                offset = part.end("type");
            } else if (part.group("path") != null || part.group("location") != null) {
                String group = part.group("path") != null ? "path" : "location";
                String path = part.group(group);
                int file = part.start(group) + Math.max(path.lastIndexOf('/'), path.lastIndexOf('\\')) + 1;
                var target = resolve(part, targets);
                if (target != null) links.put(part.start(), new Frame(part.end(), file, part.end(group),
                        part.start("line"), part.end("line"), target));
                var location = target == null ? List.of("log-location") : List.of("log-link");
                styles.add(List.of("log-muted"), file - part.start());
                styles.add(location, part.end(group) - file);
                offset = part.end(group);
                if (part.group("line") != null) {
                    styles.add(List.of("log-muted"), part.start("line") - offset);
                    styles.add(location, part.end("line") - part.start("line"));
                    offset = part.end("line");
                }
            } else {
                styles.add(List.of("log-muted"), part.end() - part.start());
                offset = part.end();
            }
        }
        if (offset < text.length()) styles.add(List.of(), text.length() - offset);
        setStyleSpans(0, styles.create());
        if (!links.isEmpty()) enableLinks(labels, open);
    }

    private static ProjectInspector.Location resolve(Matcher part, Map<Path, Path> targets) {
        if (targets.isEmpty()) return null;
        String path = part.group("path"), line = part.group("line");
        if (path == null) {
            var location = LOCATION.matcher(part.group("location"));
            if (!location.matches()) return null;
            path = location.group(1);
            line = location.group(2);
        }
        try {
            Path file = targets.get(Path.of(path).normalize());
            int number = Integer.parseInt(line);
            return file != null && number > 0 ? new ProjectInspector.Location(file, number) : null;
        } catch (InvalidPathException | NumberFormatException ignored) {
            return null;
        }
    }

    private Frame frameAt(int index) {
        var entry = links.floorEntry(index);
        return entry != null && index <= entry.getValue().end() ? entry.getValue() : null;
    }

    private Frame linkAt(int index) {
        var frame = frameAt(index);
        return frame != null && frame.contains(index) ? frame : null;
    }

    private void enableLinks(ResourceBundle labels, Consumer<ProjectInspector.Location> open) {
        var tip = new Tooltip();
        tip.getStyleClass().add("frame-tip");
        setMouseOverTextDelay(java.time.Duration.ofMillis(350));
        addEventHandler(MouseOverTextEvent.MOUSE_OVER_TEXT_BEGIN, event -> {
            var frame = linkAt(event.getCharacterIndex());
            if (frame == null || !isVisible() || getScene() == null
                    || getScene().getWindow() == null || !getScene().getWindow().isFocused()) return;
            tip.setText(labels.getString("openFrame").replace("{line}", Integer.toString(frame.target().line()))
                    .replace("{file}", frame.target().file().toString()));
            var point = event.getScreenPosition();
            tip.show(this, point.getX() + 8, point.getY() + 16);
        });
        addEventHandler(MouseOverTextEvent.MOUSE_OVER_TEXT_END, event -> tip.hide());
        setOnMouseClicked(event -> {
            if (event.getButton() != MouseButton.PRIMARY || !event.isStillSincePress() || event.isShiftDown()) return;
            var point = sceneToLocal(event.getSceneX(), event.getSceneY());
            var frame = linkAt(hit(point.getX(), point.getY()).getCharacterIndex().orElse(-1));
            if (frame != null) {
                tip.hide();
                open.accept(frame.target());
                event.consume();
            }
        });
        addEventFilter(KeyEvent.KEY_PRESSED, event -> {
            if (event.getCode() != KeyCode.ENTER || getSelection().getLength() != 0) return;
            var frame = frameAt(getCaretPosition());
            if (frame != null) {
                tip.hide();
                open.accept(frame.target());
                event.consume();
            }
        });
    }

    String exception() { return exception; }
}
