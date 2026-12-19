package vgh.quartet.studio.ui;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import org.junit.jupiter.api.io.TempDir;
import vgh.quartet.studio.utils.CompilerRegistry;
import vgh.quartet.studio.utils.RunEngine;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Locale;

import static org.junit.jupiter.api.Assertions.*;

class ProjectInspectorTest {
    @Test void entryComesFirstAndDependenciesStayHidden(@TempDir Path root) throws IOException {
        Path main = Files.writeString(root.resolve("main.py"), "raise RuntimeError()");
        Files.createFile(root.resolve("compiler.json"));
        Files.createFile(Files.createDirectory(root.resolve("src")).resolve("lexer.py"));
        for (String folder : List.of("venv", ".venv", "__pycache__", ".git")) {
            Files.createFile(Files.createDirectory(root.resolve(folder)).resolve("ignore.py"));
        }
        assertEquals(List.of(Path.of("main.py"), Path.of("compiler.json"), Path.of("src", "lexer.py")),
                ProjectInspector.projectFiles(root, main));
        assertEquals("raise RuntimeError()", ProjectInspector.read(root, Path.of("main.py")));
    }

    @Test void previewPreservesBrokenReportsAndRejectsOutsideFiles(@TempDir Path dir) throws IOException {
        Path root = Files.createDirectory(dir.resolve("run"));
        Files.createFile(dir.resolve("outside.py"));
        Files.writeString(root.resolve("errors.json"), "[{");
        assertEquals("[{", ProjectInspector.read(root, Path.of("errors.json")));
        assertThrows(IOException.class, () -> ProjectInspector.read(root, Path.of("..", "outside.py")));
    }

    @Test void projectGuidesFollowTheWorkspaceLanguage() throws IOException {
        var project = new CompilerRegistry().loadFromFolder(new StarterProjects().folder("first-lexer"));
        assertTrue(project.guideFor(Locale.forLanguageTag("es-ES")).contains("lexer.py"));
        assertTrue(project.guideFor(Locale.ENGLISH).contains("lexer.py"));
        assertNotEquals(project.guideFor(Locale.ENGLISH), project.guideFor(Locale.forLanguageTag("es")));
        assertEquals(project.guideFor(Locale.ENGLISH), project.guideFor(Locale.FRENCH));
    }

    @Test @EnabledIfSystemProperty(named = "ply", matches = "true")
    void lexicalFailureStillExposesInvocationAndFiles() throws IOException {
        var root = new StarterProjects().folder("regex");
        var project = new CompilerRegistry().loadFromFolder(root);
        var engine = new RunEngine();
        String source = "WORD = [a-z]+\n---\nx@";
        assertTrue(engine.run(project, source).hasErrors());
        var last = engine.invocation();
        assertEquals(1, last.exitCode());
        assertEquals(root.toRealPath(), last.directory().toRealPath());
        Path input = last.output().resolve("source.mini");
        assertEquals(List.of(input.toString(), "--out", last.output().toString()), last.arguments().subList(2, 5));
        assertEquals(source, Files.readString(input));
        for (var file : List.of("errors.json", "tokens.json", "console.txt"))
            assertTrue(Files.isRegularFile(last.output().resolve(file)));
    }
}
