package vgh.quartet.studio.instruction;

import static vgh.quartet.studio.instruction.ArgumentKind.*;

import java.util.function.BiFunction;
import java.util.function.Function;
import java.util.logging.Level;
import java.util.logging.Logger;
import vgh.quartet.studio.ir.Quad;
import vgh.quartet.studio.runtime.ExecutionContext;
import vgh.quartet.studio.runtime.value.BoolValue;
import vgh.quartet.studio.runtime.value.EmptyValue;
import vgh.quartet.studio.runtime.value.IntValue;
import vgh.quartet.studio.runtime.value.PointerValue;
import vgh.quartet.studio.runtime.value.RefValue;
import vgh.quartet.studio.runtime.value.Value;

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
  NOT(VALUE, EMPTY, REF) {
    @Override
    public void execute(ExecutionContext ctx, Quad quad) {
      unary(ctx, quad, Operation::not);
    }
  },
  CHAR_TO_INT(VALUE, EMPTY, TEMP_REF) {
    @Override
    public void execute(ExecutionContext ctx, Quad quad) {
      unary(ctx, quad, Cast::charint);
    }
  },
  INT_TO_FLOAT(VALUE, EMPTY, TEMP_REF) {
    @Override
    public void execute(ExecutionContext ctx, Quad quad) {
      unary(ctx, quad, Cast::intfloat);
    }
  },
  ASSIGN(VALUE, EMPTY, USER_REF) {
    @Override
    public void execute(ExecutionContext ctx, Quad quad) {
      ctx.write((RefValue) quad.output(), ctx.read(quad.arg1()));
    }
  },
  JUMP(LABEL_REF, EMPTY, EMPTY) {
    @Override
    public void execute(ExecutionContext ctx, Quad quad) {
      ctx.jump((RefValue) quad.arg1());
    }
  },
  JUMPT(VALUE, LABEL_REF, EMPTY) {
    @Override
    public void execute(ExecutionContext ctx, Quad quad) {
      var cond = ctx.read(quad.arg1());
      if (cond instanceof BoolValue(boolean b) && b) {
        ctx.jump((RefValue) quad.arg2());
      }
    }
  },
  JUMPF(VALUE, LABEL_REF, EMPTY) {
    @Override
    public void execute(ExecutionContext ctx, Quad quad) {
      var cond = ctx.read(quad.arg1());
      if (cond instanceof BoolValue(boolean b) && !b) {
        ctx.jump((RefValue) quad.arg2());
      }
    }
  },
  NEW(VALUE, EMPTY, REF) {
    @Override
    public void execute(ExecutionContext ctx, Quad quad) {
      if (ctx.read(quad.arg1()) instanceof IntValue(int size)) {
        var ptr = ctx.allocate(size);
        ctx.write((RefValue) quad.output(), ptr);
      } else {
        throw new IllegalArgumentException("NEW size must be an integer");
      }
    }
  },
  GET_FIELD(VALUE, VALUE, REF) {
    @Override
    public void execute(ExecutionContext ctx, Quad quad) {
      var ptrVal = ctx.read(quad.arg1());
      var idxVal = ctx.read(quad.arg2());
      if (ptrVal instanceof PointerValue(int addr) && idxVal instanceof IntValue(int idx)) {
        ctx.write((RefValue) quad.output(), ctx.readHeap(addr, idx));
      } else {
        throw new IllegalArgumentException("GET_FIELD requires a pointer and an integer index");
      }
    }
  },
  SET_FIELD(VALUE, VALUE, VALUE) {
    @Override
    public void execute(ExecutionContext ctx, Quad quad) {
      var ptrVal = ctx.read(quad.arg1());
      var idxVal = ctx.read(quad.arg2());
      var val = ctx.read(quad.output()); // SET_FIELD uses output for the stored value
      if (ptrVal instanceof PointerValue(int addr) && idxVal instanceof IntValue(int idx)) {
        ctx.writeHeap(addr, idx, val);
      } else {
        throw new IllegalArgumentException("SET_FIELD requires a pointer and an integer index");
      }
    }
  },
  PARAM(VALUE, EMPTY, EMPTY) {
    @Override
    public void execute(ExecutionContext ctx, Quad quad) {
      ctx.pushParam(ctx.read(quad.arg1()));
    }
  },
  GET_PARAM(VALUE, EMPTY, REF) {
    @Override
    public void execute(ExecutionContext ctx, Quad quad) {
      if (ctx.read(quad.arg1()) instanceof IntValue(int idx)) {
        ctx.write((RefValue) quad.output(), ctx.getParam(idx));
      } else {
        throw new IllegalArgumentException("GET_PARAM requires an integer index");
      }
    }
  },
  CALL(LABEL_REF, ANY, ANY) {
    @Override
    public void execute(ExecutionContext ctx, Quad quad) {
      int numArgs = 0;
      var arg2Val = quad.arg2();
      if (arg2Val instanceof EmptyValue) {
        numArgs = 0;
      } else if (ctx.read(arg2Val) instanceof IntValue(int args)) {
        numArgs = args;
      } else {
        throw new IllegalArgumentException("CALL args count must be an integer or EMPTY");
      }

      RefValue dest = null;
      if (quad.output() instanceof RefValue r) {
        dest = r;
      }
      ctx.call((RefValue) quad.arg1(), numArgs, dest);
    }
  },
  RET(ANY, EMPTY, EMPTY) {
    @Override
    public void execute(ExecutionContext ctx, Quad quad) {
      Value retVal = null;
      if (!(quad.arg1() instanceof EmptyValue)) {
        retVal = ctx.read(quad.arg1());
      }
      ctx.ret(retVal);
    }
  },
  PRINT(VALUE, EMPTY, EMPTY) {
    @Override
    public void execute(ExecutionContext ctx, Quad quad) {
      var val = ctx.read(quad.arg1());
      System.out.println(val);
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
    ctx.write((RefValue) quad.output(), op.apply(v));
  }

  private static void binary(ExecutionContext ctx, Quad quad, BiFunction<Value, Value, Value> op) {
    var a = ctx.read(quad.arg1());
    var b = ctx.read(quad.arg2());
    ctx.write((RefValue) quad.output(), op.apply(a, b));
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
