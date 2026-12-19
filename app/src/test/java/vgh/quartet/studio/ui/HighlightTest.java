package vgh.quartet.studio.ui;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import org.junit.jupiter.api.condition.EnabledOnOs;
import org.junit.jupiter.api.condition.OS;
import org.junit.jupiter.api.io.TempDir;
import vgh.quartet.studio.utils.*;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class HighlightTest {
    @TempDir Path folder;

    @Test void tokenStylesSurviveOverlappingDiagnostics() throws IOException {
        Files.writeString(folder.resolve("tokens.json"), """
            [{"type":"NUMBER","value":"255","line":2,"col_start":2,"col_end":6,"style":"number","rule":"0x[A-F]+"}]
            """);
        Files.writeString(folder.resolve("errors.json"), """
            [{"phase":"syntax","line":2,"col":3,"message":"unexpected"},
             {"phase":"semantic","line":2,"col":4,"col_end":6,"message":"suffix"}]
            """);
        String source = "a\n💡 0xFF";
        var result = ResultLoader.load(folder, source, 1);
        var h = new SourceHighlights(result, null);
        assertEquals(5, h.range(result.errors().getFirst()).getStart());
        assertEquals(9, h.range(result.errors().getFirst()).getEnd());
        assertEquals(7, h.range(result.errors().getLast()).getStart());
        assertTrue(h.hint(7).contains("0x[A-F]+"));
        assertEquals("unexpected\nsuffix", h.gutter(2));
        assertEquals(source.length(), h.spans().length());
        assertTrue(h.spans().getStyleSpan(1).getStyle().containsAll(List.of("number", "source-error")));
    }

    @Test void eofOnEmptyLineUsesGutterAndCaret() throws IOException {
        Files.writeString(folder.resolve("errors.json"), """
            [{"phase":"syntax","line":2,"col":0,"message":"EOF"}]
            """);
        var r = ResultLoader.load(folder, "+ 1\n", 1);
        var h = new SourceHighlights(r, null);
        assertEquals(0, h.range(r.errors().getFirst()).getLength());
        assertEquals(4, h.range(r.errors().getFirst()).getStart());
        assertEquals("EOF", h.gutter(2));
    }

    @Test void rejectInvalidPositionsAndStyles() throws IOException {
        Path tokens = folder.resolve("tokens.json");
        Files.writeString(tokens, """
            [{"type":"X","value":"a","line":1,"col_start":0,"col_end":2}]
            """);
        assertThrows(IOException.class, () -> ResultLoader.load(folder, "a", 0));
        Files.writeString(tokens, """
            [{"type":"X","value":"a","line":1,"col_start":0,"col_end":1,"style":"source-error"}]
            """);
        assertThrows(IOException.class, () -> ResultLoader.load(folder, "a", 0));
    }

    @Test void rejectUnknownProtocol() throws IOException {
        Files.createFile(folder.resolve("main.py"));
        Files.writeString(folder.resolve("compiler.json"), """
            {"protocolVersion":2,"name":"Lab","language":"Mini"}
            """);
        assertTrue(assertThrows(IOException.class, () -> new CompilerRegistry().readProject(folder))
                .getMessage().contains("protocolVersion"));
    }

    @Test @EnabledIfSystemProperty(named = "ply", matches = "true")
    void bundledSuitesExerciseAllStages() throws IOException {
        var starters = new StarterProjects();
        for (String name : List.of("first-lexer", "regex", "prefix", "lava")) {
            var project = new CompilerRegistry().readProject(starters.folder(name));
            var results = ProjectTests.run(project);
            assertEquals(3, results.size());
            results.forEach(r -> assertTrue(r.passed(), r.toString()));
        }
    }

    @Test @EnabledIfSystemProperty(named = "ply", matches = "true")
    void firstLexerKeepsTheOriginalWidthAndRecoversAfterAnError() throws IOException {
        var project = new CompilerRegistry().readProject(new StarterProjects().folder("first-lexer"));
        var result = new RunEngine().run(project, "score2 = 007 @ 1");
        var number = result.tokens().get(2);
        assertEquals("7", number.value());
        assertEquals(9, number.col_start());
        assertEquals(12, number.col_end());
        assertEquals("lexical", result.errors().getFirst().phase());
        assertEquals(13, result.errors().getFirst().col());
        assertEquals("1", result.tokens().getLast().value());
    }

    @Test @EnabledIfSystemProperty(named = "ply", matches = "true")
    void calcStagesKeepTheSameSourceAndOnlyEmitCodeAfterChecks() throws IOException {
        var project = new CompilerRegistry().readProject(new StarterProjects().folder("first-lexer"));
        var engine = new RunEngine();
        String source = "score = 42\nscore2 = score + 1\n";
        var parsed = engine.run(project, source, false, List.of("--stage", "parser"));
        assertNotNull(parsed.tree());
        assertFalse(parsed.reductions().isEmpty());
        assertNull(parsed.tables());
        var checked = engine.run(project, source, false, List.of("--stage", "semantics"));
        assertEquals(2, checked.tables().symbols().size());
        assertTrue(checked.quads().isEmpty());
        var code = List.of("--stage", "codegen");
        var invalid = engine.run(project, "score2 = score + 1", false, code);
        assertEquals("semantic", invalid.errors().getFirst().phase());
        assertEquals(9, invalid.errors().getFirst().col());
        assertTrue(invalid.quads().isEmpty());
        assertEquals("syntax", engine.run(project, "x =", false, code).errors().getFirst().phase());
        var run = engine.run(project, source, false, code);
        assertEquals(List.of(1, 2, 2, 2), run.sourceLines());
        assertEquals(run.sourceLines(), run.statements());
        var execution = new vgh.quartet.studio.runtime.ExecutionContext(run.quads());
        var output = new StringBuilder();
        execution.setOut(output::append);
        for (int i = 0; i < 4; i++) execution.step();
        assertEquals("43", output.toString().strip());
    }

    @Test @EnabledOnOs({OS.LINUX, OS.MAC})
    void executableProjectUsesTheFileProtocolWithoutPython() throws IOException {
        Files.writeString(folder.resolve("compiler.json"), """
            {"name":"Lab","language":"Calc","entry":"scan","requiredOutputs":["tokens.json"]}
            """);
        var executable = Files.writeString(folder.resolve("scan"), """
            #!/bin/sh
            test "$2" = --out && test -f "$1" || exit 1
            printf '[]' > "$3/tokens.json"
            """);
        assertTrue(executable.toFile().setExecutable(true));
        var engine = new RunEngine();
        engine.setPythonPath(folder.resolve("missing-python").toString());
        var result = engine.run(new CompilerRegistry().readProject(folder), "");
        assertFalse(result.hasErrors());
        assertTrue(result.tokensProvided());
    }

    @Test @EnabledIfSystemProperty(named = "ply", matches = "true")
    void silentSuccessVersusMissingOutput() throws IOException {
        Files.writeString(folder.resolve("main.py"), "pass");
        Path manifest = folder.resolve("compiler.json");
        Files.writeString(manifest, """
            {"name":"Lab","language":"Mini","requiredOutputs":["tokens.json"]}
            """);
        var registry = new CompilerRegistry();
        var engine = new RunEngine();
        assertTrue(assertThrows(IOException.class, () -> engine.run(registry.readProject(folder), ""))
                .getMessage().contains("tokens.json"));
        Files.writeString(manifest, """
            {"name":"Lab","language":"Mini"}
            """);
        assertFalse(engine.run(registry.readProject(folder), "").hasErrors());
    }
}
