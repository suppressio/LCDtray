package net.suppressio.lcdtray;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SingleInstanceTest {

    @TempDir
    Path dir;

    @Test
    void secondAcquireFailsWhileFirstHoldsTheLock() throws Exception {
        SingleInstance first = SingleInstance.tryAcquire(dir);
        assertNotNull(first);
        try {
            assertNull(SingleInstance.tryAcquire(dir));
        } finally {
            first.close();
        }
    }

    @Test
    void lockIsFreeAgainAfterClose() throws Exception {
        SingleInstance.tryAcquire(dir).close();
        SingleInstance again = SingleInstance.tryAcquire(dir);
        assertNotNull(again);
        again.close();
    }

    @Test
    void showRequestFromASecondLaunchReachesTheFirst() throws Exception {
        SingleInstance first = SingleInstance.tryAcquire(dir);
        CountDownLatch shown = new CountDownLatch(1);
        try {
            first.onShowRequest(shown::countDown);
            SingleInstance.requestShow(dir);
            assertTrue(shown.await(10, TimeUnit.SECONDS));
        } finally {
            first.close();
        }
    }
}
