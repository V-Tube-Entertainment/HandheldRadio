package com.envarcade.handheldradio.compat;

import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.api.SubLevelHelper;
import dev.ryanhcode.sable.sublevel.SubLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.UUID;

/** What the companion library has no way of asking. */
public class SableCompat {
    /** @return the lowest id among the sub-levels joined to this one, so that coupled cars all agree. */
    @Nullable
    public static UUID vehicleAt(Level level, BlockPos pos) {
        SubLevel subLevel = Sable.HELPER.getContaining(level, pos);
        if (subLevel == null) return null;

        UUID lowest = subLevel.getUniqueId();
        for (SubLevel connected : SubLevelHelper.getConnectedChain(subLevel)) {
            if (connected.getUniqueId().compareTo(lowest) < 0) lowest = connected.getUniqueId();
        }
        return lowest;
    }
}
