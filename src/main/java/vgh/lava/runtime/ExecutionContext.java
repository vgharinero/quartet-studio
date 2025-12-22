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

  public ExecutionContext(List<Quad> program, Map<String, Integer> labels) {
    this.program = program;
    this.labels = labels;
  }

  public Value read(Value v) {
    // TODO
    return new IntValue(1);
  }

  public void write(RefValue ref, Value value) {
    memory.put(ref, value);
  }

  public void jump(String label) {
    pc = labels.get(label);
  }

  public void call(String label) {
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
