package vgh.quartet.studio.instruction;

import java.util.function.BiPredicate;
import java.util.function.DoubleBinaryOperator;
import java.util.logging.Level;
import java.util.logging.Logger;

import vgh.quartet.studio.runtime.value.BoolValue;
import vgh.quartet.studio.runtime.value.CharValue;
import vgh.quartet.studio.runtime.value.FloatValue;
import vgh.quartet.studio.runtime.value.IntValue;
import vgh.quartet.studio.runtime.value.Value;

public final class Operation {

  private static final Logger logger = Logger.getLogger(Operation.class.getName());

  private Operation() {
  }

  public static Value add(Value a, Value b) {
    return numeric(a, b, Double::sum);
  }

  public static Value sub(Value a, Value b) {
    return numeric(a, b, (x, y) -> x - y);
  }

  public static Value mul(Value a, Value b) {
    return numeric(a, b, (x, y) -> x * y);
  }

  public static Value div(Value a, Value b) {
    return numeric(a, b, (x, y) -> x / y);
  }

  public static Value uplus(Value a) {
    if (a instanceof CharValue(char x)) {
      return new IntValue(x);
    }
    if (a instanceof IntValue || a instanceof FloatValue) {
      return a;
    }

    logger.log(Level.SEVERE, "Cannot operate {0} as numeric", a);
    throw new RuntimeException("Numeric U_PLUS on non-numeric value");
  }

  public static Value uminus(Value a) {
    if (a instanceof CharValue(char x)) {
      return new IntValue(-x);
    }
    if (a instanceof IntValue(int x)) {
      return new IntValue(-x);
    }
    if (a instanceof FloatValue(double x)) {
      return new FloatValue(-x);
    }

    logger.log(Level.SEVERE, "Cannot operate {0} as numeric", a);
    throw new RuntimeException("Numeric U_MINUS on non-numeric value");
  }

  public static Value gt(Value a, Value b) {
    return compare(a, b, (x, y) -> x > y);
  }

  public static Value gte(Value a, Value b) {
    return compare(a, b, (x, y) -> x >= y);
  }

  public static Value lt(Value a, Value b) {
    return compare(a, b, (x, y) -> x < y);
  }

  public static Value lte(Value a, Value b) {
    return compare(a, b, (x, y) -> x <= y);
  }

  public static Value eq(Value a, Value b) {
    return compare(a, b, Double::equals);
  }

  public static Value neq(Value a, Value b) {
    return compare(a, b, (x, y) -> !x.equals(y));
  }

  public static Value and(Value a, Value b) {
    return logical(a, b, (x, y) -> x && y);
  }

  public static Value or(Value a, Value b) {
    return logical(a, b, (x, y) -> x || y);
  }

  public static Value not(Value a) {
    if (a instanceof BoolValue(boolean x)) {
      return new BoolValue(!x);
    }

    logger.log(Level.SEVERE, "Cannot operate {0} as boolean", a);
    throw new RuntimeException("Logical NOT on non-boolean value");
  }

  private static Value numeric(Value a, Value b, DoubleBinaryOperator op) {
    if (isNumeric(a) && isNumeric(b)) {
      double left = getDouble(a);
      double right = getDouble(b);
      double result = op.applyAsDouble(left, right);
      
      if (a instanceof FloatValue || b instanceof FloatValue) {
        return new FloatValue(result);
      } else {
        return new IntValue((int) result);
      }
    }

    logger.log(Level.SEVERE, "Cannot operate {0} and {1} as numeric", new Object[] { a, b });
    throw new RuntimeException("Numeric vgh.quartet.studio.operation on non-numeric values");
  }

  private static Value compare(Value a, Value b, BiPredicate<Double, Double> op) {
    if (isNumeric(a) && isNumeric(b)) {
      double left = getDouble(a);
      double right = getDouble(b);
      return new BoolValue(op.test(left, right));
    }

    logger.log(Level.SEVERE, "Cannot operate {0} and {1} as relational", new Object[] { a, b });
    throw new RuntimeException("Comparison on non-numeric values");
  }

  private static boolean isNumeric(Value v) {
    return v instanceof CharValue || v instanceof IntValue || v instanceof FloatValue;
  }

  private static double getDouble(Value v) {
    if (v instanceof CharValue(char c)) return (double) c;
    if (v instanceof IntValue(int i)) return (double) i;
    if (v instanceof FloatValue(double d)) return d;
    return 0;
  }

  private static Value logical(Value a, Value b, BiPredicate<Boolean, Boolean> op) {
    if (a instanceof BoolValue(boolean left) && b instanceof BoolValue(boolean right)) {
      return new BoolValue(op.test(left, right));
    }

    logger.log(Level.SEVERE, "Cannot operate {0} and {1} as boolean", new Object[] { a, b });
    throw new RuntimeException("Logical vgh.quartet.studio.operation on non-boolean values");
  }
}
