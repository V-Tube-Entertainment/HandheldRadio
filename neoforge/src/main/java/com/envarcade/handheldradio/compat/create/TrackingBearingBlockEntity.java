package com.envarcade.handheldradio.compat.create;

import com.envarcade.handheldradio.CompatCore;
import com.envarcade.handheldradio.central.WorldlyPosition;
import com.envarcade.handheldradio.central.DishTarget;
import com.envarcade.handheldradio.radio.RadioArrayReceiver;
import com.envarcade.handheldradio.radio.RadioArrayTransmitter;
import com.envarcade.handheldradio.radio.RadioTransmitter;
import com.envarcade.handheldradio.radio.SignalReport;
import com.envarcade.handheldradio.routers.Router;
import com.simibubi.create.content.contraptions.IControlContraption;
import com.simibubi.create.content.contraptions.bearing.BearingBlock;
import com.simibubi.create.content.contraptions.bearing.MechanicalBearingBlockEntity;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import com.simibubi.create.foundation.utility.ServerSpeedProvider;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Turns about its axis until the dish array on it faces the target, as fast as it is being driven, and tilts the dish
 * itself for the rest. This goes by where things are in the world, so it makes up for a vehicle turning beneath it.
 */
public class TrackingBearingBlockEntity extends MechanicalBearingBlockEntity {
    /** Degrees off target that still count as being on it. */
    private static final float LOCKED = 1;

    @Nullable
    private DishTarget target;
    @Nullable
    private Router followed;

    /** Degrees to turn this tick. */
    private float step;
    /** Degrees between where the dish points and the target, or -1 when there is nothing to measure. */
    private float error = -1;

    @Nullable
    private SignalReport signal;
    private int signalPercentage = -1;
    private String frequency = "";

    /** How the server last said each array is leaning. */
    private final Map<UUID, Quaternionf> tilts = new HashMap<>();

    public TrackingBearingBlockEntity(BlockPos pos, BlockState state) {
        this(CreateContent.TRACKING_BEARING_ENTITY, pos, state);
    }

    public TrackingBearingBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    @Override
    public void addBehaviours(List<BlockEntityBehaviour> behaviours) {
        super.addBehaviours(behaviours);
        // Running out of power is no reason to put down a dish that has been aimed.
        movementMode.value = IControlContraption.RotationMode.ROTATE_NEVER_PLACE.ordinal();
    }

    public void setTarget(@Nullable DishTarget target) {
        this.target = target;
        this.followed = null;
        setChanged();
        sendData();
    }

    @Nullable
    public DishTarget getTarget() {
        return target;
    }

    public int getSignalPower() {
        return SignalReport.redstone(signal);
    }

    /** @return the signal of the array on this, from 0 to 100, or -1 if there is none. */
    public int getSignalPercentage() {
        return signalPercentage;
    }

    public String getFrequencyName() {
        return frequency;
    }

    // ---- Steering ---- \\

    @Override
    public void tick() {
        if (level != null && !level.isClientSide) {
            steer();
            if (level.getGameTime() % 20 == 0) updateSignal();
        }
        super.tick();
        if (level != null && level.isClientSide && movedContraption != null) {
            for (RadioArrayTransmitter array : DishArrayMovement.transmitters(movedContraption.getContraption())) {
                Quaternionf tilt = tilts.get(array.getReference());
                if (tilt != null) array.tilt = (array.tilt == null ? new Quaternionf() : new Quaternionf(array.tilt)).slerp(tilt, 0.4f);
            }
        }
    }

