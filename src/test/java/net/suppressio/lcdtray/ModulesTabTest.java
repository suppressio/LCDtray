package net.suppressio.lcdtray;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ModulesTabTest {

    @Test
    void showsTheEmptyMessageOnlyWhenNoModuleWasFound() {
        assertTrue(ModulesTab.showEmptyMessage(0));
        assertFalse(ModulesTab.showEmptyMessage(1));
    }
}
