package vgh.quartet.studio.model;

import java.io.File;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/** Represents a loaded compiler plugin. */
public record CompilerMetadata(
    String name,
    String language,
    String version,
    String author,
    String entryPoint,
    File rootDir,
    List<String> keywords,
    List<String> extensions,
    Map<String, String> tokenStyles,
    boolean supportsLexer,
    List<String> requiredOutputs,
    Map<String, String> guide
) {
    public static final Set<String> STYLES = Set.of("keyword", "identifier", "number", "string",
            "operator", "punctuation", "comment", "type", "literal");
    private static final Set<String> OUTPUTS = Set.of("tokens.json", "tree.json", "reductions.json",
            "tables.json", "quartets.quartets", "lines.json", "statements.json");

    public CompilerMetadata {
        guide = guide == null ? Map.of() : Map.copyOf(guide);
        tokenStyles = tokenStyles == null ? Map.of() : Map.copyOf(tokenStyles);
        requiredOutputs = requiredOutputs == null ? List.of() : List.copyOf(requiredOutputs);
        if (!STYLES.containsAll(tokenStyles.values())) throw new IllegalArgumentException("tokenStyles");
        if (!OUTPUTS.containsAll(requiredOutputs)) throw new IllegalArgumentException("requiredOutputs");
        keywords = keywords == null ? List.of() : List.copyOf(keywords);
        if (extensions == null || extensions.isEmpty()) {
            extensions = List.of(language.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9_-]", "_"));
        } else {
            extensions = extensions.stream().map(CompilerMetadata::extension).distinct().toList();
        }
    }

    private static String extension(String suffix) {
        String value = suffix.startsWith(".") ? suffix.substring(1) : suffix;
        if (!value.matches("[a-zA-Z0-9_-]+(?:\\.[a-zA-Z0-9_-]+)*")) {
            throw new IllegalArgumentException("Invalid source extension: " + suffix);
        }
        return value;
    }

    public CompilerMetadata(String name, String language, String version, String author, String entryPoint,
                            File rootDir, List<String> keywords, List<String> extensions) {
        this(name, language, version, author, entryPoint, rootDir, keywords, extensions, Map.of(), false, List.of(), Map.of());
    }

    public CompilerMetadata(String name, String language, String version, String author, String entryPoint,
                            File rootDir, List<String> keywords) {
        this(name, language, version, author, entryPoint, rootDir, keywords, List.of());
    }

    public CompilerMetadata(String name, String language, String version, String author, String entryPoint, File rootDir) {
        this(name, language, version, author, entryPoint, rootDir, List.of());
    }

    public String guideFor(Locale locale) {
        return guide.getOrDefault(locale.getLanguage(), guide.getOrDefault("en", ""));
    }

    public File getAbsoluteEntryPoint() {
        return new File(rootDir, entryPoint);
    }

    @Override
    public String toString() {
        return name + " (" + language + " " + version + ")";
    }
}