    private void steer() {
        this.step = 0;
        this.error = -1;
        if (!running || movedContraption == null) return;

        List<RadioArrayTransmitter> arrays = DishArrayMovement.transmitters(movedContraption.getContraption());
        if (arrays.isEmpty()) return;

        if (target == null) {
            if (level.getGameTime() % 10 == 0 || followed != null && !(followed.isValid() && followed.isActive())) {
                followed = nearestBeacon(arrays.getFirst());
            }
            if (followed == null) return;
        } else {
            if (followed == null || !followed.isValid()) {
                // Not looked for every tick, as the radio may be somewhere that is not loaded.
                followed = level.getGameTime() % 10 == 0 ? target.findRouter() : null;
            }
            DishTarget updated = target.update(followed);
            if (updated != target) {
                this.target = updated;
                setChanged();
            }
        }

        Direction.Axis facing = getBlockState().getValue(BearingBlock.FACING).getAxis();
        Vector3f axis = Direction.fromAxisAndDirection(facing, Direction.AxisDirection.POSITIVE).step();
        Quaternionf vehicle = CompatCore.modifyRotation(WorldlyPosition.of(worldPosition, level, worldPosition), null);
        if (vehicle != null) vehicle.transform(axis);

        float limit = Math.abs(convertToAngular(getSpeed()));
        for (int i = 0; i < arrays.size(); i++) {
            RadioArrayTransmitter array = arrays.get(i);
            Vector3f direction = directionFrom(array.getLocation());
            if (direction == null) continue;

            Vector3f aim = array.getUntiltedAim();
            float elevation = axis.dot(direction);
            Vector3f around = new Vector3f(axis).mul(axis.dot(aim)).negate().add(aim);
            boolean turns = around.lengthSquared() > 0.01f;

            if (i == 0) {
                this.error = (float) Math.toDegrees(array.getAim().angle(direction));
                Vector3f wanted = new Vector3f(axis).mul(elevation).negate().add(direction);
                if (turns && wanted.lengthSquared() > 1.0e-4f) {
                    float angle = (float) Math.toDegrees(Math.atan2(axis.dot(new Vector3f(around).cross(wanted)), around.dot(wanted)));
                    this.step = Math.clamp(angle, -limit, limit);
                }
            }

            // The bearing takes care of turning, which leaves the dish to lean towards or away from its axis.
            Vector3f lean = turns
                    ? around.normalize((float) Math.sqrt(Math.max(0, 1 - elevation * elevation))).add(new Vector3f(axis).mul(elevation))
                    : direction;
            array.tiltTowards(lean, (float) Math.toRadians(limit));
        }
    }

    /**
     * @return what to turn to without a target: the nearest beacon calling on the frequency of the array that it could
     * hear if it were facing there.
     */
    @Nullable
    private static Router nearestBeacon(RadioArrayTransmitter array) {
        WorldlyPosition here = array.getLocation();
        RadioTransmitter nearest = null;
        double best = Double.MAX_VALUE;
        for (Object candidate : List.copyOf(array.frequency.getTransmitters())) {
            if (!(candidate instanceof RadioTransmitter beacon) || !beacon.distress || !beacon.isActive()) continue;
            WorldlyPosition there = beacon.getLocation();
            if (there == null || there.level != here.level || CompatCore.isApart(here, there)) continue;

            double distance = here.distance(there);
            if (distance < best && distance <= beacon.getPower(beacon.frequency.getModulation()) + array.getPower(array.frequency.getModulation())) {
                nearest = beacon;
                best = distance;
            }
        }
        return nearest;
    }

    /** @return where to point from here. Anything in another world is up, the way it is for dishes in general. */
    @Nullable
    private Vector3f directionFrom(@Nullable WorldlyPosition from) {
        if (from == null || from.level == null || target == null && followed == null) return null;
        if (target != null && from.level.dimension() != target.dimension()) return new Vector3f(0, 1, 0);

        Vector3f to = followed != null && followed.getLocation() != null
                ? new Vector3f(followed.getLocation()) : target.position().getCenter().toVector3f();
        if (CompatCore.isApart(from, WorldlyPosition.of(to, from.level))) return new Vector3f(0, 1, 0);
        to.sub(from.x, from.y, from.z);
        return to.lengthSquared() < 1 ? null : to.normalize();
    }

    /** The bearing turns by this much every tick, and is drawn turning at this rate in between. */
    @Override
    public float getAngularSpeed() {
        return level != null && level.isClientSide ? step * ServerSpeedProvider.get() + clientAngleDiff / 3 : step;
    }

