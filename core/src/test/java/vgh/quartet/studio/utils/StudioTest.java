package vgh.quartet.studio.utils;

import static org.junit.jupiter.api.Assertions.*;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import org.junit.jupiter.api.io.TempDir;
import vgh.quartet.studio.ir.Quad;
import vgh.quartet.studio.model.RunResult;
import vgh.quartet.studio.runtime.ExecutionContext;

class StudioTest {
    @TempDir Path folder;

    private String execute(List<Quad> code) {
        var ctx = new ExecutionContext(code);
        var output = new StringBuilder();
        ctx.setOut(output::append);
        for (int i = 0; i < 500 && ctx.hasNext(); i++) ctx.step();
        assertFalse(ctx.hasNext(), "Possible infinite loop");
        return output.toString().replace("\r\n", "\n");
    }

    @Test void bundledProgramsRun() throws IOException {
        for (String name : QuadLoader.listBundledExamples()) {
            var result = QuadLoader.fromResource("/examples/" + name + ".quartets");
            var program = assertInstanceOf(QuadLoader.LoadResult.Success.class, result);
            String actual = execute(program.quads());
            if (name.equals("loops")) assertEquals("5\n", actual);
            if (name.equals("planets")) assertEquals("'Y'\n", actual);
        }
    }

    @Test void returnDoesNotSkipPrint() {
        var result = ResultLoader.fromQuartets("""
                CALL,@L1,_,x
                PRINT,x,_,_
                JUMP,@L2,_,_
                LABEL,@L1,_,_
                RET,42,_,_
                LABEL,@L2,_,_
                """);
        assertEquals("42\n", execute(result.quads()));
    }

    @Test void badInstructionIsNeverSilentlySkipped() {
        var result = ResultLoader.fromQuartets("PRINT,1,_,_\n\nNOT_AN_OP,2,_,_\nPRINT,3,_,_");
        assertTrue(result.quads().isEmpty());
        assertEquals(3, result.errors().getFirst().line());
    }

    @Test void executionErrorsKeepTheirArgumentsWhenTranslated() {
        var code = ResultLoader.fromQuartets("PRINT,missing,_,_");
        var error = assertThrows(vgh.quartet.studio.runtime.ExecutionFault.class,
                () -> execute(code.quads()));
        assertEquals("Undefined reference missing", error.getMessage());
        assertEquals("Referencia sin definir missing", error.describe(java.util.Locale.forLanguageTag("es")));
    }

    @Test void lexerOnly() throws IOException {
        Files.writeString(folder.resolve("tokens.json"),
                "[{\"type\":\"ID\",\"value\":\"n\",\"line\":1,\"col_start\":0,\"col_end\":1}]");
        var result = ResultLoader.load(folder, null, 0);
        assertEquals("n", result.tokens().getFirst().value());
        assertTrue(result.quads().isEmpty());
        assertFalse(result.hasErrors());
    }

    @Test void badJsonOrStaleOutputBlocksExecution() throws IOException {
        Files.writeString(folder.resolve("quartets.quartets"), "PRINT,1,_,_");
        var result = ResultLoader.load(folder, null, 1);
        assertTrue(result.hasErrors());
        assertTrue(result.quads().isEmpty());
        Files.writeString(folder.resolve("lines.json"), "[1,2]");
        assertThrows(IOException.class, () -> ResultLoader.load(folder, null, 0));
        Files.writeString(folder.resolve("lines.json"), "[");
        assertThrows(IOException.class, () -> ResultLoader.load(folder, null, 0));
    }

    @Test void debugMapsRejectInvalidPositionsAndLengths() throws IOException {
        Files.writeString(folder.resolve("quartets.quartets"), "PRINT,1,_,_");
        Files.writeString(folder.resolve("lines.json"), "[1]");
        Files.writeString(folder.resolve("statements.json"), "[1,2]");
        assertThrows(IOException.class, () -> ResultLoader.load(folder, "x", 0));
        Files.writeString(folder.resolve("statements.json"), "[-1]");
        assertThrows(IOException.class, () -> ResultLoader.load(folder, "x", 0));
        Files.writeString(folder.resolve("statements.json"), "[1]");
        Files.writeString(folder.resolve("tree.json"), """
                {"label":"x","line":1,"col_start":0,"col_end":2}
                """);
        assertThrows(IOException.class, () -> ResultLoader.load(folder, "😀", 0));
        assertEquals(List.of(1), ResultLoader.load(folder, "xy", 0).statements());
        assertEquals(List.of(1), ResultLoader.load(folder, null, 0).statements());
    }

    private RunResult compile(String name, String source) throws IOException {
        Path root = Path.of("..", "compilers", name).toRealPath();
        var metadata = new CompilerRegistry().loadFromFolder(root);
        assertNotNull(metadata);
        return new RunEngine().run(metadata, source);
    }

    @Test @EnabledIfSystemProperty(named = "ply", matches = "true")
    void prefixParserWithoutIR() throws IOException {
        var r = compile("prefix", "+ 3 * 4 5");
        assertFalse(r.hasErrors(), r.rawOutput());
        assertEquals(5, r.tokens().size());
        assertEquals(5, r.reductions().size());
        var times = r.tree().children().get(1);
        assertEquals("*", times.label());
        assertEquals(1, times.line());
        assertEquals(4, times.col_start());
        assertEquals(5, times.col_end());
        assertTrue(r.quads().isEmpty());
        assertTrue(compile("prefix", "+ 1").hasErrors());
    }

    @Test @EnabledIfSystemProperty(named = "ply", matches = "true")
    void multipleStatementsOnOneLine() throws IOException {
        var r = compile("lava", "int x = 0; x = x + 1; print(x);");
        assertFalse(r.hasErrors(), r.rawOutput());
        assertEquals(List.of(1, 1, 1, 1), r.sourceLines());
        assertEquals(List.of(1, 2, 2, 3), r.statements());
    }

    @Test @EnabledIfSystemProperty(named = "ply", matches = "true")
    void lavaControlFlowAndDiagnostics() throws IOException {
        var r = compile("lava", """
                int x = 0;
                if (false) x = 99;
                print(x);
                while (x < 3) x = x + 1;
                print(x);
                do { x = x + 1; } while (x < 5);
                if (x == 5) print(5); else print(0);
                while (true) { if (true) break; }
                """);
        assertFalse(r.hasErrors(), r.rawOutput());
        assertEquals(r.quads().size(), r.sourceLines().size());
        assertEquals("0\n3\n5\n", execute(r.quads()));
        for (String code : List.of("int x = true;", "int x = ;", "int x = 1; #")) {
            var error = compile("lava", code);
            assertTrue(error.hasErrors());
            assertTrue(error.quads().isEmpty());
        }
    }
}
