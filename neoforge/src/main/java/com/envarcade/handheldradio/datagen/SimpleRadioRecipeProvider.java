package com.envarcade.handheldradio.datagen;

import com.envarcade.handheldradio.core.ItemsEnabledCondition;
import com.envarcade.handheldradio.core.central.ItemHolder;
import com.envarcade.handheldradio.core.registry.SimpleRadioItems;
import com.google.gson.JsonElement;
import net.minecraft.advancements.Advancement;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.core.HolderLookup;
import net.minecraft.data.PackOutput;
import net.minecraft.data.recipes.RecipeOutput;
import net.minecraft.data.recipes.RecipeProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.crafting.Recipe;
import net.neoforged.neoforge.common.conditions.IConditionBuilder;
import net.neoforged.neoforge.common.crafting.ConditionalRecipeOutput;
import org.jetbrains.annotations.Nullable;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.data.recipes.RecipeCategory;
import net.minecraft.data.recipes.ShapedRecipeBuilder;
import com.envarcade.handheldradio.CommonSimpleRadio;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;

public class SimpleRadioRecipeProvider extends RecipeProvider implements IConditionBuilder {
    public SimpleRadioRecipeProvider(PackOutput output, CompletableFuture<HolderLookup.Provider> existingFileHelper) {
        super(output, existingFileHelper);
    }

    protected RecipeOutput withItemConditions(RecipeOutput exporter, Item item) {
        Optional<Map.Entry<ResourceLocation, ItemHolder<Item>>> optional = SimpleRadioItems.ITEMS.entrySet().stream().filter(entry -> entry.getValue().get() == item).findFirst();
        if (optional.isEmpty())
            return exporter;

        ResourceLocation location = optional.get().getKey();
        // Dish arrays are made from Create's parts instead when it is installed.
        if (item == SimpleRadioItems.DISH_ARRAY || item == SimpleRadioItems.DISH_PANEL)
            return exporter.withConditions(new ItemsEnabledCondition(location.getPath()), not(modLoaded("create")));

        return exporter.withConditions(new ItemsEnabledCondition(location.getPath()));
    }

    private static Item create(String name) {
        return BuiltInRegistries.ITEM.getOptional(ResourceLocation.fromNamespaceAndPath("create", name)).orElseThrow();
    }

    private void buildCreateRecipes(RecipeOutput output) {
        ShapedRecipeBuilder.shaped(RecipeCategory.BUILDING_BLOCKS, SimpleRadioItems.DISH_ARRAY)
                .define('R', SimpleRadioItems.RECEIVING_MODULE)
                .define('B', create("brass_casing"))
                .define('E', create("electron_tube"))
                .define('C', SimpleRadioItems.COPPER_WIRE)
                .define('T', SimpleRadioItems.TRANSMITTING_MODULE)
                .pattern(" R ")
                .pattern("ETE")
                .pattern("CBC")
                .unlockedBy("has_receiving_module", has(SimpleRadioItems.RECEIVING_MODULE))
                .unlockedBy("has_brass_casing", has(create("brass_casing")))
                .save(output.withConditions(new ItemsEnabledCondition("dish_array"), modLoaded("create")), CommonSimpleRadio.id("dish_array_from_create"));

        ShapedRecipeBuilder.shaped(RecipeCategory.BUILDING_BLOCKS, SimpleRadioItems.DISH_PANEL, 4)
                .define('S', create("copper_sheet"))
                .define('A', create("andesite_alloy"))
                .pattern(" S ")
                .pattern("SAS")
                .pattern(" S ")
                .unlockedBy("has_copper_sheet", has(create("copper_sheet")))
                .save(output.withConditions(new ItemsEnabledCondition("dish_panel"), modLoaded("create")), CommonSimpleRadio.id("dish_panel_from_create"));
    }

    @Override
    protected void buildRecipes(RecipeOutput output) {
        CommonRecipeProvider.defineRecipes(item -> withItemConditions(output, item));
        buildCreateRecipes(output);
    }
}