    private void updateSignal() {
        int before = getSignalPower();
        RadioArrayReceiver receiver = movedContraption == null ? null : DishArrayMovement.receiver(movedContraption.getContraption());
        this.signal = receiver != null && receiver.isActive() ? SignalReport.strongest(receiver) : null;
        this.signalPercentage = receiver == null ? -1 : signal == null ? 0 : signal.percentage();
        this.frequency = receiver == null ? "" : receiver.frequency.getFrequency() + receiver.frequency.getModulation().shorthand;
        if (getSignalPower() != before) level.updateNeighbourForOutputSignal(worldPosition, getBlockState().getBlock());
    }

    // ---- Data ---- \\

    @Override
    public void write(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        if (target != null) DishTarget.CODEC.encodeStart(NbtOps.INSTANCE, target).ifSuccess(encoded -> tag.put("Target", encoded));
        if (clientPacket) {
            tag.putFloat("Step", step);
            tag.putFloat("Error", error);
            tag.putInt("Signal", signalPercentage);
            tag.putString("Frequency", frequency);

            ListTag list = new ListTag();
            if (movedContraption != null) for (RadioArrayTransmitter array : DishArrayMovement.transmitters(movedContraption.getContraption())) {
                if (array.tilt == null) continue;
                CompoundTag entry = new CompoundTag();
                entry.putUUID("Array", array.getReference());
                entry.putFloat("X", array.tilt.x);
                entry.putFloat("Y", array.tilt.y);
                entry.putFloat("Z", array.tilt.z);
                entry.putFloat("W", array.tilt.w);
                list.add(entry);
            }
            tag.put("Tilts", list);
        }
        super.write(tag, registries, clientPacket);
    }

    @Override
    protected void read(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        this.target = tag.contains("Target") ? DishTarget.CODEC.parse(NbtOps.INSTANCE, tag.get("Target")).result().orElse(null) : null;
        if (clientPacket) {
            this.step = tag.getFloat("Step");
            this.error = tag.getFloat("Error");
            this.signalPercentage = tag.getInt("Signal");
            this.frequency = tag.getString("Frequency");

            tilts.clear();
            for (Tag element : tag.getList("Tilts", Tag.TAG_COMPOUND)) {
                CompoundTag entry = (CompoundTag) element;
                tilts.put(entry.getUUID("Array"), new Quaternionf(entry.getFloat("X"), entry.getFloat("Y"), entry.getFloat("Z"), entry.getFloat("W")));
            }
        }
        super.read(tag, registries, clientPacket);
    }

    // ---- Goggles ---- \\

    @Override
    public boolean addToGoggleTooltip(List<Component> tooltip, boolean isPlayerSneaking) {
        super.addToGoggleTooltip(tooltip, isPlayerSneaking);

        tooltip.add(Component.literal("    ").append(Component.translatable("goggles.handheldradio.tracking_bearing")));
        if (target == null) {
            if (error >= 0) line(tooltip, "beacon", null, ChatFormatting.GOLD);
            else line(tooltip, "none", null, ChatFormatting.GRAY);
        } else {
            line(tooltip, "target", target.position().toShortString(), ChatFormatting.GRAY);
        }
        if (target != null && running && error < 0) line(tooltip, "no_array", null, ChatFormatting.GOLD);
        if (error >= 0) {
            if (error <= LOCKED) line(tooltip, "locked", null, ChatFormatting.GREEN);
            else line(tooltip, "turning", String.valueOf(Math.round(error)), ChatFormatting.GRAY);
        }
        if (signalPercentage >= 0) line(tooltip, "signal", String.valueOf(signalPercentage), ChatFormatting.GRAY);
        return true;
    }

    private static void line(List<Component> tooltip, String key, @Nullable String value, ChatFormatting colour) {
        String full = "goggles.handheldradio.tracking_bearing." + key;
        tooltip.add(Component.literal("     ").append((value == null
                ? Component.translatable(full)
                : Component.translatable(full, Component.literal(value).withStyle(ChatFormatting.AQUA))).withStyle(colour)));
    }
}
