package vgh.lava.instruction;

import static vgh.lava.instruction.ArgumentKind.*;

import java.util.function.BiFunction;
import java.util.function.Function;
import java.util.logging.Level;
import java.util.logging.Logger;
import vgh.lava.ir.Quad;
import vgh.lava.runtime.ExecutionContext;
import vgh.lava.runtime.value.Value;

public enum Instruction {
  ADD(VALUE, VALUE, REF) {
    @Override
    public void execute(ExecutionContext ctx, Quad quad) {
      binary(ctx, quad, Operation::add);
    }
  },
  SUB(VALUE, VALUE, REF) {
    @Override
    public void execute(ExecutionContext ctx, Quad quad) {
      binary(ctx, quad, Operation::sub);
    }
  },
  MUL(VALUE, VALUE, REF) {
    @Override
    public void execute(ExecutionContext ctx, Quad quad) {
      binary(ctx, quad, Operation::mul);
    }
  },
  DIV(VALUE, VALUE, REF) {
    @Override
    public void execute(ExecutionContext ctx, Quad quad) {
      binary(ctx, quad, Operation::div);
    }
  },
  UPLUS(VALUE, EMPTY, REF) {
    @Override
    public void execute(ExecutionContext ctx, Quad quad) {
      unary(ctx, quad, Operation::uplus);
    }
  },
  UMINUS(VALUE, EMPTY, REF) {
    @Override
    public void execute(ExecutionContext ctx, Quad quad) {
      unary(ctx, quad, Operation::uminus);
    }
  },
  GTE(VALUE, VALUE, REF) {
    @Override
    public void execute(ExecutionContext ctx, Quad quad) {
      binary(ctx, quad, Operation::gte);
    }
  },
  GT(VALUE, VALUE, REF) {
    @Override
    public void execute(ExecutionContext ctx, Quad quad) {
      binary(ctx, quad, Operation::gt);
    }
  },
  LTE(VALUE, VALUE, REF) {
    @Override
    public void execute(ExecutionContext ctx, Quad quad) {
      binary(ctx, quad, Operation::lte);
    }
  },
  LT(VALUE, VALUE, REF) {
    @Override
    public void execute(ExecutionContext ctx, Quad quad) {
      binary(ctx, quad, Operation::lt);
    }
  },
  EQ(VALUE, VALUE, REF) {
    @Override
    public void execute(ExecutionContext ctx, Quad quad) {
      binary(ctx, quad, Operation::eq);
    }
  },
  NEQ(VALUE, VALUE, REF) {
    @Override
    public void execute(ExecutionContext ctx, Quad quad) {
      binary(ctx, quad, Operation::neq);
    }
  },
  AND(VALUE, VALUE, REF) {
    @Override
    public void execute(ExecutionContext ctx, Quad quad) {
      binary(ctx, quad, Operation::and);
    }
  },
  OR(VALUE, VALUE, REF) {
    @Override
    public void execute(ExecutionContext ctx, Quad quad) {
      binary(ctx, quad, Operation::or);
    }
  },
  NOT(VALUE, VALUE, REF) {
    @Override
    public void execute(ExecutionContext ctx, Quad quad) {
      unary(ctx, quad, Operation::not);
    }
  },
  CHAR_TO_INT(TEMP_REF, EMPTY, TEMP_REF) {
    @Override
    public void execute(ExecutionContext ctx, Quad quad) {
      unary(ctx, quad, Cast::charint);
    }
  },
  INT_TO_FLOAT(TEMP_REF, EMPTY, TEMP_REF) {
    @Override
    public void execute(ExecutionContext ctx, Quad quad) {
      unary(ctx, quad, Cast::intfloat);
    }
  },
  ASSIGN(VALUE, EMPTY, USER_REF) {
    @Override
    public void execute(ExecutionContext ctx, Quad quad) {
      ctx.write(quad.output(), ctx.read(quad.arg1()));
    }
  },
  LABEL(LABEL_REF, EMPTY, EMPTY) {
    @Override
    public void execute(ExecutionContext ctx, Quad quad) {}
  };

  private static final Logger logger = Logger.getLogger(Instruction.class.getName());

  private final ArgumentKind arg1Kind;
  private final ArgumentKind arg2Kind;
  private final ArgumentKind outputKind;

  Instruction(ArgumentKind arg1Kind, ArgumentKind arg2Kind, ArgumentKind outputKind) {
    this.arg1Kind = arg1Kind;
    this.arg2Kind = arg2Kind;
    this.outputKind = outputKind;
  }

  public abstract void execute(ExecutionContext ctx, Quad quad);

  public void validate(Value arg1, Value arg2, Value output) {
    validate(arg1Kind, arg1);
    validate(arg2Kind, arg2);
    validate(outputKind, output);
  }

  public boolean isLabel() {
    return name().equals("LABEL");
  }

  private static void unary(ExecutionContext ctx, Quad quad, Function<Value, Value> op) {
    var v = ctx.read(quad.arg1());
    ctx.write(quad.output(), op.apply(v));
  }

  private static void binary(ExecutionContext ctx, Quad quad, BiFunction<Value, Value, Value> op) {
    var a = ctx.read(quad.arg1());
    var b = ctx.read(quad.arg2());
    ctx.write(quad.output(), op.apply(a, b));
  }

  private void validate(ArgumentKind kind, Value value) {
    if (!kind.accepts(value)) {
      logger.log(
          Level.SEVERE,
          "{0} requires argument to be {1}, but it is {2} instead",
          new Object[] {name(), kind, value.getClass().getSimpleName()});
      throw new IllegalArgumentException();
    }
  }
}
