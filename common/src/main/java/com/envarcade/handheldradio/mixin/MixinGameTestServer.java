package com.envarcade.handheldradio.mixin;

import net.minecraft.gametest.framework.GameTestServer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

/**
 * Keeps game tests near enough to the origin for positions to be accurate.
 * <p>
 * Vanilla places tests at a random position up to 14,999,992 blocks out, but {@code WorldlyPosition} stores floats,
 * which cannot represent the center of a block beyond 8,388,608 blocks. Tests placed past that fail at random.
 */
@Mixin(GameTestServer.class)
public class MixinGameTestServer {

    private static final int HANDHELDRADIO$TEST_POSITION_RANGE = 1_000_000;

    @ModifyConstant(method = "startTests", constant = @Constant(intValue = -14999992))
    private int handheldradio$startTests_minimum(int original) {
        return -HANDHELDRADIO$TEST_POSITION_RANGE;
    }

    @ModifyConstant(method = "startTests", constant = @Constant(intValue = 14999992))
    private int handheldradio$startTests_maximum(int original) {
        return HANDHELDRADIO$TEST_POSITION_RANGE;
    }
}
