package com.envarcade.handheldradio.gametest;

import com.envarcade.handheldradio.CompatCore;
import com.envarcade.handheldradio.gametest.tests.ContraptionTest;
import com.envarcade.handheldradio.gametest.tests.MovingDishArrayTest;
import com.envarcade.handheldradio.gametest.tests.OrbitTest;
import com.envarcade.handheldradio.gametest.tests.SubLevelTest;
import com.envarcade.handheldradio.gametest.tests.TrackingBearingTest;
import com.envarcade.handheldradio.gametest.tests.TrainRadioTest;
import com.envarcade.handheldradio.gametest.tests.VehicleBearingTest;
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
        if (CompatCore.CREATE.isLoaded()) {
            tests.addAll(SimpleRadioTestFunction.from(ContraptionTest.class));
            tests.addAll(SimpleRadioTestFunction.from(MovingDishArrayTest.class));
            tests.addAll(SimpleRadioTestFunction.from(TrackingBearingTest.class));
            tests.addAll(SimpleRadioTestFunction.from(TrainRadioTest.class));
        }
        if (CompatCore.SABLE.isLoaded() && CompatCore.CREATE.isLoaded()) tests.addAll(SimpleRadioTestFunction.from(VehicleBearingTest.class));
        if (CompatCore.COSMONAUTICS.isLoaded()) tests.addAll(SimpleRadioTestFunction.from(OrbitTest.class));
        return tests;
    }
}
