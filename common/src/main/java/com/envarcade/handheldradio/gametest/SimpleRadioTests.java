package com.envarcade.handheldradio.gametest;

import com.envarcade.handheldradio.ServerSimpleRadioApi;
import com.envarcade.handheldradio.central.WorldlyPosition;
import com.envarcade.handheldradio.gametest.tests.ChannelTest;
import com.envarcade.handheldradio.gametest.tests.DishArrayTest;
import com.envarcade.handheldradio.gametest.tests.SignalTest;
import com.envarcade.handheldradio.gametest.tests.SystemTest;
import com.envarcade.handheldradio.gametest.tests.VoiceTest;
import com.envarcade.handheldradio.routers.Router;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.*;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.*;
import java.util.stream.Stream;

public class SimpleRadioTests {
    @GameTestGenerator
    public static Collection<TestFunction> generateTests() {
        return Stream.of(SystemTest.class, DishArrayTest.class, SignalTest.class, ChannelTest.class, VoiceTest.class)
                .map(SimpleRadioTestFunction::from)
                .flatMap(Collection::stream)
                .toList();
    }
}
