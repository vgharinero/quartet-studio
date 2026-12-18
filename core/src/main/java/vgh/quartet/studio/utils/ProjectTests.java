package vgh.quartet.studio.utils;

import com.google.gson.Gson;
import com.google.gson.JsonParser;
import vgh.quartet.studio.model.CompilerMetadata;
import vgh.quartet.studio.model.RunResult;
import vgh.quartet.studio.runtime.ExecutionContext;

import java.io.IOException;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/** Exercises the same compiler, output validation and interpreter as the editor. */
public final class ProjectTests {
    private ProjectTests() {}

    private record Case(String name, String source, boolean lexerOnly, List<String> tokenTypes,
                        List<String> errors, List<String> reductions, String output) {}
    public record Result(String name, String mismatch) {
        public boolean passed() { return mismatch == null; }
    }

    public static List<Result> run(CompilerMetadata compiler) throws IOException {
        return run(compiler, new RunEngine(), 10000);
    }

    public static List<Result> run(CompilerMetadata compiler, RunEngine engine, int limit) throws IOException {
        var path = compiler.rootDir().toPath().resolve("tests.json");
        var cases = new ArrayList<Case>();
        var gson = new Gson();
        var fields = Set.of("name", "source", "lexerOnly", "tokenTypes", "errors", "reductions", "output");
        try (var reader = Files.newBufferedReader(path)) {
            for (var json : JsonParser.parseReader(reader).getAsJsonArray()) {
                for (String key : json.getAsJsonObject().keySet()) {
                    if (!fields.contains(key)) throw new IOException("tests.json · " + key);
                }
                var c = gson.fromJson(json, Case.class);
                if (c.name() == null || c.name().isBlank() || c.source() == null)
                    throw new IOException("tests.json · name / source");
                cases.add(c);
            }
        } catch (RuntimeException e) {
            throw new IOException("tests.json · " + e.getMessage(), e);
        }
        if (cases.isEmpty()) throw new IOException("tests.json · []");
        var results = new ArrayList<Result>();
        for (var c : cases) {
            if (Thread.currentThread().isInterrupted()) throw new IOException("Interrupted");
            try {
                var run = engine.run(compiler, c.source(), c.lexerOnly());
                results.add(new Result(c.name(), compare(c, run, limit)));
            } catch (IOException | RuntimeException e) {
                results.add(new Result(c.name(), e.toString()));
            }
        }
        return results;
    }

    private static String compare(Case c, RunResult run, int limit) {
        var phases = run.errors().stream().map(RunResult.ErrorRecord::phase).toList();
        var expected = c.errors() == null ? List.of() : c.errors();
        if (phases.contains("exit")) return "exit · " + run.rawOutput();
        if (!expected.equals(phases)) return "errors · " + expected + " ≠ " + phases;
        if (c.tokenTypes() != null) {
            if (!run.tokensProvided()) return "tokens.json";
            var types = run.tokens().stream().map(RunResult.TokenRecord::type).toList();
            if (!c.tokenTypes().equals(types)) return "tokenTypes · " + c.tokenTypes() + " ≠ " + types;
        }
        if (c.reductions() != null && !c.reductions().equals(run.reductions()))
            return "reductions · " + c.reductions() + " ≠ " + run.reductions();
        if (c.output() != null) {
            if (run.quads().isEmpty()) return "quartets.quartets";
            var execution = new ExecutionContext(run.quads());
            var text = new StringBuilder();
            execution.setOut(text::append);
            for (int i = 0; i < limit && execution.hasNext(); i++) execution.step();
            if (execution.hasNext()) return "> " + limit;
            String actual = text.toString().replace("\r\n", "\n");
            if (!c.output().equals(actual)) return "output · " + c.output() + " ≠ " + actual;
        }
        return null;
    }
}
