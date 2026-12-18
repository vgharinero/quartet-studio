package vgh.quartet.studio.ir;

import java.util.logging.Level;
import java.util.logging.Logger;
import vgh.quartet.studio.instruction.Instruction;
import vgh.quartet.studio.runtime.ExecutionContext;
import vgh.quartet.studio.runtime.value.BoolValue;
import vgh.quartet.studio.runtime.value.CharValue;
import vgh.quartet.studio.runtime.value.EmptyValue;
import vgh.quartet.studio.runtime.value.FloatValue;
import vgh.quartet.studio.runtime.value.IntValue;
import vgh.quartet.studio.runtime.value.RefValue;
import vgh.quartet.studio.runtime.value.Value;
import vgh.quartet.studio.utils.Parser;

public record Quad(Instruction instruction, Value arg1, Value arg2, Value output) {

  private static final Logger logger = Logger.getLogger(Quad.class.getName());

  public static Quad of(String line) {
    var parts = line.split(",", -1);
    if (parts.length != 4) {
      logger.severe("Expected 4 fields, got " + parts.length);
      throw new IllegalArgumentException("Expected 4 comma-separated fields, got " + parts.length);
    }

    Instruction instruction;
    try {
      instruction = Instruction.valueOf(parts[0]);
    } catch (IllegalArgumentException e) {
      logger.severe("Unknown instruction: " + parts[0]);
      throw new IllegalArgumentException("Unknown instruction: \"" + parts[0] + "\"");
    }

    var arg1 = parseValue(parts[1]);
    var arg2 = parseValue(parts[2]);
    var maybeOutput = parseValue(parts[3]);
    instruction.validate(arg1, arg2, maybeOutput);

    logger.log(
        Level.FINE,
        "Quad for {0} processed, with {1} and {2} to out in {3}",
        new Object[] {instruction, arg1, arg2, maybeOutput});
    return new Quad(instruction, arg1, arg2, maybeOutput);
  }

  public void execute(ExecutionContext ctx) {
    instruction.execute(ctx, this);
  }

  @Override
  public String toString() {
    StringBuilder sb = new StringBuilder();
    sb.append(String.format("%-14s", instruction.name()));
    if (!(arg1 instanceof EmptyValue)) sb.append(arg1);
    if (!(arg2 instanceof EmptyValue)) sb.append(", ").append(arg2);
    if (!(output instanceof EmptyValue)) sb.append("  →  ").append(output);
    return sb.toString();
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
          if (s.contains(".") || s.contains("e") || s.contains("E")) yield new FloatValue(number);
          yield new IntValue((int) number);
        } catch (NumberFormatException e) {
          yield RefValue.fromRaw(s);
        }
      }
    };
  }
}
