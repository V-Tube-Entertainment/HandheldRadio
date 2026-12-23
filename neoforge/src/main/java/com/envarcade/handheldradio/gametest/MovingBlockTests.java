package com.envarcade.handheldradio.gametest;

import com.envarcade.handheldradio.CompatCore;
import com.envarcade.handheldradio.gametest.tests.ContraptionTest;
import com.envarcade.handheldradio.gametest.tests.SubLevelTest;
import net.minecraft.gametest.framework.GameTestGenerator;
import net.minecraft.gametest.framework.TestFunction;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

/**
 * Tests for radios on things that move. Each set only registers when the mod providing the movement is installed.
 */
public class MovingBlockTests {
    @GameTestGenerator
    public static Collection<TestFunction> generateTests() {
        List<TestFunction> tests = new ArrayList<>();
        if (CompatCore.SABLE.isLoaded()) tests.addAll(SimpleRadioTestFunction.from(SubLevelTest.class));
        if (CompatCore.CREATE.isLoaded()) tests.addAll(SimpleRadioTestFunction.from(ContraptionTest.class));
        return tests;
    }
}
