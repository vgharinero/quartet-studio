package operation;

import static org.junit.jupiter.api.Assertions.*;

import java.util.function.BiFunction;
import java.util.function.Function;
import java.util.stream.Stream;
import org.junit.jupiter.api.Named;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import runtime.value.*;

public class OperationsTest {

  private static final BiFunction<Value, Value, Value> add = Operations::add;
  private static final BiFunction<Value, Value, Value> sub = Operations::sub;
  private static final BiFunction<Value, Value, Value> mul = Operations::mul;
  private static final BiFunction<Value, Value, Value> div = Operations::div;
  private static final BiFunction<Value, Value, Value> gt = Operations::gt;
  private static final BiFunction<Value, Value, Value> gte = Operations::gte;
  private static final BiFunction<Value, Value, Value> lt = Operations::lt;
  private static final BiFunction<Value, Value, Value> lte = Operations::lte;
  private static final BiFunction<Value, Value, Value> eq = Operations::eq;
  private static final BiFunction<Value, Value, Value> neq = Operations::neq;
  private static final BiFunction<Value, Value, Value> and = Operations::and;
  private static final BiFunction<Value, Value, Value> or = Operations::or;

  private static final Function<Value, Value> uplus = Operations::uplus;
  private static final Function<Value, Value> uminus = Operations::uminus;
  private static final Function<Value, Value> not = Operations::not;

  private static Object unwrap(Value value) {
    return switch (value) {
      case IntValue(int i) -> i;
      case FloatValue(double d) -> d;
      case BoolValue(boolean b) -> b;
      case CharValue(char c) -> c;
      case RefValue(int r) -> r;
    };
  }

  private static void assertValueEquals(Object expected, Value actual, String context) {
    if (expected instanceof Double a && actual instanceof FloatValue(double b)) {
      assertEquals(a, b, 1e-9, context);
    } else {
      assertEquals(expected, unwrap(actual), context);
    }
  }

  static Stream<Arguments> binary_numeric_inputs_provider() {
    return Stream.of(
        Arguments.of(Named.of("add", add), 194, 8, 5.4),
        Arguments.of(Named.of("sub", sub), 0, 2, -0.8),
        Arguments.of(Named.of("mul", mul), 9409, 15, 7.13),
        Arguments.of(Named.of("div", div), 1, 1, 0.74193548387),
        Arguments.of(Named.of("gt", gt), false, true, false),
        Arguments.of(Named.of("gte", gte), true, true, false),
        Arguments.of(Named.of("lt", lt), false, false, true),
        Arguments.of(Named.of("lte", lte), true, false, true),
        Arguments.of(Named.of("eq", eq), true, false, false),
        Arguments.of(Named.of("neq", neq), false, true, true));
  }

  @MethodSource("binary_numeric_inputs_provider")
  @ParameterizedTest(name = "{0}")
  void test_numeric_inputs_binary(
      BiFunction<Value, Value, Value> operation,
      Object charResult,
      Object intResult,
      Object floatResult) {
    assertAll(
        "binary numeric input operation checks",
        () ->
            assertValueEquals(
                charResult,
                operation.apply(new CharValue('a'), new CharValue('a')),
                "char check has failed"),
        () ->
            assertValueEquals(
                intResult,
                operation.apply(new IntValue(5), new IntValue(3)),
                "int check has failed"),
        () ->
            assertValueEquals(
                floatResult,
                operation.apply(new FloatValue(2.3), new FloatValue(3.1)),
                "float check has failed"));
  }

  static Stream<Arguments> binary_boolean_inputs_provider() {
    return Stream.of(
        Arguments.of(Named.of("and", and), false), Arguments.of(Named.of("or", or), true));
  }

  @ParameterizedTest(name = "{0}")
  @MethodSource("binary_boolean_inputs_provider")
  void test_binary_boolean_inputs(BiFunction<Value, Value, Value> operation, boolean result) {
    assertValueEquals(
        result,
        operation.apply(new BoolValue(false), new BoolValue(true)),
        "bool check has failed");
  }

  static Stream<Arguments> binary_invalid_inputs_provider() {
    return Stream.of(
        Arguments.of(Named.of("add(int, char)", add), new IntValue(2), new CharValue('a')),
        Arguments.of(Named.of("sub(bool, int)", sub), new BoolValue(false), new IntValue(0)),
        Arguments.of(Named.of("gt(int, float)", gt), new IntValue(2), new FloatValue(2.4)),
        Arguments.of(Named.of("lt(int, bool)", lt), new IntValue(0), new BoolValue(false)),
        Arguments.of(Named.of("and(int, bool)", and), new IntValue(0), new BoolValue(false)),
        Arguments.of(Named.of("or(float, char)", or), new FloatValue(0.32), new CharValue('f')));
  }

  @ParameterizedTest(name = "{0}")
  @MethodSource("binary_invalid_inputs_provider")
  void test_binary_invalid_inputs(
      BiFunction<Value, Value, Value> operation, Value left, Value right) {
    assertThrows(RuntimeException.class, () -> operation.apply(left, right));
  }

  static Stream<Arguments> unary_numeric_input_provider() {
    return Stream.of(
        Arguments.of(Named.of("uplus", uplus), 97, 1, -0.3),
        Arguments.of(Named.of("uminus", uminus), -97, -1, 0.3));
  }

  @MethodSource("unary_numeric_input_provider")
  @ParameterizedTest(name = "{0}")
  void test_numeric_input_unary(
      Function<Value, Value> operation, Object charResult, Object intResult, Object floatResult) {
    assertAll(
        "binary numeric input operation checks",
        () ->
            assertValueEquals(
                charResult, operation.apply(new CharValue('a')), "char check has failed"),
        () ->
            assertValueEquals(intResult, operation.apply(new IntValue(1)), "int check has failed"),
        () ->
            assertValueEquals(
                floatResult, operation.apply(new FloatValue(-0.3)), "float check has failed"));
  }

  @Test
  void test_boolean_input_unary() {
    assertValueEquals(true, not.apply(new BoolValue(false)), "bool check has failed");
  }

  static Stream<Arguments> unary_invalid_input_provider() {
    return Stream.of(
        Arguments.of(Named.of("uplus(bool)", uplus), new BoolValue(true)),
        Arguments.of(Named.of("uminus(bool)", uminus), new BoolValue(false)),
        Arguments.of(Named.of("not(char)", not), new CharValue('a')),
        Arguments.of(Named.of("not(int)", not), new IntValue(0)),
        Arguments.of(Named.of("not(float)", not), new FloatValue(19.45)));
  }

  @ParameterizedTest(name = "{0}")
  @MethodSource("unary_invalid_input_provider")
  void test_unary_invalid_input(Function<Value, Value> operation, Value value) {
    assertThrows(RuntimeException.class, () -> operation.apply(value));
  }
}
