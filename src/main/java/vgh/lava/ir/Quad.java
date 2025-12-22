package vgh.lava.ir;

import java.util.Arrays;
import java.util.logging.Level;
import java.util.logging.Logger;
import vgh.lava.instruction.Instruction;
import vgh.lava.runtime.value.*;
import vgh.lava.utils.Parser;

public record Quad(Instruction instruction, Value arg1, Value arg2, RefValue output) {

  private static final Logger logger = Logger.getLogger(Quad.class.getName());

  public static Quad of(String line) {
    var parts = line.split(",", -1);
    if (parts.length != 4) {
      logger.severe("Expected 4 fields");
      throw new IllegalArgumentException();
    }

    Instruction instruction;
    try {
      instruction = Instruction.valueOf(parts[0]);
    } catch (IllegalArgumentException e) {
      logger.severe("Unknown instruction: " + parts[0]);
      throw new IllegalArgumentException();
    }

    var values = Arrays.stream(parts, 1, parts.length).map(Quad::parseValue).toList();
    instruction.validate(values);

    if (values.getLast() instanceof RefValue output) {
      logger.log(Level.FINE, "Quad for {0} processed, with {1} and {2} to out in {3}", values);
      return new Quad(instruction, values.get(0), values.get(1), output);
    }

    logger.severe("4th field is not ref value");
    throw new IllegalArgumentException();
  }

  static Value parseValue(String s) {
    return switch (s) {
      case "_" -> EmptyValue.INSTANCE;
      case "true", "false" -> new BoolValue(Boolean.parseBoolean(s));
      case null -> throw new IllegalArgumentException();
      default -> {
        if (s.startsWith("'") && s.endsWith("'")) {
          yield new CharValue(Parser.parseChar(s));
        }
        try {
          double number = Double.parseDouble(s);
          if (s.contains(".")) {
            yield new FloatValue(number);
          }
          yield new IntValue((int) number);
        } catch (NumberFormatException e) {
          yield new RefValue(s);
        }
      }
    };
  }
}
