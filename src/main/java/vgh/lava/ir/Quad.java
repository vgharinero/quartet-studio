package vgh.lava.ir;

import java.util.logging.Level;
import java.util.logging.Logger;
import vgh.lava.instruction.Instruction;
import vgh.lava.runtime.ExecutionContext;
import vgh.lava.runtime.value.BoolValue;
import vgh.lava.runtime.value.CharValue;
import vgh.lava.runtime.value.EmptyValue;
import vgh.lava.runtime.value.FloatValue;
import vgh.lava.runtime.value.IntValue;
import vgh.lava.runtime.value.RefValue;
import vgh.lava.runtime.value.Value;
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

    var arg1 = parseValue(parts[1]);
    var arg2 = parseValue(parts[2]);
    var maybeOutput = parseValue(parts[3]);
    instruction.validate(arg1, arg2, maybeOutput);

    if (maybeOutput instanceof RefValue output) {
      logger.log(
          Level.FINE,
          "Quad for {0} processed, with {1} and {2} to out in {3}",
          new Object[] {instruction, arg1, arg2, output});
      return new Quad(instruction, arg1, arg2, output);
    }

    logger.severe("4th field is not ref value");
    throw new IllegalArgumentException();
  }

  public void execute(ExecutionContext ctx) {
    instruction.execute(ctx, this);
  }

  static Value parseValue(String s) {
    if (s == null || s.isEmpty()) {
      logger.log(Level.SEVERE, "Quad value is empty or null: {0}", s);
      throw new IllegalArgumentException("Value is empty or null");
    }

    return switch (s) {
      case "_" -> EmptyValue.INSTANCE;
      case "true", "false" -> new BoolValue(Boolean.parseBoolean(s));
      default -> {
        if (s.startsWith("'") && s.endsWith("'")) {
          yield new CharValue(Parser.character(s));
        }
        try {
          double number = Double.parseDouble(s);
          if (s.contains(".")) yield new FloatValue(number);
          yield new IntValue((int) number);
        } catch (NumberFormatException e) {
          yield RefValue.fromRaw(s);
        }
      }
    };
  }
}
