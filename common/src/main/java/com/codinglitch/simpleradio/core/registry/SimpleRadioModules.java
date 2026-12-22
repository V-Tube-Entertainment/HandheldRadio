package com.codinglitch.simpleradio.core.registry;

import com.codinglitch.simpleradio.CommonSimpleRadio;
import com.codinglitch.simpleradio.central.Module;
import net.minecraft.resources.ResourceLocation;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.List;

public class SimpleRadioModules {
    private static final Map<ResourceLocation, Module> MODULES = new LinkedHashMap<>();

    public static final Module RANGE = register(CommonSimpleRadio.id("range"), new Module(
            CommonSimpleRadio.id("range"),
            Module.Type.TRANSMITTING, Module.Type.RECEIVING
    ));
    public static final Module CLARITY = register(CommonSimpleRadio.id("clarity"), new Module(
            CommonSimpleRadio.id("clarity"),
            Module.Type.EMITTING
    ));
    public static final Module BATTERY = register(CommonSimpleRadio.id("battery"), new Module(
            CommonSimpleRadio.id("battery"),
            Module.Type.POWERING
    ));
    public static final Module LATCH = register(CommonSimpleRadio.id("latch"), new Module(
            CommonSimpleRadio.id("latch"),
            Module.Type.LISTENING
    ));
    public static final Module SOLAR = register(CommonSimpleRadio.id("solar"), new Module(
            CommonSimpleRadio.id("solar"),
            Module.Type.POWERING
    ));

    public static Module register(ResourceLocation location, Module module) {
        MODULES.put(location, module);
        return module;
    }

    public static Module get(ResourceLocation identifier) {
        return MODULES.get(identifier);
    }

    /**
     * Every registered module, in registration order, for cycling through in the Radiosmithing Station.
     */
    public static List<Module> getAll() {
        return List.copyOf(MODULES.values());
    }

    public static Module get(String name) {
        return MODULES.get(CommonSimpleRadio.id(name));
    }

    public static void load() {}
}
