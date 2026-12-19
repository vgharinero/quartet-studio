package vgh.quartet.studio.utils;

import vgh.quartet.studio.model.CompilerMetadata;
import vgh.quartet.studio.model.RunResult;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;

/** Runs a trusted local project in place. Each invocation has its own output directory. */
public class RunEngine {
    public static final class LaunchFailure extends IOException {
        private LaunchFailure(IOException e) { super(e.getMessage(), e); }
    }

    /** Captured before starting the process, so launch and output failures are inspectable too. */
    public record Invocation(List<String> arguments, Path directory, Path output, Integer exitCode) {
        public Invocation {
            arguments = List.copyOf(arguments);
        }
    }

    private Invocation invocation;
    private int timeoutSeconds = 10;

    public static final class CompileTimeout extends IOException {
        CompileTimeout(int seconds) { super("Timeout (" + seconds + " s)"); }
    }

    public void setTimeoutSeconds(int seconds) {
        if (seconds < 1 || seconds > 300) throw new IllegalArgumentException("timeoutSeconds");
        timeoutSeconds = seconds;
    }

    public Invocation invocation() { return invocation; }

    private String pythonPath = System.getenv("QUARTET_PYTHON");

    public void setPythonPath(String path) {
        pythonPath = path;
    }

    private String python(Path folder) {
        if (pythonPath != null && !pythonPath.isBlank()) return pythonPath;
        for (String path : List.of(".venv/bin/python", ".venv/Scripts/python.exe")) {
            Path local = folder.resolve(path);
            if (Files.isExecutable(local)) return local.toAbsolutePath().toString();
        }
        return System.getProperty("os.name").startsWith("Windows") ? "python" : "python3";
    }

    public RunResult run(CompilerMetadata compiler, String sourceCode) throws IOException {
        return run(compiler, sourceCode, false);
    }

    public RunResult run(CompilerMetadata compiler, String sourceCode, boolean lexerOnly) throws IOException {
        return run(compiler, sourceCode, lexerOnly, List.of());
    }

    /** Only the bundled teaching examples supply extra arguments. */
    public RunResult run(CompilerMetadata compiler, String sourceCode, boolean lexerOnly, List<String> arguments) throws IOException {
        invocation = null;
        if (lexerOnly && !compiler.supportsLexer()) throw new IOException("compiler.json · supportsLexer");
        Path history = Path.of(System.getProperty("user.home"), ".quartet-studio", "history");
        Files.createDirectories(history);
        Path out = Files.createTempDirectory(history, "run-").toAbsolutePath();
        String extension = compiler.extensions().getFirst();
        Path source = Files.writeString(out.resolve("source." + extension), sourceCode);
        Path log = out.resolve("console.txt");
        List<String> command = new ArrayList<>();
        if (compiler.entryPoint().endsWith(".py")) command.add(python(compiler.rootDir().toPath()));
        command.add(compiler.getAbsoluteEntryPoint().getAbsolutePath());
        command.addAll(List.of(source.toString(), "--out", out.toString()));
        if (lexerOnly) command.add("--token");
        command.addAll(arguments);
        invocation = new Invocation(command, compiler.rootDir().toPath().toAbsolutePath(), out, null);
        ProcessBuilder builder = new ProcessBuilder(command).directory(compiler.rootDir())
                .redirectErrorStream(true).redirectOutput(log.toFile());
        builder.environment().put("PYTHONIOENCODING", "utf-8");
        builder.environment().put("PYTHONDONTWRITEBYTECODE", "1");
        Process process;
        try {
            process = builder.start();
        } catch (IOException e) {
            throw new LaunchFailure(e);
        }
        try {
            process.getOutputStream().close();
            if (!process.waitFor(timeoutSeconds, TimeUnit.SECONDS)) throw new CompileTimeout(timeoutSeconds);
            invocation = new Invocation(command, invocation.directory(), out, process.exitValue());
            var result = ResultLoader.load(out, sourceCode, process.exitValue());
            if (!result.hasErrors()) {
                var required = lexerOnly ? List.of("tokens.json") : compiler.requiredOutputs();
                for (String filename : required) {
                    if (!Files.isRegularFile(out.resolve(filename))) throw new IOException("requiredOutputs · " + filename);
                }
            }
            return result;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IOException("Interrupted", e);
        } finally {
            if (process.isAlive()) {
                process.descendants().forEach(ProcessHandle::destroyForcibly);
                process.destroyForcibly();
            }
        }
    }
}
