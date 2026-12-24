package com.envarcade.handheldradio.compat.create;

import com.envarcade.handheldradio.CompatCore;
import com.envarcade.handheldradio.SimpleRadioApi;
import com.envarcade.handheldradio.central.WorldlyPosition;
import com.envarcade.handheldradio.core.registry.SimpleRadioBlocks;
import com.envarcade.handheldradio.core.registry.SimpleRadioSounds;
import com.envarcade.handheldradio.core.registry.blocks.IntercomBlock;
import com.envarcade.handheldradio.platform.Services;
import com.envarcade.handheldradio.radio.Intercom;
import com.envarcade.handheldradio.radio.RadioListener;
import com.envarcade.handheldradio.radio.RadioSpeaker;
import com.simibubi.create.api.behaviour.movement.MovementBehaviour;
import com.simibubi.create.content.contraptions.AbstractContraptionEntity;
import com.simibubi.create.content.contraptions.Contraption;
import com.simibubi.create.content.contraptions.behaviour.MovementContext;
import com.simibubi.create.content.contraptions.behaviour.SimpleBlockMovingInteraction;
import com.simibubi.create.content.trains.entity.CarriageContraptionEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import java.util.UUID;

/** Keeps an intercom working aboard a train or anything else Create moves. */
public class IntercomMovement implements MovementBehaviour {

    private static class Carried {
        private final AbstractContraptionEntity entity;
        private final UUID reference;
        private final Intercom intercom;

        private Carried(MovementContext context, UUID reference) {
            this.entity = context.contraption.entity;
            this.reference = reference;

            WorldlyPosition location = WorldlyPosition.of(context.position.toVector3f(), context.world);
            RadioListener listener = (RadioListener) SimpleRadioBlocks.INTERCOM.getOrCreateListener(location, reference, context.state);
            RadioSpeaker speaker = (RadioSpeaker) SimpleRadioBlocks.INTERCOM.getOrCreateSpeaker(location, reference, context.state);
            listener.carrier = speaker.carrier = () -> !entity.isRemoved();
            this.intercom = Intercom.connect(listener, speaker);
        }

        private boolean holds() {
            return intercom.isValid();
        }

        private void release() {
            if (!holds()) return;
            SimpleRadioBlocks.INTERCOM.stopListening(reference, false);
            SimpleRadioBlocks.INTERCOM.stopSpeaking(reference, false);
            intercom.disconnect();
        }
    }

    /** One that is on a vehicle belongs to that, and the cars of a train belong together. */
    private static UUID vehicle(AbstractContraptionEntity entity) {
        UUID vehicle = Services.COMPAT.vehicleAt(entity.level(), entity.blockPosition());
        if (vehicle != null) return vehicle;
        return entity instanceof CarriageContraptionEntity carriage && carriage.trainId != null ? carriage.trainId : entity.getUUID();
    }

    private static void release(MovementContext context) {
        if (context.temporaryData instanceof Carried carried) carried.release();
        context.temporaryData = null;
    }

    @Override
    public void tick(MovementContext context) {
        AbstractContraptionEntity entity = context.contraption.entity;
        if (context.world.isClientSide || entity == null || entity.isRemoved()) return;
        if (!CompatCore.CREATE.enabled) {
            release(context);
            return;
        }

        Carried carried = context.temporaryData instanceof Carried before && before.holds() ? before : null;
        if (carried == null) {
            CompoundTag tag = context.blockEntityData;
            if (tag == null || context.position == null || !tag.hasUUID("reference")) return;
            // Its own block is still letting go of it.
            if (SimpleRadioApi.getRouterSided(tag.getUUID("reference"), false) != null) return;
            context.temporaryData = carried = new Carried(context, tag.getUUID("reference"));
        }

        Vec3 position = CompatCore.projectPoint(entity.level(), entity.toGlobalVector(Vec3.atCenterOf(context.localPos), 1));
        WorldlyPosition location = WorldlyPosition.of(position.toVector3f(), entity.level());
        Intercom intercom = carried.intercom;
        intercom.listener.setPosition(location);
        intercom.speaker.setPosition(location);
        intercom.speaker.updateLocation(location);

        // Its context keeps the state it left with, whatever has been switched since.
        var block = context.contraption.getBlocks().get(context.localPos);
        intercom.talking = !context.disabled && block != null && block.state().getValue(IntercomBlock.TALKING);
        intercom.vehicle = vehicle(entity);
    }

    @Override
    public boolean mustTickWhileDisabled() {
        return true;
    }

    @Override
    public void stopMoving(MovementContext context) {
        release(context);
    }

    @Override
    public boolean disableBlockEntityRendering() {
        return true;
    }

    /** Switches one on or off from inside. */
    public static class Switch extends SimpleBlockMovingInteraction {
        @Override
        protected BlockState handle(Player player, Contraption contraption, BlockPos pos, BlockState state) {
            playSound(player, SimpleRadioSounds.PRESS_MICROPHONE, state.getValue(IntercomBlock.TALKING) ? 0.9f : 1.1f);
            return state.cycle(IntercomBlock.TALKING);
        }
    }
}
