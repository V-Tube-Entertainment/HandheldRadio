package com.codinglitch.simpleradio.compat;

import gg.moonflower.etched.api.record.PlayableRecord;
import gg.moonflower.etched.api.record.TrackData;
import net.minecraft.core.HolderLookup;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Server-side half of the Etched integration.
 *
 * <p>Etched records carry a streamable URL rather than a registered sound event, so the "sound" a radio carries
 * for one is simply that URL. {@link com.codinglitch.simpleradio.client.ClientRadioManager} already falls back to
 * the client compat layer whenever a sound string does not resolve to a registered {@code SoundEvent}, which is
 * exactly the case here.
 */
public class EtchedCompat {
    /**
     * @return the URL of the first track on this record, or null when the stack is not a playable record or has
     * no valid track. Only the first track is used: a radio broadcasts one thing at a time, and album handling
     * would need a queue this layer has nowhere to keep.
     */
    @Nullable
    public static String getSound(HolderLookup.Provider provider, ItemStack stack) {
        if (stack == null || stack.isEmpty()) return null;
        if (!PlayableRecord.isPlayableRecord(stack)) return null;

        List<TrackData> tracks = PlayableRecord.getTracks(provider, stack);
        if (tracks == null || tracks.isEmpty()) return null;

        TrackData track = tracks.getFirst();
        if (track == null || !track.isValid()) return null;

        String url = track.url();
        return url == null || url.isEmpty() ? null : url;
    }
}
