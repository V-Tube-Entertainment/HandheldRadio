package com.envarcade.handheldradio.core.registry;

import com.envarcade.handheldradio.SimpleRadioApi;
import com.envarcade.handheldradio.central.Catalyst;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class CatalystRegistry {
    private static final HashMap<ResourceLocation, Catalyst> CATALYSTS = new HashMap<>();

    public static List<Catalyst> getCatalysts() {
        return CATALYSTS.values().stream().toList();
    }

    public static Catalyst get(ResourceLocation location) {
        return CATALYSTS.get(location);
    }

    public static Catalyst get(Item item) {
        for (Map.Entry<ResourceLocation, Catalyst> entry : CATALYSTS.entrySet()) {
            Catalyst catalyst = entry.getValue();
            if (catalyst.associate == item) return catalyst;
        }

        return null;
    }

    /** Takes over the catalysts of the server that this client is on. */
    public static void replaceAll(List<Catalyst> catalysts) {
        CATALYSTS.clear();
        catalysts.forEach(catalyst -> CATALYSTS.put(catalyst.location, catalyst));
    }

    public static Catalyst register(ResourceLocation location, Catalyst catalyst) {
        catalyst.location = location;

        if (CATALYSTS.get(location) != null) {
            SimpleRadioApi.getInstance().warn("A conflicting catalyst for {} already exists and will be overwritten!", location);
        }

        CATALYSTS.put(location, catalyst);
        return catalyst;
    }
}
