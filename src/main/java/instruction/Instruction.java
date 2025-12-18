package instruction;

import intermediate_representation.Quad;
import java.util.logging.Level;
import java.util.logging.Logger;

public enum Instruction {
    ADD(true, true, true) {
        @Override
        public void execute(Object ctx, Quad q) {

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

    public abstract void execute(Object ctx, Quad quad);

    public void validate(String[] args) {
        for (int i = 0; i < 3; i++) {
            var present = isPresent(args[i]);
            if (required[i] && !present) {
                logger.log(Level.SEVERE, "{0} requires argument {1}", new Object[] {name(), i + 1});
                throw new IllegalArgumentException();
            }
            if (!required[i] && present) {
                logger.log(Level.SEVERE, "{0} forbids argument {1}", new Object[] {name(), i + 1});
                throw new IllegalArgumentException();
            }
        }
    }

    private static boolean isPresent(String s) {
        return s != null && !s.equals("_") && !s.isBlank();
    }

}
