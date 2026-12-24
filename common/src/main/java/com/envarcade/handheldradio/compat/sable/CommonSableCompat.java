package com.envarcade.handheldradio.compat.sable;

import com.envarcade.handheldradio.central.WorldlyPosition;
import dev.ryanhcode.sable.companion.SableCompanion;
import dev.ryanhcode.sable.companion.SubLevelAccess;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.joml.Quaternionf;
import org.joml.Vector3d;


public class CommonSableCompat {

    @Nullable
    public static WorldlyPosition modifyPosition(WorldlyPosition position) {
        if (!SableCompanion.INSTANCE.isInPlotGrid(position.level, position.realLocation())) return null;

        Vec3 pos = position.realLocation().getCenter();
        position.set(SableCompanion.INSTANCE.projectOutOfSubLevel(position.level, new Vector3d(pos.x, pos.y, pos.z)));
        return position;
    }

    /**
     * Projects an entity-owned router's position out of whatever sub-level the entity is riding or standing in.
     * Entities are not anchored to a block, so we project their live position rather than {@code realLocation}.
     */
    @Nullable
    public static WorldlyPosition modifyPosition(Entity entity, WorldlyPosition position) {
        if (!SableCompanion.INSTANCE.isInPlotGrid(entity)) return null;

        Vec3 projected = SableCompanion.INSTANCE.projectOutOfSubLevel(entity.level(), entity.position());
        position.set((float) projected.x, (float) projected.y, (float) projected.z);
        return position;
    }

    public static Vec3 projectPoint(Level level, Vec3 point) {
        if (!SableCompanion.INSTANCE.isInPlotGrid(level, BlockPos.containing(point))) return point;

        return SableCompanion.INSTANCE.projectOutOfSubLevel(level, point);
    }

    @Nullable
    public static Quaternionf modifyRotation(WorldlyPosition position, Quaternionf rotation) {
        // Returning null lets CompatCore fall through to the other compatibilities (VS, etc.).
        SubLevelAccess subLevel = SableCompanion.INSTANCE.getContaining(position.level, position.realLocation());
        if (subLevel == null) return null;

        // Rotation can be null, so we only update it if we have one.
        if (rotation == null) return new Quaternionf(subLevel.logicalPose().orientation());

        rotation.set(subLevel.logicalPose().orientation());
        return rotation;
    }
}
