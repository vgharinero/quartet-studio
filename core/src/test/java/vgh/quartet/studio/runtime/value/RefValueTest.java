package vgh.quartet.studio.runtime.value;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

public class RefValueTest {

  static Stream<Arguments> new_ref_value_provider() {
    return Stream.of(
        Arguments.of("@T123", new RefValue("T123", RefValue.Kind.TEMP)),
        Arguments.of("@L456", new RefValue("L456", RefValue.Kind.LABEL)),
        Arguments.of("userVar", new RefValue("userVar", RefValue.Kind.USER)),
        Arguments.of("T1", new RefValue("T1", RefValue.Kind.USER)),
        Arguments.of("L1", new RefValue("L1", RefValue.Kind.USER)));
  }

  @ParameterizedTest
  @MethodSource("new_ref_value_provider")
  void test_new_ref_value(String input, RefValue expected) {
    var actual = RefValue.fromRaw(input);
    assertEquals(expected.value(), actual.value());
    assertEquals(expected.kind(), actual.kind());
  }

  @Test
  void test_not_supported_ref_value() {
    assertThrows(IllegalArgumentException.class, () -> RefValue.fromRaw("@R1"));
  }
}
