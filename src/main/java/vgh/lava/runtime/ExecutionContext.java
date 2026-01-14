package vgh.lava.runtime;

import java.util.*;
import vgh.lava.ir.Quad;
import vgh.lava.runtime.value.IntValue;
import vgh.lava.runtime.value.RefValue;
import vgh.lava.runtime.value.Value;

public final class ExecutionContext {

  int pc = 0;

  final List<Quad> program;
  final Map<String, Integer> labels;

  final Map<RefValue, Value> memory = new HashMap<>();
  final Deque<Object> paramStack = new ArrayDeque<>();
  final Deque<Integer> callStack = new ArrayDeque<>();

  public ExecutionContext(List<Quad> program) {
    this.program = program;
    for (var quad : program) {
      if (quad.instruction().)
    }
  }

  public Value read(Value v) {
    if (v instanceof RefValue r) {
      return memory.
    }
    
    throw new RuntimeException("");
  }

  public void write(RefValue ref, Value value) {
    memory.put(ref, value);
  }

  public void jump(RefValue label) {
    pc = labels.get(label);
  }

  public void call(RefValue label) {
    callStack.push(pc + 1);
    jump(label);
  }

  public void ret() {
    pc = callStack.pop();
  }

  public boolean hasNext() {
    return pc < program.size();
  }

  public Quad current() {
    return program.get(pc);
  }

  public void advance() {
    pc++;
  }
}
