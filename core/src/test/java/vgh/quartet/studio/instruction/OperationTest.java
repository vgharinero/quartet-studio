package vgh.quartet.studio.instruction;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.function.BiFunction;
import java.util.function.Function;
import java.util.stream.Stream;

import org.junit.jupiter.api.Named;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import vgh.quartet.studio.runtime.value.BoolValue;
import vgh.quartet.studio.runtime.value.CharValue;
import vgh.quartet.studio.runtime.value.FloatValue;
import vgh.quartet.studio.runtime.value.IntValue;
import vgh.quartet.studio.runtime.value.Value;
import vgh.quartet.studio.runtime.value.ValueTestUtils;

class OperationTest {

  static final BiFunction<Value, Value, Value> add = Operation::add;
  static final BiFunction<Value, Value, Value> sub = Operation::sub;
  static final BiFunction<Value, Value, Value> mul = Operation::mul;
  static final BiFunction<Value, Value, Value> div = Operation::div;
  static final BiFunction<Value, Value, Value> gt = Operation::gt;
  static final BiFunction<Value, Value, Value> gte = Operation::gte;
  static final BiFunction<Value, Value, Value> lt = Operation::lt;
  static final BiFunction<Value, Value, Value> lte = Operation::lte;
  static final BiFunction<Value, Value, Value> eq = Operation::eq;
  static final BiFunction<Value, Value, Value> neq = Operation::neq;
  static final BiFunction<Value, Value, Value> and = Operation::and;
  static final BiFunction<Value, Value, Value> or = Operation::or;

  static final Function<Value, Value> uplus = Operation::uplus;
  static final Function<Value, Value> uminus = Operation::uminus;
  static final Function<Value, Value> not = Operation::not;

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
        "binary numeric input vgh.quartet.studio.operation checks",
        () -> ValueTestUtils.assertValueEquals(
            charResult,
            operation.apply(new CharValue('a'), new CharValue('a')),
            "char check has failed"),
        () -> ValueTestUtils.assertValueEquals(
            intResult,
            operation.apply(new IntValue(5), new IntValue(3)),
            "int check has failed"),
        () -> ValueTestUtils.assertValueEquals(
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
    ValueTestUtils.assertValueEquals(
        result,
        operation.apply(new BoolValue(false), new BoolValue(true)),
        "bool check has failed");
  }

  static Stream<Arguments> binary_invalid_inputs_provider() {
    return Stream.of(
        Arguments.of(Named.of("sub(bool, int)", sub), new BoolValue(false), new IntValue(0)),
        Arguments.of(Named.of("lt(int, bool)", lt), new IntValue(0), new BoolValue(false)),
        Arguments.of(Named.of("and(int, bool)", and), new IntValue(0), new BoolValue(false)),
        Arguments.of(Named.of("or(float, char)", or), new FloatValue(0.32), new CharValue('f'))
    );
  }

  @Test
  void test_cross_type_promotion() {
    ValueTestUtils.assertValueEquals(
      99,
      add.apply(new IntValue(2), new CharValue('a')), // 2 + 97 = 99
      "add int char"
    );
    ValueTestUtils.assertValueEquals(
      false,
      gt.apply(new IntValue(2), new FloatValue(2.4)),
      "gt int float"
    );
    ValueTestUtils.assertValueEquals(
      7.0,
      add.apply(new IntValue(5), new FloatValue(2.0)),
      "add int float"
    );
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
        "binary numeric input vgh.quartet.studio.operation checks",
        () -> ValueTestUtils.assertValueEquals(
            charResult, operation.apply(new CharValue('a')), "char check has failed"),
        () -> ValueTestUtils.assertValueEquals(
            intResult, operation.apply(new IntValue(1)), "int check has failed"),
        () -> ValueTestUtils.assertValueEquals(
            floatResult, operation.apply(new FloatValue(-0.3)), "float check has failed"));
  }

  @Test
  void test_boolean_input_unary() {
    ValueTestUtils.assertValueEquals(
        true, not.apply(new BoolValue(false)), "bool check has failed");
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
