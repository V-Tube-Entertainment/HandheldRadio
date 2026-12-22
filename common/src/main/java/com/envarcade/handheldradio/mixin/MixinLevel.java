package com.envarcade.handheldradio.mixin;

import com.envarcade.handheldradio.radio.RadioManager;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Level.class)
public class MixinLevel {
    @Inject(at = @At("TAIL"), method = "close")
    private void handheldradio$close(CallbackInfo info) {
        RadioManager.close();
    }
}