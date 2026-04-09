package vgh.quartet.studio.ir;

import java.util.stream.Stream;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import vgh.quartet.studio.runtime.value.*;

public class QuadTest {

  static Stream<Arguments> parse_value_provider() {
    return Stream.of(
        Arguments.of("_", null),
        Arguments.of("true", true),
        Arguments.of("false", false),
        Arguments.of("'a'", 'a'),
        Arguments.of("'\n'", '\n'),
        Arguments.of("'\u0020'", ' '),
        Arguments.of("0.0", 0.0),
        Arguments.of("1.9271", 1.9271),
        Arguments.of("18", 18),
        Arguments.of("0", 0),
        Arguments.of("t1", "t1"),
        Arguments.of("my_variable", "my_variable"));
  }

  @MethodSource("parse_value_provider")
  @ParameterizedTest
  void test_parse_value(String input, Object expected) {
    ValueTestUtils.assertValueEquals(expected, Quad.parseValue(input));
  }
}
