package vgh.quartet.studio.ui;

import java.util.List;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class DebugMapTest {
    @Test void lineMapsWorkWithoutStatementIds() {
        var map = new DebugMap(List.of(2, 2, 4, 0), List.of());
        assertTrue(map.entersLine(-1, 0));
        assertFalse(map.entersLine(0, 1));
        assertTrue(map.entersLine(1, 2));
        assertTrue(map.entersLine(2, 0));
        assertFalse(map.entersLine(2, 3));
        assertTrue(map.sameStep(map.group(0), 0, 1));
        assertFalse(map.sameStep(map.group(0), 1, 2));
        assertFalse(DebugMap.EMPTY.mapped());
    }

    @Test void statementsOnOneLineStopIndependentlyAndLoopsRearm() {
        var map = new DebugMap(List.of(1, 1, 1, 2, 3), List.of(1, 2, 2, 0, 3));
        assertFalse(map.sameStep(1, 0, 1));
        assertTrue(map.sameStep(2, 1, 2));
        assertTrue(map.sameStep(2, 2, 3));
        assertFalse(map.sameStep(2, 3, 4));
        assertFalse(map.sameStep(2, 3, 1));
        assertFalse(map.entersLine(0, 1));
        assertTrue(map.entersLine(3, 1));
        assertFalse(map.executable(2));
        assertTrue(map.executable(1));
    }
}
