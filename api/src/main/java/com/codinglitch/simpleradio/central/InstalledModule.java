package com.codinglitch.simpleradio.central;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;

import java.util.ArrayList;
import java.util.List;

/**
 * A single {@link Module} fitted to a radio, transmitter, relay or similar, together with the grade of module
 * that was used. The grade decides how strong the effect is; see {@code UpgradeStrength}.
 *
 * <p>Stored as a list on the {@code UPGRADES} data component, and mirrored into block entity NBT so a block keeps
 * its upgrades across being placed and broken.
 */
public record InstalledModule(ResourceLocation module, Grade grade) {
    public static final Codec<InstalledModule> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            ResourceLocation.CODEC.fieldOf("module").forGetter(InstalledModule::module),
            Grade.CODEC.fieldOf("grade").forGetter(InstalledModule::grade)
    ).apply(instance, InstalledModule::new));

    public static final Codec<List<InstalledModule>> LIST_CODEC = CODEC.listOf();

    public static final String TAG = "upgrades";

    /**
     * Writes upgrades into block entity NBT, so a placed block keeps what was fitted to it.
     * Unknown module ids are preserved rather than validated here; they simply never match a registered
     * {@link Module} when effects are looked up, so a module from an uninstalled addon stays inert but intact.
     */
    public static void save(CompoundTag tag, List<InstalledModule> modules) {
        if (modules.isEmpty()) return;

        ListTag list = new ListTag();
        for (InstalledModule module : modules) {
            CompoundTag entry = new CompoundTag();
            entry.putString("module", module.module().toString());
            entry.putString("grade", module.grade().getName());
            list.add(entry);
        }
        tag.put(TAG, list);
    }

    public static List<InstalledModule> load(CompoundTag tag) {
        if (!tag.contains(TAG)) return List.of();

        List<InstalledModule> modules = new ArrayList<>();
        ListTag list = tag.getList(TAG, Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) {
            CompoundTag entry = list.getCompound(i);

            ResourceLocation module = ResourceLocation.tryParse(entry.getString("module"));
            if (module == null) continue;

            modules.add(new InstalledModule(module, Grade.of(entry.getString("grade"))));
        }
        return modules;
    }

    /**
     * The material a module was built from. Deliberately ordered weakest to strongest, which is <b>not</b> the
     * vanilla tool order — a gold module beats an iron one here, because the value is conductivity rather than
     * durability.
     */
    public enum Grade {
        IRON("iron", 1),
        GOLD("gold", 2),
        DIAMOND("diamond", 3),
        NETHERITE("netherite", 4);

        public static final Codec<Grade> CODEC = Codec.STRING.xmap(Grade::of, Grade::getName);

        private final String name;
        private final int strength;

        Grade(String name, int strength) {
            this.name = name;
            this.strength = strength;
        }

        public String getName() {
            return name;
        }

        /** 1 through 4, weakest to strongest. */
        public int getStrength() {
            return strength;
        }

        public static Grade of(String name) {
            for (Grade grade : values()) {
                if (grade.name.equals(name)) return grade;
            }
            return IRON;
        }
    }
}
