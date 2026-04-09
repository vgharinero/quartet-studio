package vgh.quartet.studio.runtime.value;

import static org.junit.jupiter.api.Assertions.assertEquals;

public final class ValueTestUtils {

  private static Object unwrap(Value value) {
    return switch (value) {
      case IntValue(int i) -> i;
      case FloatValue(double d) -> d;
      case BoolValue(boolean b) -> b;
      case CharValue(char c) -> c;
      case RefValue r -> r.value();
      case PointerValue p -> p.address();
      case EmptyValue e -> null;
    };
  }

  public static void assertValueEquals(Object expected, Value actual) {
    assertValueEquals(expected, actual, null);
  }

  public static void assertValueEquals(Object expected, Value actual, String context) {
    if (expected instanceof Double a && actual instanceof FloatValue(double b)) {
      assertEquals(a, b, 1e-9, context);
    } else {
      assertEquals(expected, unwrap(actual), context);
    }
  }
}
