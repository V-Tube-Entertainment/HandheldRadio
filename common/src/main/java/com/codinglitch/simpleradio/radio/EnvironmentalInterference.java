package com.codinglitch.simpleradio.radio;

import com.codinglitch.simpleradio.SimpleRadioLibrary;
import com.codinglitch.simpleradio.SimpleRadioServerConfig;
import com.codinglitch.simpleradio.central.Frequency;
import com.codinglitch.simpleradio.central.WorldlyPosition;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;

/**
 * Computes the extra transmission diminishment the world imposes on a radio hop.
 *
 * <p>Two effects are modelled, both expressed in the same units as
 * {@link com.codinglitch.simpleradio.central.FrequencingType#transmissionDiminishment} (power lost per block):
 * <ul>
 *     <li><b>Weather</b> — rain and especially thunderstorms add diminishment. Amplitude modulation suffers the
 *     full penalty while frequency modulation shrugs most of it off, which is the trade that makes AM's longer
 *     reach cost something.</li>
 *     <li><b>Sky clearance and altitude</b> — a position with an open view of the sky transmits better the higher
 *     it sits, while one that is roofed over or buried is penalised. This is what makes building a tall antenna
 *     out in the open worthwhile rather than simply climbing to a high Y level inside a mountain.</li>
 * </ul>
 *
 * <p>Both endpoints of a hop are sampled and averaged, so a transmitter high in clear air can partly carry a
 * receiver that is buried or rained on.
 */
public final class EnvironmentalInterference {
    private EnvironmentalInterference() {}

    /**
     * @param from the sending end of the hop
     * @param to the receiving end of the hop
     * @param baseDiminishment the diminishment the hop would suffer with no environmental effects
     * @param modulation the modulation being transmitted on, which decides weather susceptibility
     * @return the amount to add to {@code baseDiminishment}. May be negative, when clear high air is a net benefit.
     */
    public static double modify(WorldlyPosition from, WorldlyPosition to, double baseDiminishment, Frequency.Modulation modulation) {
        SimpleRadioServerConfig.Environment config = SimpleRadioLibrary.SERVER_CONFIG.environment;
        if (!config.enabled) return 0;

        return (sample(from, baseDiminishment, modulation, config) + sample(to, baseDiminishment, modulation, config)) / 2d;
    }

    private static double sample(WorldlyPosition position, double baseDiminishment, Frequency.Modulation modulation, SimpleRadioServerConfig.Environment config) {
        if (position == null || position.level == null) return 0;

        return weather(position, modulation, config) + clearance(position, baseDiminishment, config);
    }

    private static double weather(WorldlyPosition position, Frequency.Modulation modulation, SimpleRadioServerConfig.Environment config) {
        Level level = position.level;
        if (!level.isRaining()) return 0;

        double interference;
        if (level.isThundering()) {
            // Thunder is level-wide, so it needs no positional check and supersedes plain rain.
            interference = config.thunderInterference;
        } else {
            // Deliberately the projected position rather than realLocation(): a radio riding a sub-level
            // (Sable/Create Aeronautics) is physically out in the weather, even though the blocks backing it live
            // in the plot grid where it never rains. Unloaded chunks are skipped so this never forces a chunk load.
            BlockPos pos = position.blockPos();
            if (!level.isLoaded(pos)) return 0;
            if (!level.isRainingAt(pos)) return 0;

            interference = config.rainInterference;
        }

        // FM is largely immune to the amplitude noise that weather introduces; AM takes it in full.
        if (modulation == Frequency.Modulation.FREQUENCY) {
            interference *= config.frequencyWeatherResistance;
        }

        return interference;
    }

    private static double clearance(WorldlyPosition position, double baseDiminishment, SimpleRadioServerConfig.Environment config) {
        Level level = position.level;

        // Projected position for the same reason as the weather check; an airship's altitude and exposure are
        // where it flies, not where its blocks are stored.
        BlockPos pos = position.blockPos();
        if (!level.isLoaded(pos)) return 0;

        int baseline = config.altitudeBaseline;
        double y = position.y;

        if (!level.canSeeSky(pos)) {
            if (config.obstructedPenalty == 0) return 0;

            // Roofed over is bad; roofed over and buried is worse.
            int bottom = level.getMinBuildHeight();
            double depth = baseline <= bottom ? 0 : Math.min(1d, Math.max(0d, (baseline - y) / (baseline - bottom)));

            return config.obstructedPenalty * (1d + depth);
        }

        if (config.altitudeBenefit == 0) return 0;
        if (y <= baseline) return 0;

        int optimum = config.altitudeOptimum;
        double progress = optimum <= baseline ? 1d : Math.min(1d, (y - baseline) / (optimum - baseline));

        return -baseDiminishment * config.altitudeBenefit * progress;
    }
}
