package com.codinglitch.simpleradio.core.central;

import com.codinglitch.simpleradio.SimpleRadioLibrary;
import com.codinglitch.simpleradio.SimpleRadioServerConfig;
import com.codinglitch.simpleradio.core.registry.SimpleRadioModules;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

import static com.codinglitch.simpleradio.core.SimpleRadioComponents.CHARGE;

/**
 * The rechargeable battery carried by handheld transceivers.
 *
 * <p>Charge is spent per tick of transmission, so capacity reads naturally as "seconds of talking times 20".
 * A fitted battery module raises the ceiling; a fitted solar module refills it in daylight. Both modules already
 * existed and described exactly this behaviour, so this is the implementation behind those descriptions.
 *
 * <p>A stack with no {@code CHARGE} component is treated as full rather than flat, so existing radios and newly
 * crafted ones do not arrive dead.
 */
public final class Batteries {
    private Batteries() {}

    private static SimpleRadioServerConfig.Battery config() {
        return SimpleRadioLibrary.SERVER_CONFIG.battery;
    }

    public static boolean enabled() {
        return config().enabled;
    }

    public static int capacity(ItemStack stack) {
        int perGrade = config().capacityPerGrade * Upgrades.strength(stack, SimpleRadioModules.BATTERY);
        return Math.max(1, config().capacity + perGrade);
    }

    public static int charge(ItemStack stack) {
        if (!enabled()) return capacity(stack);

        // Absent means untouched, which means full: a freshly crafted radio should work.
        return Math.min(stack.getOrDefault(CHARGE, capacity(stack)), capacity(stack));
    }

    public static void setCharge(ItemStack stack, int charge) {
        stack.set(CHARGE, Math.max(0, Math.min(charge, capacity(stack))));
    }

    public static boolean isDead(ItemStack stack) {
        return enabled() && charge(stack) <= 0;
    }

    /**
     * @return whether the full amount could be spent. A partial drain still empties the battery.
     */
    public static boolean drain(ItemStack stack, int amount) {
        if (!enabled() || amount <= 0) return true;

        int remaining = charge(stack);
        setCharge(stack, remaining - amount);
        return remaining >= amount;
    }

    public static void recharge(ItemStack stack, int amount) {
        if (!enabled() || amount <= 0) return;

        setCharge(stack, charge(stack) + amount);
    }

    /**
     * Applies one tick of solar charging. Requires daylight and a clear view of the sky, so a radio in a pocket
     * underground stays flat no matter how many solar modules are fitted.
     */
    public static void tickSolar(ItemStack stack, Entity entity) {
        if (!enabled()) return;

        int strength = Upgrades.strength(stack, SimpleRadioModules.SOLAR);
        if (strength == 0) return;

        Level level = entity.level();
        if (!level.isDay() || level.isRaining()) return;
        if (!level.canSeeSky(entity.blockPosition())) return;

        recharge(stack, config().solarPerGrade * strength);
    }

    /**
     * Spends the cost of one tick of use. Creative players are exempt, matching how vanilla treats durability.
     *
     * <p>Transmission cost tracks how much is actually being said rather than merely whether the key is held, so
     * an open mic in a quiet room is cheap and shouting is not.
     *
     * @param activity the transmitting router's current activity, or 0 when not transmitting
     */
    public static boolean tickDrain(ItemStack stack, Entity entity, boolean transmitting, float activity) {
        if (!enabled()) return true;
        if (entity instanceof Player player && player.getAbilities().instabuild) return true;

        if (!transmitting) return drain(stack, config().idleDrainPerTick);

        return drain(stack, transmissionCost(activity));
    }

    /**
     * @return the charge one tick of transmission costs at this activity level, never less than the configured
     * floor and never zero, so a held key always drains something.
     */
    public static int transmissionCost(float activity) {
        double floor = Math.max(0d, Math.min(1d, config().minimumDrain));
        double scaled = floor + (1d - floor) * normalisedActivity(activity);

        return Math.max(1, (int) Math.round(config().drainPerTick * scaled));
    }

    /**
     * Router activity is reported on the same scale the redstone output uses, so it is normalised the same way.
     */
    private static float normalisedActivity(float activity) {
        float ceiling = (float) (SimpleRadioLibrary.SERVER_CONFIG.router.activityRedstoneFactor * 15d);
        if (ceiling <= 0) return 1f;

        return Math.max(0f, Math.min(1f, activity / ceiling));
    }
}
