package intermediate_representation;

import instruction.Instruction;
import java.util.logging.Level;
import java.util.logging.Logger;
import runtime.value.*;

public record Quad(Instruction instruction, Value arg1, Value arg2, RefValue output) {

  private static final Logger logger = Logger.getLogger(Quad.class.getName());

  public static Quad of(String line) {
    var parts = line.split(",", -1);
    if (parts.length != 4) {
      logger.severe("Expected 4 fields");
      throw new IllegalArgumentException("Missing fields");
    }

    Instruction instruction;
    try {
      instruction = Instruction.valueOf(parts[0]);
    } catch (IllegalArgumentException e) {
      logger.severe("Unknown operation: " + parts[0]);
      throw new IllegalArgumentException();
    }

    String[] args = {parts[1], parts[2], parts[3]};
    instruction.validate(args);

    logger.log(Level.FINE, "{0} loaded", line);
    return new Quad(instruction, parts[1], parts[2], parts[3]);
  }

  public Value parseArgument(String s) {
    if (s.equals("true") || s.equals("false")) {
      return new BoolValue(Boolean.parseBoolean(s));
    }
    if (s.startsWith("'")) {
      return new CharValue(s.charAt(1));
    }
    if (s.contains(".")) {
      return new FloatValue(Double.parseDouble(s));
    }
    return new IntValue(Integer.parseInt(s));
  }
}
