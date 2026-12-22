package vgh.quartet.studio.ui;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import vgh.quartet.studio.model.RunResult.TokenRecord;
import vgh.quartet.studio.utils.CompilerRegistry;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Locale;
import java.util.PropertyResourceBundle;
import java.util.ResourceBundle;
import java.util.regex.MatchResult;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.*;

class ProjectWorkflowTest {
    private final ResourceBundle labels = ResourceBundle.getBundle("vgh.quartet.studio.ui.Messages", Locale.ENGLISH);

    @Test void bothLanguagesDefineTheSameLabelsAndPlaceholders() throws IOException {
        // Load both files directly so fallback to the English bundle cannot mask missing translations.
        try (var en = getClass().getResourceAsStream("Messages.properties");
             var es = getClass().getResourceAsStream("Messages_es.properties")) {
            var english = new PropertyResourceBundle(en);
            var spanish = new PropertyResourceBundle(es);
            assertEquals(english.keySet(), spanish.keySet());
            var placeholder = Pattern.compile("\\{\\w+}");
            for (String key : english.keySet()) {
                var source = english.getString(key);
                var translation = spanish.getString(key);
                assertFalse(source.isBlank() || translation.isBlank(), key);
                assertEquals(placeholder.matcher(source).results().map(MatchResult::group).sorted().toList(),
                        placeholder.matcher(translation).results().map(MatchResult::group).sorted().toList(), key);
            }
        }
    }

    @Test void startersIncludeTheirOwnCompilerAndSource() throws IOException {
        var starters = new StarterProjects();
        for (String name : List.of("prefix", "lava")) {
            Path folder = starters.folder(name);
            var compiler = new CompilerRegistry().loadFromFolder(folder);
            assertNotNull(compiler);
            assertEquals(List.of(name), compiler.extensions());
            assertFalse(Files.readString(folder.resolve("example." + name)).isBlank());
            assertTrue(Files.isRegularFile(folder.resolve("quartet_studio/__init__.py")));
            assertTrue(Files.isRegularFile(folder.resolve("quartet_studio/analysis.py")));
            assertEquals(folder, starters.folder(name));
        }
        assertTrue(Files.exists(starters.folder("lava").resolve("lexer.py")));
        assertTrue(Files.exists(starters.folder("lava").resolve("parser.py")));
    }

    @Test void projectAndSourceFilters(@TempDir Path folder) throws IOException {
        assertEquals(List.of("compiler.json"), ProjectFiles.manifest(labels)
                .getExtensionFilters().getFirst().getExtensions());
        Files.createFile(folder.resolve("main.py"));
        Path manifest = folder.resolve("compiler.json");
        Files.writeString(manifest, """
                {"name":"Course","language":"Mini","extensions":[".mini","mn","mini"]}
                """);
        var registry = new CompilerRegistry();
        var compiler = registry.loadFromFolder(folder);
        var chooser = ProjectFiles.source(labels, compiler, false);
        assertEquals(List.of("*.mini", "*.mn"), chooser.getSelectedExtensionFilter().getExtensions());
        assertEquals(List.of("*"), chooser.getExtensionFilters().getLast().getExtensions());
        assertEquals(List.of("*.quartets"), ProjectFiles.source(labels, compiler, true)
                .getSelectedExtensionFilter().getExtensions());
        assertEquals(List.of("*.quartets"), ProjectFiles.source(labels, null, true)
                .getSelectedExtensionFilter().getExtensions());
        Files.writeString(manifest, """
                {"name":"Course","language":"Mini"}
                """);
        assertEquals(List.of("mini"), registry.loadFromFolder(folder).extensions());
        Files.writeString(manifest, """
                {"name":"Course","language":"Mini","extensions":["../*"]}
                """);
        assertNull(registry.loadFromFolder(folder));
    }

    @Test void tokenColumnsIdentifyTheExactOccurrence() {
        String line = "x 💡 x + 100";
        var second = MainController.tokenRange(line, new TokenRecord("ID", "x", 2, 4, 5));
        assertEquals(5, second.getStart());
        assertEquals("x", line.substring(second.getStart(), second.getEnd()));
        var number = MainController.tokenRange(line, new TokenRecord("INT", "100", 2, 8, 11));
        assertEquals("100", line.substring(number.getStart(), number.getEnd()));
        assertNull(MainController.tokenRange(line, new TokenRecord("ID", "x", 2, -1, 0)));
        assertNull(MainController.tokenRange(line, new TokenRecord("ID", "x", 2, 0, 0)));
        assertNull(MainController.tokenRange(line, new TokenRecord("ID", "x", 2, 4, 12)));
    }
}
