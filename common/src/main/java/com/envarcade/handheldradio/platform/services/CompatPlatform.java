package com.envarcade.handheldradio.platform.services;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import java.util.UUID;
import com.envarcade.handheldradio.central.WorldlyPosition;
import net.minecraft.core.HolderLookup;
import com.envarcade.handheldradio.radio.RadioManager;
import com.envarcade.handheldradio.radio.RadioSource;
import com.envarcade.handheldradio.radio.RadioSpeaker;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.joml.Quaternionf;

import java.util.function.Predicate;

public interface CompatPlatform {
    void postInitialize();
    void postCompatibilityLoad();

    void onData(RadioSpeaker channel, RadioSource source, short[] decoded);

    WorldlyPosition modifyPosition(WorldlyPosition position);
    Quaternionf modifyRotation(WorldlyPosition position, Quaternionf rotation);

    /**
     * The real separation between two positions in a shared orbital frame, in blocks, for mods that model
     * dimensions as celestial bodies.
     *
     * @return null when both are in the same world, or the installed mods do not know where one of them is.
     */
    default Double orbitalDistance(WorldlyPosition from, WorldlyPosition to) { return null; }

    /** @return whether these are in separate places in space that merely share a dimension, so its coordinates say nothing about how they lie. */
    default boolean isApart(WorldlyPosition one, WorldlyPosition other) { return false; }

    /**
     * @return the same for every block of one vehicle, including anything coupled to it, or null for blocks that are not
     * on a vehicle.
     */
    default UUID vehicleAt(Level level, BlockPos pos) { return null; }

    /** @return the train stopping at the station in this place, or null if there is no such station or train. */
    default UUID trainArriving(Level level, BlockPos station) { return null; }

    RadioManager.CollectionResult verifyLocationCollection(WorldlyPosition location, Class<?> clazz);
    RadioManager.CollectionResult verifyEntityCollection(Entity entity, Predicate<ItemStack> inventoryCriteria);

    /**
     * @param provider registry access, needed by mods whose discs store tracks as components
     * @return a sound identifier or streamable URL for this stack, or null/empty when it holds no audio
     */
    String getSound(HolderLookup.Provider provider, ItemStack stack);

	ItemStack getAccessory(Player player, Predicate<ItemStack> filter);
}