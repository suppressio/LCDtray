package net.suppressio.lcdtray;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class UserUnitTest {

    @Test
    void runCapture_returnsTheOutput() {
        assertEquals("hi\n", UserUnit.runCapture(5000, "echo", "hi"));
    }

    @Test
    void runCapture_givesUpAfterTheTimeoutEvenIfTheCommandKeepsItsOutputOpen() {
        long start = System.nanoTime();

        assertEquals("", UserUnit.runCapture(300, "sleep", "10"));
        assertTrue(System.nanoTime() - start < 5_000_000_000L, "must not wait for the command to end");
    }
}
