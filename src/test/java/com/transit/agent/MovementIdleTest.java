package com.transit.agent;

import com.transit.model.TestMaps;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class MovementIdleTest {
    @Test
    void previousPositionMatchesCurrentPositionWhenIdle() {
        Movement movement = new Movement(TestMaps.street(), 1);
        assertFalse(movement.step());
        assertTrue(movement.isIdle());
        assertEquals(movement.x(), movement.previousX());
        assertEquals(movement.y(), movement.previousY());
    }
}
