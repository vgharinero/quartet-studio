package vgh.quartet.studio.utils;

import com.google.gson.Gson;
import com.google.gson.JsonParseException;
import vgh.quartet.studio.ir.Quad;
import vgh.quartet.studio.model.CompilerMetadata;
import vgh.quartet.studio.model.RunResult;
import vgh.quartet.studio.model.RunResult.*;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/** The same optional artifacts work for a local compiler or an imported folder. */
public final class ResultLoader {
    private static final Gson JSON = new Gson();

    private ResultLoader() {}

    private static <T> T read(Path file, Class<T> type) throws IOException {
        if (!Files.exists(file)) return null;
        try (var reader = Files.newBufferedReader(file)) {
            T value = JSON.fromJson(reader, type);
            if (value == null) throw new IOException(file.getFileName() + " (null)");
            return value;
        } catch (JsonParseException e) {
            throw new IOException(file.getFileName() + " — " + e.getMessage(), e);
        }
    }

    private static <T> List<T> array(Path file, Class<T[]> type) throws IOException {
        T[] items = read(file, type);
        if (items == null) return List.of();
        for (T item : items) if (item == null) throw new IOException(file.getFileName() + " (null)");
        return List.of(items);
    }

    public static RunResult fromQuartets(String source) {
        var raw = source.lines().toList();
        var errors = new ArrayList<ErrorRecord>();
        List<Quad> quads = validate(QuadLoader.parseLines(raw), errors);
        List<Integer> lines = java.util.stream.IntStream.range(0, raw.size())
                .filter(i -> !raw.get(i).isBlank()).map(i -> i + 1).boxed().toList();
        return new RunResult(source, List.of(), null, quads, errors, "", "", List.of(), null, lines, List.of(), false);
    }

    private static List<Quad> validate(QuadLoader.LoadResult result, List<ErrorRecord> errors) {
        if (result instanceof QuadLoader.LoadResult.Success success) return success.quads();
        var failure = (QuadLoader.LoadResult.Failure) result;
        failure.errors().forEach(e -> errors.add(
                new ErrorRecord("IR", e.lineNumber(), 0, e.message() + " · " + e.rawLine())));
        return List.of();
    }

    public static RunResult load(Path folder, String source, int exit) throws IOException {
        var tokens = array(folder.resolve("tokens.json"), TokenRecord[].class);
        var tables = read(folder.resolve("tables.json"), TablesRecord.class);
        var errors = new ArrayList<>(array(folder.resolve("errors.json"), ErrorRecord[].class));
        var reductions = array(folder.resolve("reductions.json"), String[].class);
        var tree = read(folder.resolve("tree.json"), SyntaxNode.class);
        var statements = array(folder.resolve("statements.json"), Integer[].class);
        var lines = array(folder.resolve("lines.json"), Integer[].class);
        validateReports(source, tokens, errors, tables, tree);
        List<Quad> quads = List.of();
        Path ir = folder.resolve("quartets.quartets");
        if (Files.exists(ir)) {
            quads = validate(QuadLoader.fromFile(ir), errors);
        }
        if (exit != 0 && errors.isEmpty()) errors.add(new ErrorRecord("exit", 0, 0, String.valueOf(exit)));
        if (!lines.isEmpty() && errors.isEmpty() && (lines.size() != quads.size() || lines.stream().anyMatch(i -> i < 0)))
            throw new IOException("lines.json ↔ quartets.quartets");
        if (source != null && !lines.isEmpty()) {
            int count = source.split("\n", -1).length;
            if (lines.stream().anyMatch(i -> i > count)) throw new IOException("lines.json · " + count);
        }
        if (!statements.isEmpty() && errors.isEmpty()
                && (statements.size() != lines.size() || statements.stream().anyMatch(id -> id < 0)))
            throw new IOException("statements.json ↔ lines.json");
        Path log = folder.resolve("console.txt");
        String console = Files.exists(log) ? Files.readString(log) : "";
        return new RunResult(source, tokens, tables, errors.isEmpty() ? quads : List.of(), errors,
                console, String.valueOf(folder.getFileName()), reductions, tree, lines, statements, Files.exists(folder.resolve("tokens.json")));
    }

