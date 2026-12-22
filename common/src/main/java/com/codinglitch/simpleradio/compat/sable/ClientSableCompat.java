package com.codinglitch.simpleradio.compat.sable;

import com.codinglitch.simpleradio.central.WorldlyPosition;
import dev.ryanhcode.sable.companion.ClientSubLevelAccess;
import dev.ryanhcode.sable.companion.SableCompanion;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.joml.Quaternionf;
import org.joml.Vector3d;

public class ClientSableCompat {
    @Nullable
    public static WorldlyPosition modifyPosition(WorldlyPosition position) {
        ClientSubLevelAccess subLevel = SableCompanion.INSTANCE.getContainingClient(position.realLocation());
        if (subLevel == null) return null;

        Vec3 center = position.realLocation().getCenter();
        position.set(subLevel.renderPose().transformPosition(new Vector3d(center.x, center.y, center.z)));
        return position;
    }

    /**
     * Render-interpolated counterpart to {@link CommonSableCompat#modifyPosition(Entity, WorldlyPosition)}.
     */
    @Nullable
    public static WorldlyPosition modifyPosition(Entity entity, WorldlyPosition position) {
        ClientSubLevelAccess subLevel = SableCompanion.INSTANCE.getContainingClient(entity);
        if (subLevel == null) return null;

        Vec3 pos = entity.position();
        position.set(subLevel.renderPose().transformPosition(new Vector3d(pos.x, pos.y, pos.z)));
        return position;
    }

    @Nullable
    public static Quaternionf modifyRotation(WorldlyPosition position, Quaternionf rotation) {
        // Returning null lets ClientCompat fall through to the other compatibilities (VS, etc.).
        ClientSubLevelAccess subLevel = SableCompanion.INSTANCE.getContainingClient(position.realLocation());
        if (subLevel == null) return null;

        // Rotation can be null, so we only update it if we have one.
        if (rotation == null) return new Quaternionf(subLevel.renderPose().orientation());

        rotation.set(subLevel.renderPose().orientation());
        return rotation;
    }
}
