package vgh.lava.instruction;

import java.util.List;
import java.util.function.BiFunction;
import java.util.function.Function;
import java.util.logging.Level;
import java.util.logging.Logger;
import vgh.lava.ir.Quad;
import vgh.lava.operation.Operations;
import vgh.lava.runtime.ExecutionContext;
import vgh.lava.runtime.value.EmptyValue;
import vgh.lava.runtime.value.Value;

public enum Instruction {
  ADD(true, true, true) {
    @Override
    public void execute(ExecutionContext ctx, Quad quad) {
      Instruction.binary(ctx, quad, Operations::add);
    }
  },
  UPLUS(true, false, true) {
    @Override
    public void execute(ExecutionContext ctx, Quad quad) {
      Instruction.unary(ctx, quad, Operations::uplus);
    }
  };

  private static final Logger logger = Logger.getLogger(Instruction.class.getName());
  private final boolean[] required;

  Instruction(boolean... required) {
    if (required.length != 3) {
      throw new IllegalArgumentException("Exactly 3 operands expected");
    }
    this.required = required;
  }

  public abstract void execute(ExecutionContext ctx, Quad quad);

  private static void unary(ExecutionContext ctx, Quad q, Function<Value, Value> op) {
    var v = ctx.read(q.arg1());
    ctx.write(q.output(), op.apply(v));
  }

  private static void binary(ExecutionContext ctx, Quad q, BiFunction<Value, Value, Value> op) {
    var a = ctx.read(q.arg1());
    var b = ctx.read(q.arg2());
    ctx.write(q.output(), op.apply(a, b));
  }

  public void validate(List<Value> values) {
    for (int i = 0; i < 3; i++) {
      var isEmpty = values.get(i) instanceof EmptyValue;
      if (required[i] && isEmpty) {
        logger.log(Level.SEVERE, "{0} requires argument {1}", new Object[] {name(), i + 1});
        throw new IllegalArgumentException();
      }
      if (!required[i] && !isEmpty) {
        logger.log(Level.SEVERE, "{0} forbids argument {1}", new Object[] {name(), i + 1});
        throw new IllegalArgumentException();
      }
    }
  }
}