    private static void validateTree(SyntaxNode node, int depth, int[] lengths) throws IOException {
        if (node == null || node.label() == null || depth > 512) throw new IOException("tree.json · label / children");
        if (node.line() != null || node.col_start() != null || node.col_end() != null) {
            if (node.line() == null || node.col_start() == null || node.col_end() == null ||
                    node.line() < 1 || node.col_start() < 0 || node.col_end() <= node.col_start()
                    || lengths != null && (node.line() > lengths.length || node.col_end() > lengths[node.line() - 1]))
                throw new IOException("tree.json · line / col_start / col_end");
        }
        if (node.children() != null) for (var child : node.children()) validateTree(child, depth + 1, lengths);
    }

    private static void validateReports(String source, List<TokenRecord> tokens, List<ErrorRecord> errors,
                                        TablesRecord tables, SyntaxNode tree) throws IOException {
        // Columns are Python code points, including tabs as one character. Keep the final empty line for EOF.
        int[] lengths = source == null ? null : java.util.Arrays.stream(source.split("\n", -1))
                .mapToInt(s -> s.codePointCount(0, s.length())).toArray();
        if (tree != null) validateTree(tree, 0, lengths);
        int lastLine = 0, lastEnd = 0;
        for (int i = 0; i < tokens.size(); i++) {
            var t = tokens.get(i);
            String field = "tokens.json[" + i + "] · ";
            if (t.type() == null || t.type().isBlank() || t.value() == null) throw new IOException(field + "type / value");
            if (t.style() != null && !CompilerMetadata.STYLES.contains(t.style())) throw new IOException(field + "style");
            if (t.line() < 1 || t.line() < lastLine || t.line() == lastLine && t.col_start() < lastEnd
                    || t.col_start() < 0 || t.col_end() <= t.col_start()
                    || lengths != null && (t.line() > lengths.length || t.col_end() > lengths[t.line() - 1]))
                throw new IOException(field + "line / col_start / col_end");
            lastLine = t.line();
            lastEnd = t.col_end();
        }
        for (int i = 0; i < errors.size(); i++) {
            var e = errors.get(i);
            if (e.message() == null || e.message().isBlank() || e.line() < 0 || e.col() < 0
                    || e.col_end() != null && e.col_end() < e.col()
                    || lengths != null && e.line() > 0 && !"IR".equals(e.phase())
                    && (e.line() > lengths.length || (e.col_end() == null ? e.col() : e.col_end()) > lengths[e.line() - 1]))
                throw new IOException("errors.json[" + i + "] · message / line / col / col_end");
        }
        if (tables == null) return;
        if (tables.symbols() != null && tables.symbols().stream().anyMatch(s ->
                s == null || s.name() == null || s.type() == null))
            throw new IOException("tables.json · symbols.name / type");
        if (tables.records() != null && tables.records().stream().anyMatch(r ->
                r == null || r.name() == null || r.fields() == null
                || r.fields().stream().anyMatch(f -> f == null || f.name() == null || f.type() == null)))
            throw new IOException("tables.json · records.name / fields");
        if (tables.functions() != null && tables.functions().stream().anyMatch(f ->
                f == null || f.name() == null || f.returnType() == null))
            throw new IOException("tables.json · functions.name / returnType");
        if (tables.custom() != null) {
            for (var table : tables.custom()) {
                if (table == null || table.name() == null || table.name().isBlank()
                        || table.columns() == null || table.columns().isEmpty()
                        || table.columns().stream().anyMatch(c -> c == null || c.isBlank())
                        || table.rows() == null || table.rows().stream().anyMatch(r -> r == null || r.size() != table.columns().size()))
                    throw new IOException("tables.json · custom.name / columns / rows");
            }
        }
    }
}
