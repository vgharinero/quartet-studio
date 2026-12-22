package vgh.quartet.studio.ui;

import javafx.scene.control.IndexRange;
import org.fxmisc.richtext.model.StyleSpans;
import org.fxmisc.richtext.model.StyleSpansBuilder;
import vgh.quartet.studio.model.CompilerMetadata;
import vgh.quartet.studio.model.RunResult;
import vgh.quartet.studio.model.RunResult.ErrorRecord;
import vgh.quartet.studio.model.RunResult.TokenRecord;

import java.util.*;

/** Positions belong to one source snapshot. Never apply imported results to the open file. */
final class SourceHighlights {
    private final Map<ErrorRecord, IndexRange> diagnostics = new LinkedHashMap<>();
    private final Map<Integer, String> gutter = new HashMap<>();
    private final TreeMap<Integer, TokenRecord> tokens = new TreeMap<>();
    private final TreeMap<Integer, String> colors = new TreeMap<>();
    private final TreeMap<Integer, Integer> errors = new TreeMap<>();
    private final int length;

    SourceHighlights(RunResult result, CompilerMetadata compiler) {
        String source = Objects.requireNonNull(result.sourceCode());
        length = source.length();
        // Python indexes code points. RichTextFX indexes UTF-16 units.
        int[] offsets = new int[source.codePointCount(0, length) + 1];
        List<Integer> starts = new ArrayList<>(List.of(0));
        for (int i = 0; i < offsets.length - 1; i++) {
            int cp = source.codePointAt(offsets[i]);
            offsets[i + 1] = offsets[i] + Character.charCount(cp);
            if (cp == '\n') starts.add(i + 1);
        }
        for (TokenRecord t : result.tokens()) {
            int line = starts.get(t.line() - 1);
            int start = offsets[line + t.col_start()], end = offsets[line + t.col_end()];
            tokens.put(start, t);
            tokens.put(end, null);
            String style = t.style();
            if (style == null && compiler != null) {
                style = compiler.tokenStyles().get(t.type());
                if (style == null && compiler.keywords().contains(source.substring(start, end))) style = "keyword";
            }
            if (style == null) style = "category-" + Math.floorMod(t.type().hashCode(), 6);
            colors.put(start, style);
            colors.put(end, "");
        }
        for (ErrorRecord e : result.errors()) {
            if (e.line() < 1 || e.line() > starts.size()) continue;
            if ("IR".equals(e.phase()) && !result.runId().isEmpty()) continue;
            int line = starts.get(e.line() - 1);
            int width = (e.line() < starts.size() ? starts.get(e.line()) - 1 : offsets.length - 1) - line;
            int start = offsets[line + e.col()];
            int end;
            if ("IR".equals(e.phase())) end = offsets[line + width];
            else if (e.col_end() != null) end = offsets[line + e.col_end()];
            else {
                var entry = tokens.floorEntry(start);
                if (entry != null && entry.getValue() != null) {
                    start = entry.getKey();
                    end = offsets[line + entry.getValue().col_end()];
                } else end = offsets[line + Math.min(width, e.col() + 1)];
            }
            diagnostics.put(e, new IndexRange(start, end));
            gutter.merge(e.line(), e.message(), (a, b) -> a + "\n" + b);
            errors.merge(start, 1, Integer::sum);
            errors.merge(end, -1, Integer::sum);
        }
    }

    IndexRange range(ErrorRecord error) { return diagnostics.get(error); }
    String gutter(int line) { return gutter.get(line); }

    boolean isError(int index) {
        return diagnostics.values().stream().anyMatch(r -> index >= r.getStart() && index < r.getEnd());
    }

    String hint(int index) {
        var messages = new ArrayList<String>();
        diagnostics.forEach((error, range) -> {
            if (index >= range.getStart() && index < range.getEnd()) messages.add(error.message());
        });
        var entry = tokens.floorEntry(index);
        if (entry != null && entry.getValue() != null) {
            var token = entry.getValue();
            messages.add(token.type() + "  ·  " + token.value());
            if (token.rule() != null && !token.rule().isBlank()) messages.add(token.rule());
        }
        return String.join("\n", messages);
    }

    TokenRecord tokenAt(int index) {
        var entry = tokens.floorEntry(index);
        return entry == null ? null : entry.getValue();
    }

    StyleSpans<Collection<String>> spans() { return spans(null); }

    StyleSpans<Collection<String>> spans(String linkedType) {
        // Splitting at both kinds of boundary preserves token colors under overlapping errors.
        var edges = new TreeSet<>(colors.keySet());
        edges.addAll(errors.keySet());
        edges.add(length);
        var spans = new StyleSpansBuilder<Collection<String>>();
        int from = 0, count = 0;
        String color = "";
        for (int edge : edges) {
            if (edge > from || length == 0) {
                var styles = new ArrayList<String>(2);
                if (!color.isEmpty()) styles.add(color);
                if (count > 0) styles.add("source-error");
                if (linkedType != null) {
                    var token = tokenAt(from);
                    if (token != null && linkedType.equals(token.type())) styles.add("rule-hit");
                }
                spans.add(styles, edge - from);
            }
            color = colors.getOrDefault(edge, color);
            count += errors.getOrDefault(edge, 0);
            from = edge;
        }
        return spans.create();
    }
}
