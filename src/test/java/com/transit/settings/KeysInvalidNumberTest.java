package com.transit.settings;

import java.util.Properties;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class KeysInvalidNumberTest {
    @Test
    void malformedIntegerNamesTheInvalidKey() {
        Properties props = new Properties();
        props.setProperty("fleet.busCapacity", "abc");
        var error = assertThrows(IllegalArgumentException.class,
                () -> new Keys(props).integer("fleet.busCapacity", 1, 100));
        assertTrue(error.getMessage().contains("fleet.busCapacity"));
    }
}
