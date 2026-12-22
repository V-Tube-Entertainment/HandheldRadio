package com.envarcade.handheldradio.platform;

import com.envarcade.handheldradio.CompatCore;
import com.envarcade.handheldradio.central.WorldlyPosition;
import com.envarcade.handheldradio.compat.CCCompat;
import com.envarcade.handheldradio.compat.InteractionCompat;
import com.envarcade.handheldradio.compat.TrinketsCompat;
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

public class FabricCompatPlatform implements CompatPlatform {
    @Override
    public void onData(RadioSpeaker channel, RadioSource source, short[] decoded) {

        // ---- Voice Chat Interaction ---- \\
        if (CompatCore.VC_INTERACTION.enabled) {
            InteractionCompat.onData(channel, source, decoded);
        }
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
    public String getSound(HolderLookup.Provider provider, ItemStack stack) {
        return null;
    }

    @Override
    public void postInitialize() {
        if (CompatCore.COMPUTER_CRAFT.isLoaded) {
            CCCompat.postInitialize();
        }

        if (CompatCore.TRINKETS.isLoaded) {
            TrinketsCompat.postInitialize();
        }
    }

    @Override
    public void postCompatibilityLoad() {

    }

    @Override
    public RadioManager.CollectionResult verifyLocationCollection(WorldlyPosition location, Class<?> clazz) {
        return RadioManager.CollectionResult.PASS;
    }

    @Override
    public RadioManager.CollectionResult verifyEntityCollection(Entity entity, Predicate<ItemStack> inventoryCriteria) {

        // Prevent router collection if it's in a trinket slot
        if (CompatCore.TRINKETS.isLoaded && entity instanceof Player player) {
            ItemStack stack = TrinketsCompat.getAccessory(player, inventoryCriteria);
            if (stack != ItemStack.EMPTY) return RadioManager.CollectionResult.IGNORE;
        }

        return RadioManager.CollectionResult.PASS;
    }

    @Override
    public ItemStack getAccessory(Player player, Predicate<ItemStack> filter) {
        if (CompatCore.TRINKETS.isLoaded) {
            return TrinketsCompat.getAccessory(player, filter);
        }

        return ItemStack.EMPTY;
    }
}
