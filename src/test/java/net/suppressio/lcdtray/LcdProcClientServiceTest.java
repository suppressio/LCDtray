package net.suppressio.lcdtray;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LcdProcClientServiceTest {

    @Test
    void buildUnit_runsLcdprocInForegroundAndRestartsUntilLcddIsUp() {
        String unit = LcdProcClientService.buildUnit("/usr/bin/lcdproc");

        assertTrue(unit.startsWith("[Unit]\n"));
        assertTrue(unit.contains("\nExecStart=/usr/bin/lcdproc -f\n"));
        // lcdproc exits with 1 when LCDd is not up yet: keep retrying instead of giving up.
        assertTrue(unit.contains("\nRestart=always\n"));
        assertTrue(unit.contains("\nRestartSec=5\n"));
        assertTrue(unit.contains("\nStartLimitIntervalSec=0\n"));
        assertTrue(unit.contains("\n[Install]\nWantedBy=default.target\n"));
    }

    @Test
    void unitFile_isInSystemdUserDir() {
        assertEquals("lcdtray-client.service", LcdProcClientService.UNIT);
        assertTrue(LcdProcClientService.UNIT_FILE.getParent().endsWith(".config/systemd/user"));
        assertEquals(LcdProcClientService.UNIT, LcdProcClientService.UNIT_FILE.getFileName().toString());
    }

    @Test
    void state_runningUnitIsActive() {
        assertEquals(LcdProcClientService.State.ACTIVE, LcdProcClientService.state("active", true));
    }

    @Test
    void state_unitRetryingBecauseLcddIsDownIsWaitingNotStopped() {
        // With Restart=always the unit sits in "activating" while LCDd is down:
        // it is still ours to stop, so it must not look stopped.
        assertEquals(LcdProcClientService.State.WAITING, LcdProcClientService.state("activating", false));
        assertEquals(LcdProcClientService.State.WAITING, LcdProcClientService.state("deactivating", true));
    }

    @Test
    void state_lcdprocRunningOutsideTheUnitIsStray() {
        assertEquals(LcdProcClientService.State.STRAY, LcdProcClientService.state("inactive", true));
        assertEquals(LcdProcClientService.State.STRAY, LcdProcClientService.state("failed", true));
    }

    @Test
    void state_nothingRunningIsStopped() {
        assertEquals(LcdProcClientService.State.STOPPED, LcdProcClientService.state("inactive", false));
        assertEquals(LcdProcClientService.State.STOPPED, LcdProcClientService.state("", false));
    }

    @Test
    void controlledByUnit_onlyWhenActiveOrWaiting() {
        assertTrue(LcdProcClientService.State.ACTIVE.controlledByUnit());
        assertTrue(LcdProcClientService.State.WAITING.controlledByUnit());
        assertFalse(LcdProcClientService.State.STRAY.controlledByUnit());
        assertFalse(LcdProcClientService.State.STOPPED.controlledByUnit());
    }
}
