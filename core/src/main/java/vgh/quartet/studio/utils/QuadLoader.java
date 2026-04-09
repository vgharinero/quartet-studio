package vgh.quartet.studio.utils;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import vgh.quartet.studio.ir.Quad;

public final class QuadLoader {

  private QuadLoader() {}

  public sealed interface LoadResult {
    record Success(List<Quad> quads) implements LoadResult {}
    record Failure(List<ParseError> errors) implements LoadResult {}
  }

  public record ParseError(int lineNumber, String rawLine, String message) {
    @Override
    public String toString() {
      return "Line " + lineNumber + ": " + message + "\n  >> " + rawLine;
    }
  }

  /**
   * Returns all bundled example names (without extension) by reading
   * /examples/index.txt — works both from the IDE classpath and inside a JAR.
   */
  public static List<String> listBundledExamples() throws IOException {
    InputStream is = QuadLoader.class.getResourceAsStream("/examples/index.txt");
    if (is == null) throw new IOException("Could not find /examples/index.txt on classpath");
    try (var reader = new BufferedReader(new InputStreamReader(is))) {
      return reader.lines()
              .map(String::strip)
              .filter(l -> !l.isBlank() && l.endsWith(".quartets"))
              .map(l -> l.substring(0, l.length() - ".quartets".length())) // strip extension for display
              .toList();
    }
  }

  /** Load quads from a classpath resource (e.g. "/examples/ex1.quartets"). */
  public static LoadResult fromResource(String resourcePath) throws IOException {
    try (var lines = FileLoader.lazyResource(resourcePath)) {
      return parseLines(lines.toList());
    }
  }

  /** Load quads from an arbitrary file on disk. */
  public static LoadResult fromFile(Path path) throws IOException {
    try (var lines = FileLoader.lazyFile(path)) {
      return parseLines(lines.toList());
    }
  }

  private static LoadResult parseLines(List<String> rawLines) {
    var quads = new ArrayList<Quad>();
    var errors = new ArrayList<ParseError>();

    for (int i = 0; i < rawLines.size(); i++) {
      String line = rawLines.get(i).trim();
      if (line.isBlank()) continue;

      try {
        quads.add(Quad.of(line));
      } catch (Exception e) {
        String msg = e.getMessage() != null ? e.getMessage() : e.getClass().getSimpleName();
        errors.add(new ParseError(i + 1, line, msg));
      }
    }

    return errors.isEmpty()
            ? new LoadResult.Success(quads)
            : new LoadResult.Failure(errors);
  }
}
