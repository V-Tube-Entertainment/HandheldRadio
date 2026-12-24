package com.envarcade.handheldradio.compat.create;

import com.envarcade.handheldradio.CompatCore;
import com.envarcade.handheldradio.SimpleRadioApi;
import com.envarcade.handheldradio.central.Frequency;
import com.envarcade.handheldradio.central.InstalledModule;
import com.envarcade.handheldradio.central.WorldlyPosition;
import com.envarcade.handheldradio.core.registry.SimpleRadioBlocks;
import com.envarcade.handheldradio.radio.RadioArrayReceiver;
import com.envarcade.handheldradio.radio.RadioArrayTransmitter;
import com.envarcade.handheldradio.radio.RadioRouter;
import com.simibubi.create.api.behaviour.movement.MovementBehaviour;
import com.simibubi.create.content.contraptions.AbstractContraptionEntity;
import com.simibubi.create.content.contraptions.Contraption;
import com.simibubi.create.content.contraptions.behaviour.MovementContext;
import com.simibubi.create.content.contraptions.render.ContraptionMatrices;
import com.simibubi.create.foundation.virtualWorld.VirtualRenderWorld;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix3f;
import org.joml.Quaternionf;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.function.BooleanSupplier;

/**
 * Keeps a dish array working while a Create contraption is moving it. The block itself does not exist meanwhile, so its
 * routers are run from here under the same reference, which is also what keeps its wires connected.
 */
public class DishArrayMovement implements MovementBehaviour {

    /** The routers of one moving array. */
    private static class Carried implements BooleanSupplier {
        private final AbstractContraptionEntity entity;
        private final Frequency frequency;
        private final RadioArrayReceiver receiver;
        private final RadioArrayTransmitter transmitter;

        private Carried(MovementContext context, Frequency frequency) {
            CompoundTag tag = context.blockEntityData;
            WorldlyPosition location = WorldlyPosition.of(context.position.toVector3f(), context.world);

            this.entity = context.contraption.entity;
            this.frequency = frequency;
            this.receiver = SimpleRadioBlocks.DISH_ARRAY.getOrCreateReceiver(location, frequency, tag.getUUID("reference"), context.state);
            this.transmitter = SimpleRadioBlocks.DISH_ARRAY.getOrCreateTransmitter(location, frequency, tag.getUUID("reference"), context.state);

            receiver.transmitter = transmitter;
            receiver.size = transmitter.size = tag.getInt("size");
            receiver.setUpgrades(InstalledModule.load(tag));
            transmitter.setUpgrades(InstalledModule.load(tag));
            UUID cipher = tag.hasUUID("cipher") ? tag.getUUID("cipher") : null;
            receiver.setCipher(cipher);
            transmitter.setCipher(cipher);
            receiver.carrier = this;
            transmitter.carrier = this;
        }

        /** @return whether the contraption is still there to carry anything. */
        @Override
        public boolean getAsBoolean() {
            return !entity.isRemoved();
        }

        private boolean holds() {
            return receiver.carrier == this && transmitter.carrier == this && receiver.isValid() && transmitter.isValid();
        }

        private void place(BlockPos block, float partialTicks) {
            Level level = entity.level();
            Vec3 stored = entity.toGlobalVector(Vec3.atCenterOf(block), partialTicks);
            Vec3 position = CompatCore.projectPoint(level, stored);

            Quaternionf rotation = new Quaternionf().setFromNormalized(new Matrix3f(
                    entity.applyRotation(new Vec3(1, 0, 0), partialTicks).toVector3f(),
                    entity.applyRotation(new Vec3(0, 1, 0), partialTicks).toVector3f(),
                    entity.applyRotation(new Vec3(0, 0, 1), partialTicks).toVector3f()
            ));

            // A contraption can itself be on a vehicle, which turns it further.
            WorldlyPosition anchor = WorldlyPosition.of(stored.toVector3f(), level, BlockPos.containing(stored));
            Quaternionf vehicle = CompatCore.modifyRotation(anchor, null);
            if (vehicle != null) rotation.premul(vehicle);

            place(receiver, position, rotation, level);
            place(transmitter, position, rotation, level);
        }

