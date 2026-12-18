package vgh.quartet.studio.utils;

import com.google.gson.Gson;
import com.google.gson.annotations.SerializedName;
import vgh.quartet.studio.model.CompilerMetadata;

import java.io.File;
import java.io.IOException;
import java.io.Reader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/** Handles discovery and registry of compiler plugins on disk. */
public class CompilerRegistry {

    private static final Gson gson = new Gson();
    private record Manifest(String name, String language, String version, String author,
                            @SerializedName(value = "entry", alternate = "entryPoint") String entry,
                            List<String> keywords, List<String> extensions, Integer protocolVersion,
                            Map<String, String> tokenStyles, boolean supportsLexer, List<String> requiredOutputs,
                            Map<String, String> guide) {}
    private final Path rootPath;

    public CompilerRegistry() {
        this.rootPath = Path.of(System.getProperty("user.home"), ".quartet-studio", "compilers");
        try {
            Files.createDirectories(rootPath);
        } catch (IOException ignored) {}
    }

    public List<CompilerMetadata> listCompilers() {
        if (!Files.exists(rootPath)) return List.of();
        
        try (Stream<Path> paths = Files.list(rootPath)) {
            return paths.filter(Files::isDirectory)
                    .map(this::loadFromFolder)
                    .filter(java.util.Objects::nonNull)
                    .collect(Collectors.toList());
        } catch (IOException e) {
            return List.of();
        }
    }

    public CompilerMetadata loadFromFolder(Path folder) {
        try {
            return readProject(folder);
        } catch (IOException e) {
            return null;
        }
    }

    public CompilerMetadata readProject(Path folder) throws IOException {
        Path jsonPath = folder.resolve("compiler.json");

        try (Reader r = Files.newBufferedReader(jsonPath)) {
            Manifest meta = gson.fromJson(r, Manifest.class);
            if (meta == null || meta.name() == null || meta.name().isBlank()
                    || meta.language() == null || meta.language().isBlank()) throw new IOException("compiler.json · name / language");
            if (meta.protocolVersion() != null && meta.protocolVersion() != 1)
                throw new IOException("compiler.json · protocolVersion " + meta.protocolVersion() + " (supported: 1)");
            String entry = meta.entry() == null ? "main.py" : meta.entry();
            Path script = folder.resolve(entry).toRealPath();
            if (!script.startsWith(folder.toRealPath()) || !Files.isRegularFile(script)) throw new IOException("compiler.json · entry: " + entry);
            return new CompilerMetadata(
                meta.name(),
                meta.language(),
                meta.version(),
                meta.author(),
                entry,
                folder.toFile(), meta.keywords(), meta.extensions(),
                meta.tokenStyles(), meta.supportsLexer(), meta.requiredOutputs(), meta.guide()
            );
        } catch (RuntimeException e) {
            throw new IOException("compiler.json · " + e.getMessage(), e);
        }
    }

    public void registerCompiler(File sourceFolder) throws IOException {
        CompilerMetadata meta = loadFromFolder(sourceFolder.toPath());
        if (meta == null) {
            throw new IOException("No valid compiler.json found in " + sourceFolder);
        }

        Path target = rootPath.resolve(sourceFolder.getName());
        if (!target.equals(sourceFolder.toPath())) {
            // If it's not already in the registry, we would ideally copy it.
            // For now, we'll just allow loading from anywhere if we track external paths,
            // but the requirement was "Proper folders for each compiler".
            // Let's assume we copy it to registry.
            copyFolder(sourceFolder.toPath(), target);
        }
    }

    private void copyFolder(Path src, Path dest) throws IOException {
        try (Stream<Path> stream = Files.walk(src)) {
            stream.forEach(source -> {
                try {
                    Path destination = dest.resolve(src.relativize(source));
                    if (Files.isDirectory(source)) {
                        Files.createDirectories(destination);
                    } else {
                        Files.copy(source, destination, java.nio.file.StandardCopyOption.REPLACE_EXISTING);
                    }
                } catch (IOException e) {
                    throw new RuntimeException(e);
                }
            });
        }
    }
}
