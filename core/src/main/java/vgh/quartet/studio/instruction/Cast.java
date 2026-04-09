package vgh.quartet.studio.instruction;

import java.util.logging.Level;
import java.util.logging.Logger;

import vgh.quartet.studio.runtime.value.CharValue;
import vgh.quartet.studio.runtime.value.FloatValue;
import vgh.quartet.studio.runtime.value.IntValue;
import vgh.quartet.studio.runtime.value.Value;

public class Cast {

    private static final Logger logger = Logger.getLogger(Cast.class.getName());

    private Cast() {
    }

    public static IntValue charint(Value a) {
        if (a instanceof CharValue(char b)) {
            return new IntValue(b);
        }

        logger.log(Level.SEVERE, "Cannot cast {0} to int", a);
        throw new RuntimeException("Cast to int from non-char value");
    }

    public static FloatValue intfloat(Value a) {
        if (a instanceof IntValue(int b)) {
            return new FloatValue(b);
        }

        logger.log(Level.SEVERE, "Cannot cast {0} to float", a);
        throw new RuntimeException("Cast to float from non-int value");
    }

}
