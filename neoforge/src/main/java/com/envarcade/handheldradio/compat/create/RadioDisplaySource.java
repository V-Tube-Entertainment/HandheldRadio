package com.envarcade.handheldradio.compat.create;

import com.envarcade.handheldradio.central.Frequency;
import com.envarcade.handheldradio.core.registry.blocks.CatalyzingBlockEntity;
import com.simibubi.create.content.redstone.displayLink.DisplayLinkContext;
import com.simibubi.create.content.redstone.displayLink.source.SingleLineDisplaySource;
import com.simibubi.create.content.redstone.displayLink.target.DisplayTargetStats;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

/** Shows what a receiver, a dish array, or the array on a tracking bearing is picking up. */
public class RadioDisplaySource extends SingleLineDisplaySource {
    private final boolean showsFrequency;

    public RadioDisplaySource(boolean showsFrequency) {
        this.showsFrequency = showsFrequency;
    }

    @Override
    protected MutableComponent provideLine(DisplayLinkContext context, DisplayTargetStats stats) {
        String frequency;
        int percentage;
        if (context.getSourceBlockEntity() instanceof TrackingBearingBlockEntity bearing) {
            frequency = bearing.getFrequencyName();
            percentage = bearing.getSignalPercentage();
        } else if (context.getSourceBlockEntity() instanceof CatalyzingBlockEntity radio) {
            Frequency on = radio.frequency;
            frequency = on == null ? "" : on.getFrequency() + on.getModulation().shorthand;
            percentage = radio.signal == null ? 0 : radio.signal.percentage();
        } else {
            return EMPTY_LINE;
        }
        return Component.literal(showsFrequency ? frequency : Math.max(0, percentage) + "%");
    }

    @Override
    protected boolean allowsLabeling(DisplayLinkContext context) {
        return true;
    }

    @Override
    public int getPassiveRefreshTicks() {
        return 20;
    }

    @Override
    protected String getTranslationKey() {
        return showsFrequency ? "radio_frequency" : "radio_signal";
    }
}
