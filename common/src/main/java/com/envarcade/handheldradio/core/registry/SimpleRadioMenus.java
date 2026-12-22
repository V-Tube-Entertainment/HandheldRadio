package com.envarcade.handheldradio.core.registry;

import com.envarcade.handheldradio.CommonSimpleRadio;
import com.envarcade.handheldradio.core.registry.menus.RadiosmitherMenu;
import com.envarcade.handheldradio.platform.Services;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;

import java.util.HashMap;
import java.util.Map;

import static com.envarcade.handheldradio.CommonSimpleRadio.id;

public class SimpleRadioMenus {
    public static Map<ResourceLocation, MenuType<?>> MENUS = new HashMap<>();
    public static Map<ResourceLocation, CreativeModeTab> CREATIVE_TABS = new HashMap<>();

    public static MenuType<RadiosmitherMenu> RADIOSMITHER_MENU;
    static {
        RADIOSMITHER_MENU = Services.REGISTRY.registerMenu(id("radiosmither"), RadiosmitherMenu::new);
    }

    public static final ResourceLocation RADIO_TAB_LOCATION = id("simple_radio_tab");
    public static final CreativeModeTab RADIO_TAB = Services.REGISTRY.registerCreativeTab(RADIO_TAB_LOCATION, CreativeModeTab.builder(CreativeModeTab.Row.TOP, 7)
            .title(Component.translatable("item_group." + CommonSimpleRadio.ID))
            .icon(() -> new ItemStack(SimpleRadioItems.TRANSCEIVER))
            .displayItems((params, output) -> {
                SimpleRadioItems.ITEMS.entrySet().stream().filter(entry -> RADIO_TAB_LOCATION.equals(entry.getValue().tab))
                        .forEach(entry -> {if (entry.getValue().enabled) output.accept(entry.getValue().get());});
            })
            .build()
    );

    public static void load() {}
}
