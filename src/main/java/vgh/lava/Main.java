package vgh.lava;

import java.io.IOException;
import java.util.logging.Logger;
import vgh.lava.ir.Quad;
import vgh.lava.utils.FileLoader;

public class Main {

  private static final Logger logger = Logger.getLogger(Main.class.getName());

  static void main(String[] args) throws IOException {
    try (var lines = FileLoader.lazyResource("/examples/quads")) {
      var quads = lines.map(Quad::of).toList();
    } catch (Exception e) {
      logger.severe("Something failed while interpreting the quads, please review logs above");
    }
  }
}
