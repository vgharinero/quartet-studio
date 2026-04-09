package vgh.quartet.studio.runtime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Test;

import vgh.quartet.studio.instruction.Instruction;
import vgh.quartet.studio.ir.Quad;
import vgh.quartet.studio.runtime.value.BoolValue;
import vgh.quartet.studio.runtime.value.EmptyValue;
import vgh.quartet.studio.runtime.value.RefValue;
import vgh.quartet.studio.runtime.value.Value;

class ExecutionContextTest {

  @Test
  void testJump() {
    var program = List.of(
        new Quad(Instruction.JUMP, RefValue.fromRaw("@L1"), EmptyValue.INSTANCE, EmptyValue.INSTANCE),
        new Quad(Instruction.LABEL, RefValue.fromRaw("@L2"), EmptyValue.INSTANCE, EmptyValue.INSTANCE),
        new Quad(Instruction.LABEL, RefValue.fromRaw("@L1"), EmptyValue.INSTANCE, EmptyValue.INSTANCE)
    );
    var ctx = new ExecutionContext(program);
    ctx.jump(RefValue.fromRaw("@L1"));
    assertEquals(2, ctx.getPc(), "PC should jump to L1 which is at index 2");
  }

  @Test
  void testCallAndRet() {
    var program = List.of(
        new Quad(Instruction.CALL, RefValue.fromRaw("@L1"), EmptyValue.INSTANCE, EmptyValue.INSTANCE), // pc 0
        new Quad(Instruction.LABEL, RefValue.fromRaw("@L2"), EmptyValue.INSTANCE, EmptyValue.INSTANCE), // pc 1
        new Quad(Instruction.LABEL, RefValue.fromRaw("@L1"), EmptyValue.INSTANCE, EmptyValue.INSTANCE), // pc 2
        new Quad(Instruction.RET, EmptyValue.INSTANCE, EmptyValue.INSTANCE, EmptyValue.INSTANCE) // pc 3
    );
    var ctx = new ExecutionContext(program);
    
    // Call simulates calling from an execution (during Quad.execute)
    ctx.call(RefValue.fromRaw("@L1")); 
    
    assertEquals(2, ctx.getPc(), "PC should jump to L1 which is at index 2");
    
    // Simulates processing inside function and returning
    ctx.ret();
    
    assertEquals(1, ctx.getPc(), "PC should return to instruction after caller");
  }
}
