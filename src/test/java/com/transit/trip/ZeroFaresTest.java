package com.transit.trip;

import com.transit.model.Time;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertEquals;

class ZeroFaresTest {
    @Test
    void freeTripStaysFreeEvenAfterOneHour() {
        Fares fares = new Fares(0, 0, 0);
        assertEquals(0, fares.busTripCents());
        assertEquals(0, fares.uberRideCents(60L * Time.TICKS_PER_SIM_MINUTE));
    }
}
