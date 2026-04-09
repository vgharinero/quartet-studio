package vgh.quartet.studio.utils;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import vgh.quartet.studio.ir.Quad;
import vgh.quartet.studio.model.CompilerMetadata;
import vgh.quartet.studio.model.RunResult;

import java.io.*;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.TimeUnit;

/** Handles subprocess execution and output parsing for compilers. */
public class RunEngine {

    private static final Gson gson = new Gson();
    private static final DateTimeFormatter ID_FORMAT = DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss");

    private String pythonPath = "python"; // Default fallback

    public RunEngine() {
        this.pythonPath = discoverPython();
    }

    public void setPythonPath(String path) {
        this.pythonPath = path;
    }

    public RunResult run(CompilerMetadata compiler, String sourceCode) throws IOException {
        String runId = LocalDateTime.now().format(ID_FORMAT);
        Path historyRoot = Path.of(System.getProperty("user.home"), ".quartet-studio", "history", compiler.name(), runId);
        Files.createDirectories(historyRoot);

        // 1. Write source to file
        Path sourceFile = historyRoot.resolve("source." + compiler.language().toLowerCase());
        Files.writeString(sourceFile, sourceCode);

        // 2. Prepare command
        List<String> cmd = new ArrayList<>();
        cmd.add(pythonPath);
        cmd.add(compiler.getAbsoluteEntryPoint().getAbsolutePath());
        cmd.add(sourceFile.toAbsolutePath().toString());
        cmd.add("--out");
        cmd.add(historyRoot.toAbsolutePath().toString());

        // 3. Execute
        ProcessBuilder pb = new ProcessBuilder(cmd);
        pb.directory(compiler.rootDir());
        pb.redirectErrorStream(true);
        
        Process process = pb.start();
        StringBuilder output = new StringBuilder();
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(process.getInputStream()))) {
            String line;
            while ((line = reader.readLine()) != null) {
                output.append(line).append("\n");
            }
        }

        try {
            process.waitFor(10, TimeUnit.SECONDS);
        } catch (InterruptedException e) {
            process.destroyForcibly();
            throw new IOException("Compiler timed out after 10 seconds");
        }

        // 4. Parse output files
        List<RunResult.TokenRecord> tokens = parseJson(historyRoot.resolve("tokens.json"), new TypeToken<List<RunResult.TokenRecord>>() {});
        RunResult.TablesRecord tables = parseJson(historyRoot.resolve("tables.json"), new TypeToken<RunResult.TablesRecord>() {});
        List<RunResult.ErrorRecord> errors = parseJson(historyRoot.resolve("errors.json"), new TypeToken<List<RunResult.ErrorRecord>>() {});
        
        List<Quad> quads = new ArrayList<>();
        Path qPath = historyRoot.resolve("quartets.quartets");
        if (Files.exists(qPath)) {
            for (String line : Files.readAllLines(qPath)) {
                if (!line.trim().isEmpty()) {
                    try {
                        quads.add(Quad.of(line.trim()));
                    } catch (Exception ignored) {
                        // Partially malformed quads are skipped
                    }
                }
            }
        }

        return new RunResult(sourceCode, tokens, tables, quads, errors, output.toString(), runId);
    }

    private <T> T parseJson(Path path, TypeToken<T> typeToken) {
        if (!Files.exists(path)) return null;
        try (Reader r = Files.newBufferedReader(path)) {
            return gson.fromJson(r, typeToken.getType());
        } catch (Exception e) {
            return null;
        }
    }

    private String discoverPython() {
        String[] probes = {"python3", "python", "py"};
        for (String p : probes) {
            try {
                Process proc = new ProcessBuilder(p, "--version").start();
                if (proc.waitFor(1, TimeUnit.SECONDS) && proc.exitValue() == 0) {
                    return p;
                }
            } catch (Exception ignored) {}
        }
        return "python"; // Fallback
    }
}
