package vgh.quartet.studio.utils;

import java.io.*;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Objects;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.stream.Stream;

public final class FileLoader {

  private static final Logger logger = Logger.getLogger(FileLoader.class.getName());

  private FileLoader() {}

  public static Stream<String> lazyResource(String path) throws IOException {
    return lazyResource(path, StandardCharsets.UTF_8);
  }

  public static Stream<String> lazyResource(String path, Charset charset) throws IOException {
    Objects.requireNonNull(path, "'path' must not be null");
    Objects.requireNonNull(charset, "'charset' must not be null");

    logger.log(Level.INFO, "Loading resource {0} with charset={1}", new Object[] {path, charset});

    var is = FileLoader.class.getResourceAsStream(path);
    if (is == null) {
      logger.severe(String.format("Resource not found %s", path));
      throw new FileNotFoundException();
    }

    var reader = new BufferedReader(new InputStreamReader(is, charset));
    return reader.lines().onClose(() -> close(reader, path));
  }

  public static List<String> resource(String path) throws IOException {
    return resource(path, StandardCharsets.UTF_8);
  }

  public static List<String> resource(String path, Charset charset) throws IOException {
    try (Stream<String> lines = lazyResource(path, charset)) {
      return lines.toList();
    }
  }

  public static Stream<String> lazyFile(Path path) throws IOException {
    return lazyFile(path, StandardCharsets.UTF_8);
  }

  @SuppressWarnings("resource")
  public static Stream<String> lazyFile(Path path, Charset charset) throws IOException {
    Objects.requireNonNull(path, "'path' must not be null");
    Objects.requireNonNull(charset, "'charset' must not be null");

    logger.log(Level.INFO, "Loading file {0} with charset={1}", new Object[] {path, charset});

    if (!Files.exists(path)) {
      logger.severe(String.format("File not found %s", path.toAbsolutePath()));
      throw new FileNotFoundException();
    }

    return Files.lines(path, charset)
        .onClose(() -> logger.log(Level.FINE, "Closed file stream {0}", path.toAbsolutePath()));
  }

  public static List<String> file(Path path) throws IOException {
    return file(path, StandardCharsets.UTF_8);
  }

  public static List<String> file(Path path, Charset charset) throws IOException {
    try (var lines = lazyFile(path, charset)) {
      return lines.toList();
    }
  }

  private static void close(BufferedReader reader, String source) {
    try {
      reader.close();
      logger.log(Level.FINE, "Closed resource stream {0}", source);
    } catch (IOException e) {
      logger.log(
          Level.WARNING, "Failed to close resource {0} because {1}", new Object[] {source, e});
      throw new UncheckedIOException(e);
    }
  }
}
