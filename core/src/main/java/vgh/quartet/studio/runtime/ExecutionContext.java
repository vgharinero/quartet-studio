package vgh.quartet.studio.runtime;

import java.util.*;
import vgh.quartet.studio.ir.Quad;
import vgh.quartet.studio.instruction.Instruction;
import vgh.quartet.studio.runtime.value.PointerValue;
import vgh.quartet.studio.runtime.value.RefValue;
import vgh.quartet.studio.runtime.value.Value;

public final class ExecutionContext {

  public record Frame(int returnPc, RefValue returnDest, Value[] args) {}

  int pc = 0;

  final List<Quad> program;

  final Map<String, Integer> labels = new HashMap<>();
  final Map<RefValue, Value> memory = new HashMap<>();
  
  // Call / Parameter system
  final Deque<Value> paramStack = new ArrayDeque<>();
  final Deque<Frame> callStack = new ArrayDeque<>();

  // Heap system
  int nextAddr = 1;
  private int allocatedSlots;
  final Map<Integer, Value[]> heap = new HashMap<>();

  // I/O system
  private java.util.function.Consumer<String> out = System.out::print;

  public ExecutionContext(List<Quad> program) {
    this.program = List.copyOf(program);
    for (var i = 0; i < program.size(); i++) {
      if (program.get(i).instruction().isLabel()) {
        var refValue = ((RefValue) program.get(i).arg1());
        if (labels.put(refValue.value(), i) != null) {
          throw new ExecutionFault("duplicate", refValue);
        }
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

  // ── I/O ───────────────────────────────────────────────────────────────────
  public void setOut(java.util.function.Consumer<String> out) {
    this.out = out;
  }

  public void print(String string) {
    if (out != null) out.accept(string);
  }

  // ── Heap ──────────────────────────────────────────────────────────────────
  public PointerValue allocate(int size) {
    if (size < 0 || size > 1_000_000 - allocatedSlots) throw new ExecutionFault("size");
    allocatedSlots += size;
    int addr = nextAddr++;
    heap.put(addr, new Value[size]);
    return new PointerValue(addr);
  }

  public Value readHeap(int addr, int index) {
    Value[] obj = heap.get(addr);
    if (obj == null) throw new ExecutionFault("address", addr);
    if (index < 0 || index >= obj.length) throw new ExecutionFault("bounds", index);
    return obj[index];
  }

  public void writeHeap(int addr, int index, Value val) {
    Value[] obj = heap.get(addr);
    if (obj == null) throw new ExecutionFault("address", addr);
    if (index < 0 || index >= obj.length) throw new ExecutionFault("bounds", index);
    obj[index] = val;
  }

  // ── Frame & Params ────────────────────────────────────────────────────────
  public void pushParam(Value val) {
    paramStack.push(val);
  }

  public Value getParam(int index) {
    if (callStack.isEmpty()) throw new ExecutionFault("frame");
    Frame current = callStack.peek();
    if (index < 0 || index >= current.args().length) throw new ExecutionFault("index", index);
    return current.args()[index];
  }

  // ── Context ───────────────────────────────────────────────────────────────
  public Value read(Value value) {
    if (value instanceof RefValue r) {
      if (r.kind() == RefValue.Kind.LABEL) {
          return r; // Used directly in jumps, no memory lookup
      }
      var v = memory.get(r);
      if (v == null) {
        throw new ExecutionFault("undefined", r);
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
      throw new ExecutionFault("unknown", label);
    }
    pc = target;
  }

  public void call(RefValue label, int numArgs, RefValue returnDest) {
    if (label.kind() != RefValue.Kind.LABEL) {
      throw new IllegalArgumentException("Call target must be a LABEL, got: " + label.value());
    }
    if (numArgs < 0 || paramStack.size() < numArgs) {
      throw new ExecutionFault("params", numArgs, paramStack.size());
    }
    
    // Pop parameters in reverse order (stack top is last arg pushed)
    Value[] args = new Value[numArgs];
    for (int i = numArgs - 1; i >= 0; i--) {
        args[i] = paramStack.pop();
    }
    
    callStack.push(new Frame(pc + 1, returnDest, args));
    jump(label);
  }

  public void ret(Value returnValue) {
    if (callStack.isEmpty()) {
      throw new ExecutionFault("return");
    }
    Frame frame = callStack.pop();
    
    // If returning a value and caller expects one, store it
    if (returnValue != null && frame.returnDest() != null) {
        write(frame.returnDest(), returnValue);
    }
    
    pc = frame.returnPc();
  }

  public void ret() {
    ret(null);
  }

  // ── Core execution ────────────────────────────────────────────────────────
  public boolean hasNext() {
    return pc < program.size();
  }

  public Quad current() {
    if (!hasNext()) {
      throw new NoSuchElementException("No more instructions at pc=" + pc);
    }
    return program.get(pc);
  }

  /** A taken jump lands on its label. RET already identifies the next instruction. */
  public void step() {
    Quad quad = current();
    quad.execute(this);
    if (quad.instruction() != Instruction.RET) advance();
  }

  public void advance() {
    if (!hasNext()) {
      throw new NoSuchElementException("Cannot advance past end of program");
    }
    pc++;
  }
}
