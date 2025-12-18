import java.io.IOException;
import java.util.logging.Logger;
import utils.FileLoader;

public class Main {

  private static final Logger logger = Logger.getLogger(Main.class.getName());

  static void main(String[] args) throws IOException {
    try (var lines = FileLoader.lazyResource("/examples/quads")) {
      lines.forEach(logger::info);
    }
  }
}
