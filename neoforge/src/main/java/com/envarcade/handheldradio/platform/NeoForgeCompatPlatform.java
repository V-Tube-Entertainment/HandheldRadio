package com.envarcade.handheldradio.platform;

import com.envarcade.handheldradio.compat.SableCompat;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import java.util.UUID;
import com.envarcade.handheldradio.CompatCore;
import com.envarcade.handheldradio.central.WorldlyPosition;
import com.envarcade.handheldradio.compat.CCCompat;
import com.envarcade.handheldradio.compat.CosmonauticsCompat;
import com.envarcade.handheldradio.compat.EtchedCompat;
import com.envarcade.handheldradio.compat.create.CreateCompat;
import com.envarcade.handheldradio.compat.CuriosCompat;
import com.envarcade.handheldradio.platform.services.CompatPlatform;
import com.envarcade.handheldradio.radio.RadioManager;
import com.envarcade.handheldradio.radio.RadioSource;
import com.envarcade.handheldradio.radio.RadioSpeaker;
import net.minecraft.core.HolderLookup;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.joml.Quaternionf;

import java.util.function.Predicate;

public class NeoForgeCompatPlatform implements CompatPlatform {
    @Override
    public UUID vehicleAt(Level level, BlockPos pos) {
        return CompatCore.SABLE.enabled ? SableCompat.vehicleAt(level, pos) : null;
    }

    @Override
    public UUID trainArriving(Level level, BlockPos station) {
        return CompatCore.CREATE.enabled ? CreateCompat.trainArriving(level, station) : null;
    }

    @Override
    public void onData(RadioSpeaker channel, RadioSource source, short[] decoded) {

    }

    @Override
    public WorldlyPosition modifyPosition(WorldlyPosition position) {

        // ---- Valkyrien Skies ---- \\
        if (CompatCore.VALKYRIEN_SKIES.enabled) {
        }

        return position;
    }

    @Override
    public Quaternionf modifyRotation(WorldlyPosition position, Quaternionf rotation) {

        // ---- Valkyrien Skies ---- \\
        if (CompatCore.VALKYRIEN_SKIES.enabled) {
        }

        return rotation;
    }

    @Override
    public Double orbitalDistance(WorldlyPosition from, WorldlyPosition to) {
        if (CompatCore.COSMONAUTICS.isLoaded && CompatCore.COSMONAUTICS.enabled) {
            return CosmonauticsCompat.orbitalDistance(from, to);
        }

        return null;
    }

    @Override
    public boolean isApart(WorldlyPosition one, WorldlyPosition other) {
        return CompatCore.COSMONAUTICS.isLoaded && CompatCore.COSMONAUTICS.enabled && CosmonauticsCompat.isApart(one, other);
    }

    @Override
    public RadioManager.CollectionResult verifyLocationCollection(WorldlyPosition location, Class<?> clazz) {
        return RadioManager.CollectionResult.PASS;
    }

    @Override
    public RadioManager.CollectionResult verifyEntityCollection(Entity entity, Predicate<ItemStack> inventoryCriteria) {
        if (CompatCore.CREATE.enabled) {
        }

        // Prevent router collection if it's in a curio slot
        if (CompatCore.CURIOS.isLoaded && entity instanceof Player player) {
            ItemStack stack = CuriosCompat.getAccessory(player, inventoryCriteria);
            if (stack != ItemStack.EMPTY) return RadioManager.CollectionResult.IGNORE;
        }

        return RadioManager.CollectionResult.PASS;
    }

    @Override
    public String getSound(HolderLookup.Provider provider, ItemStack stack) {
        if (CompatCore.ETCHED.isLoaded && CompatCore.ETCHED.enabled) {
            String sound = EtchedCompat.getSound(provider, stack);
            if (sound != null) return sound;
        }

        return null;
    }

    @Override
    public void postCompatibilityLoad() {
        if (CompatCore.CREATE.enabled) {
        }
    }

    @Override
    public void postInitialize() {
        if (CompatCore.CREATE.isLoaded && CompatCore.CREATE.fitsVersion) {
            CreateCompat.initialize();
        }

        if (CompatCore.CURIOS.isLoaded) {
            CuriosCompat.postInitialize();
        }
    }

    @Override
    public ItemStack getAccessory(Player player, Predicate<ItemStack> filter) {
        if (CompatCore.CURIOS.isLoaded) {
            return CuriosCompat.getAccessory(player, filter);
        }

        return ItemStack.EMPTY;
    }
}