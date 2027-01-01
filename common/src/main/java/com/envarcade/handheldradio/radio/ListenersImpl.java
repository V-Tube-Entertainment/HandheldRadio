package com.envarcade.handheldradio.radio;

import com.envarcade.handheldradio.CommonSimpleRadio;
import com.envarcade.handheldradio.central.WorldlyPosition;
import com.envarcade.handheldradio.client.ClientRadioManager;
import com.envarcade.handheldradio.core.Listeners;
import com.envarcade.handheldradio.routers.Listener;
import com.envarcade.handheldradio.routers.RouterContainer;
import com.envarcade.handheldradio.routers.Speaker;
import net.minecraft.world.entity.Entity;
import org.jetbrains.annotations.Nullable;

import java.util.*;
import java.util.function.Predicate;

public class ListenersImpl implements Listeners {
    private final RouterContainer<Listener> LISTENERS = new RouterContainer<>();

    public void garbageCollect() {
        RadioManager.validate(LISTENERS);
    }
    public void close() {
        LISTENERS.clear();
    }

    @Override
    public List<Listener> get() {
        return new ArrayList<>(LISTENERS);
    }
    @Override
    public RouterContainer<Listener> contents() {
        return LISTENERS;
    }

    @Override
    public Map<Float, Listener> getAt(WorldlyPosition at) {
        TreeMap<Float, Listener> qualified = new TreeMap<>();
        for (Listener listener : get()) {
            // The location rather than the owner's own position, which is not a world one while riding a sub-level.
            WorldlyPosition position = listener.getLocation();
            if (position == null) continue;

            float distance = position.distance(at);
            if (distance > listener.getRange()) continue;

            // Radios in the same inventory are equally far away, and none of them may push out another.
            while (qualified.containsKey(distance)) distance = Math.nextUp(distance);
            qualified.put(distance, listener);
        }
        return qualified;
    }

    @Override
    public RadioListener get(Entity owner) {
        return get(listener -> owner.equals(listener.getOwner()));
    }
    @Override
    public RadioListener get(WorldlyPosition location) {
        return get(listener -> location.equals(listener.getPosition()));
    }
    @Override
    public RadioListener get(UUID id) {
        return get(listener -> id.equals(listener.getReference()));
    }
    @Override
    public RadioListener get(Predicate<Listener> filter) {
        Optional<Listener> result = LISTENERS.stream().filter(filter).findFirst();
        return (RadioListener) result.orElse(null);
    }

    @Override
    public RadioListener getOrCreate(Entity owner, @Nullable UUID id) {
        boolean isClient = owner.level().isClientSide;

        RadioListener listener = null;//isClient ? ClientRadioManager.getListener(owner) : getListener(owner);
        if (listener == null) listener = isClient ? ClientRadioManager.INSTANCE.getListener(id) : get(id);

        return listener != null ? listener : new RadioListener(owner, id);
    }

    @Override
    public RadioListener getOrCreate(Entity owner) { return getOrCreate(owner, null); }
    @Override
    public RadioListener getOrCreate(WorldlyPosition location, @Nullable UUID id) {
        boolean isClient = location.level.isClientSide;

        RadioListener listener = null;//isClient ? ClientRadioManager.getListener(location) : getListener(location);
        if (listener == null) listener = isClient ? ClientRadioManager.INSTANCE.getListener(id) : get(id);

        return listener != null ? listener : new RadioListener(location, id);
    }
    @Override
    public RadioListener getOrCreate(WorldlyPosition location) { return getOrCreate(location, null); }

    @Override
    public RadioListener register(Listener listener) {
        if (listener.getPosition() != null) {
            if (listener.getPosition().isClientSide()) {
                CommonSimpleRadio.warn("Attempted to register a client-sided Listener on the server; cancelling");
                return null;
            }
        }

        LISTENERS.add(listener);
        return (RadioListener) listener;
    }
}
