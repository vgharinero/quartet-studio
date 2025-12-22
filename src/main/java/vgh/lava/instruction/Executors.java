package vgh.lava.instruction;

import java.util.function.Function;
import vgh.lava.ir.Quad;
import vgh.lava.runtime.ExecutionContext;
import vgh.lava.runtime.value.Value;

public final class Executors {

  private Executors() {}

  public static void unary(ExecutionContext ctx, Quad quad, Function<Value, Value> operation) {
    //    var value = ctx.read(quad.arg1());
    //    ctx.write(quad.output(), vgh.lava.operation.apply(value));
  }
}
