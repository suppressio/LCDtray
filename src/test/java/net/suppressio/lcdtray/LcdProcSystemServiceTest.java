package net.suppressio.lcdtray;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LcdProcSystemServiceTest {

    @Test
    void activeService_offersStopAndRestartButNotStart() {
        LcdProcSystemService.Status s = new LcdProcSystemService.Status(true, true, "-");
        assertFalse(s.canStart());
        assertTrue(s.canStop());
        assertTrue(s.canRestart());
    }

    @Test
    void stoppedService_offersOnlyStart() {
        LcdProcSystemService.Status s = new LcdProcSystemService.Status(false, true, "-");
        assertTrue(s.canStart());
        assertFalse(s.canStop());
        assertFalse(s.canRestart());
    }
}
