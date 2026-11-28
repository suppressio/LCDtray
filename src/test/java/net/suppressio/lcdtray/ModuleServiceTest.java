package net.suppressio.lcdtray;

import org.junit.jupiter.api.Test;

import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Arrays;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ModuleServiceTest {

    private static ModuleManifest manifest(String dir, String exec) {
        return ModuleManifest.parse("clock", Paths.get(dir), Arrays.asList("[Module]", "Name=Clock", "Exec=" + exec));
    }

    private static final Path CONF = Paths.get("/home/u/.config/lcdtray/modules/clock.conf");

    @Test
    void unitName_isPerModule() {
        assertEquals("lcdtray-module-clock.service", ModuleService.unitName("clock"));
    }

    @Test
    void buildUnit_restartsLikeTheClientAndPointsToTheConfigFile() {
        String unit = ModuleService.buildUnit(manifest("/m/clock", "/usr/bin/clock"), CONF);

        assertTrue(unit.startsWith("[Unit]\nDescription=LCDtray module: Clock\n"));
        assertTrue(unit.contains("\nStartLimitIntervalSec=0\n"));
        assertTrue(unit.contains("\nExecStart=/usr/bin/clock\n"));
        assertTrue(unit.contains("\nWorkingDirectory=/m/clock\n"));
        assertTrue(unit.contains("\nEnvironment=\"LCDTRAY_MODULE_CONFIG=/home/u/.config/lcdtray/modules/clock.conf\"\n"));
        assertTrue(unit.contains("\nRestart=always\n"));
        assertTrue(unit.contains("\nRestartSec=5\n"));
        assertTrue(unit.contains("\n[Install]\nWantedBy=default.target\n"));
    }

    @Test
    void buildUnit_resolvesDotSlashExecAgainstTheModuleFolderAndKeepsArguments() {
        String unit = ModuleService.buildUnit(manifest("/m/clock", "./clock --big"), CONF);

        assertTrue(unit.contains("\nExecStart=/m/clock/clock --big\n"));
    }

    @Test
    void buildUnit_leavesBareCommandsToSystemdLookup() {
        String unit = ModuleService.buildUnit(manifest("/m/clock", "python3 clock.py"), CONF);

        assertTrue(unit.contains("\nExecStart=python3 clock.py\n"));
    }

    @Test
    void buildUnit_quotesPathsWithSpacesAndEscapesSystemdSpecifiers() {
        String unit = ModuleService.buildUnit(manifest("/m/my mods/clock", "./clock --format=%H"),
                Paths.get("/home/u/my conf/clock.conf"));

        assertTrue(unit.contains("\nExecStart=\"/m/my mods/clock/clock\" --format=%%H\n"));
        assertTrue(unit.contains("\nWorkingDirectory=/m/my mods/clock\n"));
        assertTrue(unit.contains("\nEnvironment=\"LCDTRAY_MODULE_CONFIG=/home/u/my conf/clock.conf\"\n"));
    }

    @Test
    void buildUnit_nameCannotInjectUnitLines() {
        ModuleManifest m = ModuleManifest.parse("clock", Paths.get("/m/clock"),
                Arrays.asList("[Module]", "Name=Clock 100%", "Exec=./clock"));

        assertTrue(ModuleService.buildUnit(m, CONF).startsWith("[Unit]\nDescription=LCDtray module: Clock 100%%\n"));
    }
}
