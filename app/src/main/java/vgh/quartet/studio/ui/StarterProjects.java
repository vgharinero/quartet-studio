package vgh.quartet.studio.ui;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** The launcher's examples are the ones shipped in the JAR, independent of the working directory. */
final class StarterProjects {
    private final Map<String, Path> folders = new HashMap<>();

    Path folder(String language) throws IOException {
        if (folders.containsKey(language)) return folders.get(language);
        List<String> files = switch (language) {
            case "first-lexer" -> List.of("compiler.json", "tests.json", "example.calc", "main.py", "lexer.py",
                    "grammar.py", "semantics.py", "codegen.py",
                    "quartet_studio/__init__.py", "quartet_studio/analysis.py");
            case "regex" -> List.of("compiler.json", "tests.json", "example.mini", "main.py",
                    "quartet_studio/__init__.py", "quartet_studio/analysis.py");
            case "prefix" -> List.of("compiler.json", "tests.json", "example.prefix", "main.py");
            case "lava" -> List.of("compiler.json", "tests.json", "example.lava", "main.py", "lexer.py", "parser.py");
            default -> throw new IllegalArgumentException(language);
        };
        Path dir = Files.createTempDirectory("quartet-" + language + "-");
        dir.toFile().deleteOnExit();
        for (String name : files) {
            String project = name.startsWith("quartet_studio/") ? "sdk" : language;
            String resource = "/starters/" + project + "/" + name;
            try (InputStream in = StarterProjects.class.getResourceAsStream(resource)) {
                if (in == null) throw new IOException(resource);
                Path file = dir.resolve(name);
                if (!Files.exists(file.getParent())) Files.createDirectory(file.getParent()).toFile().deleteOnExit();
                Files.copy(in, file);
                file.toFile().deleteOnExit();
            }
        }
        folders.put(language, dir);
        return dir;
    }
}
