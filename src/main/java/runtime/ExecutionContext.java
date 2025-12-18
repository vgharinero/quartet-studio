package runtime;

import intermediate_representation.Quad;
import java.util.*;
import runtime.value.Value;

public final class ExecutionContext {

  int pc = 0;

  final List<Quad> program;
  final Map<String, Integer> labels;

  final Map<String, Value> memory = new HashMap<>();
  final Deque<Object> paramStack = new ArrayDeque<>();
  final Deque<Integer> callStack = new ArrayDeque<>();

  public ExecutionContext(List<Quad> program, Map<String, Integer> labels) {
    this.program = program;
    this.labels = labels;
  }

  public Value resolve(String operand) {
    if (operand.equals("_")) {
      throw new IllegalStateException("Attempt to resolve unused operand");
    }

    if (isLiteral(operand)) {
      return parseLiteral(operand);
    }

    Value value = memory.get(operand);
    if (value == null) {
      throw new RuntimeException("Undefined variable: " + operand);
    }
    return value;
  }

  public void write(String ref, Value value) {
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
