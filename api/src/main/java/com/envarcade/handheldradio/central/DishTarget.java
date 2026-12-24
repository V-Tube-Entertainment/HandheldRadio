package com.envarcade.handheldradio.central;

import com.envarcade.handheldradio.ServerSimpleRadioApi;
import com.envarcade.handheldradio.routers.Router;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.UUIDUtil;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.Optional;
import java.util.UUID;

/**
 * Something for a dish to point at: a place, or a radio that may well be moving.
 *
 * @param reference the radio, if it is one
 * @param position  the place, or where the radio was last seen
 */
public record DishTarget(Optional<UUID> reference, BlockPos position, ResourceKey<Level> dimension) {
    public static final Codec<DishTarget> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            UUIDUtil.CODEC.optionalFieldOf("reference").forGetter(DishTarget::reference),
            BlockPos.CODEC.fieldOf("position").forGetter(DishTarget::position),
            ResourceKey.codec(Registries.DIMENSION).fieldOf("dimension").forGetter(DishTarget::dimension)
    ).apply(instance, DishTarget::new));

    /** @return the radio this follows, or null if it is a plain place or the radio is not loaded. */
    @Nullable
    public Router findRouter() {
        if (reference.isEmpty()) return null;
        for (Router router : ServerSimpleRadioApi.getInstance().getRouters()) {
            if (router.getReference().equals(reference.get()) && router.getLocation() != null) return router;
        }
        return null;
    }

    /** @return this same target, remembered as being where its radio is now. */
    public DishTarget update(@Nullable Router router) {
        if (router == null) return this;
        WorldlyPosition location = router.getLocation();
        if (location == null || location.level == null) return this;

        BlockPos now = BlockPos.containing(location.x, location.y, location.z);
        return now.equals(position) && location.level.dimension() == dimension ? this : new DishTarget(reference, now, location.level.dimension());
    }
}
