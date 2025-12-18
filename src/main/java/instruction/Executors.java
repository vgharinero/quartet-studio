package instruction;

import intermediate_representation.Quad;
import java.util.function.Function;
import runtime.ExecutionContext;
import runtime.value.Value;

public final class Executors {

  private Executors() {}

  public static void unary(ExecutionContext ctx, Quad quad, Function<Value, Value> operation) {
    var value = ctx.read(quad.arg1());
    ctx.write(quad.output(), operation.apply(value));
  }
}
