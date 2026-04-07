package vgh.lava.runtime;

import java.util.*;
import vgh.lava.ir.Quad;
import vgh.lava.runtime.value.RefValue;
import vgh.lava.runtime.value.Value;

public final class ExecutionContext {

  int pc = 0;

  final List<Quad> program;

  final Map<String, Integer> labels = new HashMap<>();
  final Map<RefValue, Value> memory = new HashMap<>();
  final Deque<Object> paramStack = new ArrayDeque<>();
  final Deque<Integer> callStack = new ArrayDeque<>();

  public ExecutionContext(List<Quad> program) {
    this.program = List.copyOf(program);
    for (var i = 0; i < program.size(); i++) {
      if (program.get(i).instruction().isLabel()) {
        var refValue = ((RefValue) program.get(i).arg1());
        labels.put(refValue.value(), i);
      }
    }
  }

  public List<Quad> getProgram() {
    return program;
  }

  public int getPc() {
    return pc;
  }

  public Map<RefValue, Value> getMemory() {
    return memory;
  }

  public Value read(Value value) {
    if (value instanceof RefValue r) {
      var v = memory.get(r);
      if (v == null) {
        throw new RuntimeException("Undefined reference: " + r.value());
      }
      return v;
    }

    return value;
  }

  public void write(RefValue ref, Value value) {
    memory.put(ref, value);
  }

  public void jump(RefValue label) {
    if (label.kind() != RefValue.Kind.LABEL) {
      throw new IllegalArgumentException("Jump target must be a LABEL, got: " + label.value());
    }

    var target = labels.get(label.value());
    if (target == null) {
      throw new RuntimeException("Unknown label: " + label.value());
    }
    pc = target;
  }

  public void call(RefValue label) {
    if (label.kind() != RefValue.Kind.LABEL) {
      throw new IllegalArgumentException("Call target must be a LABEL, got: " + label.value());
    }
    callStack.push(pc + 1);
    jump(label);
  }

  public void ret() {
    if (callStack.isEmpty()) {
      throw new RuntimeException("Call stack underflow");
    }
    pc = callStack.pop();
  }

  public boolean hasNext() {
    return pc < program.size();
  }

  public Quad current() {
    if (!hasNext()) {
      throw new NoSuchElementException("No more instructions at pc=" + pc);
    }
    return program.get(pc);
  }

  public void advance() {
    if (!hasNext()) {
      throw new NoSuchElementException("Cannot advance past end of program");
    }
    pc++;
  }
}