        private static void place(RadioRouter router, Vec3 position, Quaternionf rotation, Level level) {
            router.setPosition(WorldlyPosition.of(position.toVector3f(), level));
            router.setRotation(rotation);
        }

        private void release() {
            if (!holds()) return;

            boolean isClient = entity.level().isClientSide;
            frequency.removeReceiver(receiver);
            frequency.removeTransmitter(transmitter);
            SimpleRadioApi.removeRouterSided(receiver, isClient);
            SimpleRadioApi.removeRouterSided(transmitter, isClient);
            receiver.invalidate();
            transmitter.invalidate();
        }
    }

    private static void release(MovementContext context) {
        if (context.temporaryData instanceof Carried carried) carried.release();
        context.temporaryData = null;
    }

    /**
     * Not done in {@link #startMoving}: the block is still in place at that point, and takes its routers with it when it
     * goes. Checking every tick also covers contraptions that have just been loaded.
     */
    private static Carried pickUp(MovementContext context) {
        if (context.temporaryData instanceof Carried carried && carried.holds()) return carried;

        CompoundTag tag = context.blockEntityData;
        if (tag == null || context.position == null || tag.getInt("size") == 0) return null;
        if (!tag.contains("frequency") || !tag.hasUUID("reference")) return null;

        SimpleRadioApi api = SimpleRadioApi.getInstance(context.world.isClientSide);
        Frequency frequency = api.frequencies().getOrCreate(tag.getString("frequency"), api.frequencies().modulationOf(tag.getString("modulation")));

        Carried carried = new Carried(context, frequency);
        context.temporaryData = carried;
        return carried;
    }

    /** @return the routers of every working array on this contraption. */
    static List<RadioArrayTransmitter> transmitters(Contraption contraption) {
        List<RadioArrayTransmitter> transmitters = new ArrayList<>();
        for (var actor : contraption.getActors()) {
            if (actor.right != null && actor.right.temporaryData instanceof Carried carried && carried.holds()) transmitters.add(carried.transmitter);
        }
        return transmitters;
    }

    @Nullable
    static RadioArrayReceiver receiver(Contraption contraption) {
        for (var actor : contraption.getActors()) {
            if (actor.right != null && actor.right.temporaryData instanceof Carried carried && carried.holds()) return carried.receiver;
        }
        return null;
    }

    @Override
    public void tick(MovementContext context) {
        if (context.contraption.entity == null || context.contraption.entity.isRemoved()) return;
        if (!CompatCore.CREATE.enabled) {
            release(context);
            return;
        }

        Carried carried = pickUp(context);
        if (carried == null) return;

        boolean working = !context.disabled && context.blockEntityData.contains("catalyst");
        carried.receiver.setActive(working);
        carried.transmitter.setActive(working);
        carried.place(context.localPos, 1);
    }

    /** Contraption controls can switch the array off, but it still has to be kept in the right place. */
    @Override
    public boolean mustTickWhileDisabled() {
        return true;
    }

    @Override
    public void stopMoving(MovementContext context) {
        release(context);
    }

    /** Draws nothing. Moves the array along between ticks, so that its wires do not stutter. */
    @Override
    @OnlyIn(Dist.CLIENT)
    public void renderInContraption(MovementContext context, VirtualRenderWorld renderWorld, ContraptionMatrices matrices, MultiBufferSource buffer) {
        if (context.temporaryData instanceof Carried carried && carried.holds() && !carried.entity.isRemoved()) {
            carried.place(context.localPos, Minecraft.getInstance().getTimer().getGameTimeDeltaPartialTick(false));
        }
    }
}
