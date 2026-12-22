package com.envarcade.handheldradio.core.central;

import com.envarcade.handheldradio.SimpleRadioLibrary;
import com.envarcade.handheldradio.central.InstalledModule;
import com.envarcade.handheldradio.central.Module;
import com.envarcade.handheldradio.core.registry.SimpleRadioModules;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

import static com.envarcade.handheldradio.core.SimpleRadioComponents.UPGRADES;

/**
 * Reading and writing the upgrade modules fitted to a radio.
 *
 * <p>Upgrades live on the {@code UPGRADES} data component of an item stack, and are mirrored into block entity NBT
 * for placed blocks. The strength of an effect is the summed grade of every installed module of that kind, so
 * fitting two modules of the same type stacks rather than the better one simply winning.
 */
public final class Upgrades {
    private Upgrades() {}

    // ---- Access ---- \\

    public static List<InstalledModule> get(ItemStack stack) {
        if (stack == null || stack.isEmpty()) return List.of();
        return stack.getOrDefault(UPGRADES, List.of());
    }

    public static void set(ItemStack stack, List<InstalledModule> modules) {
        if (modules.isEmpty()) {
            stack.remove(UPGRADES);
        } else {
            stack.set(UPGRADES, List.copyOf(modules));
        }
    }

    /**
     * @return whether another module still fits, respecting the configured capacity.
     */
    public static boolean hasRoom(ItemStack stack) {
        return get(stack).size() < SimpleRadioLibrary.SERVER_CONFIG.upgrades.capacity;
    }

    public static boolean install(ItemStack stack, InstalledModule module) {
        if (!hasRoom(stack)) return false;

        List<InstalledModule> modules = new ArrayList<>(get(stack));
        modules.add(module);
        set(stack, modules);
        return true;
    }

    // ---- Strength ---- \\

    /**
     * @return the summed grade strength of every installed module of this type, or 0 if none are fitted.
     */
    public static int strength(List<InstalledModule> modules, Module type) {
        if (!SimpleRadioLibrary.SERVER_CONFIG.upgrades.enabled) return 0;
        if (type == null || modules.isEmpty()) return 0;

        int total = 0;
        for (InstalledModule installed : modules) {
            if (type.identifier.equals(installed.module())) total += installed.grade().getStrength();
        }
        return total;
    }

    public static int strength(ItemStack stack, Module type) {
        return strength(get(stack), type);
    }

    /**
     * The multiplier a range module applies to transmission or reception power.
     *
     * @return 1 when no range module is fitted, higher otherwise.
     */
    public static float rangeMultiplier(List<InstalledModule> modules) {
        int strength = strength(modules, SimpleRadioModules.RANGE);
        if (strength == 0) return 1f;

        return 1f + (float) (strength * SimpleRadioLibrary.SERVER_CONFIG.upgrades.rangePerGrade);
    }

    /**
     * The multiplier a clarity module applies to computed interference severity.
     *
     * @return 1 when no clarity module is fitted, down towards 0 as more are fitted.
     */
    public static double clarityMultiplier(List<InstalledModule> modules) {
        int strength = strength(modules, SimpleRadioModules.CLARITY);
        if (strength == 0) return 1d;

        double reduction = strength * SimpleRadioLibrary.SERVER_CONFIG.upgrades.clarityPerGrade;
        return Math.max(0d, 1d - reduction);
    }

}
