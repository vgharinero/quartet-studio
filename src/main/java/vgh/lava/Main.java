package vgh.lava;

import java.io.IOException;
import java.util.logging.Logger;
import vgh.lava.ir.Quad;
import vgh.lava.runtime.ExecutionContext;
import vgh.lava.utils.FileLoader;

public class Main {

  private static final Logger logger = Logger.getLogger(Main.class.getName());

  static void main(String[] args) throws IOException {
    try (var lines = FileLoader.lazyResource("/examples/ex1")) {
      var quads = lines.map(Quad::of).toList();
      javax.swing.SwingUtilities.invokeLater(() -> {
          InterpreterVisualizer visualizer = new InterpreterVisualizer(quads);
          visualizer.setVisible(true);
      });
    } catch (Exception e) {
      logger.severe("Something failed while interpreting the ex1, please review logs above");
      e.printStackTrace();
    }
  }
}
