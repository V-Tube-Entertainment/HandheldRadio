package com.codinglitch.simpleradio.core.registry.menus;

import com.codinglitch.simpleradio.central.Frequencing;
import com.codinglitch.simpleradio.central.Frequency;
import com.codinglitch.simpleradio.central.InstalledModule;
import com.codinglitch.simpleradio.central.Module;
import com.codinglitch.simpleradio.SimpleRadioLibrary;
import com.codinglitch.simpleradio.core.central.Alterable;
import com.codinglitch.simpleradio.core.central.Batteries;
import com.codinglitch.simpleradio.core.central.Upgrades;
import com.codinglitch.simpleradio.core.registry.SimpleRadioItems;
import com.codinglitch.simpleradio.core.registry.SimpleRadioMenus;
import com.codinglitch.simpleradio.core.registry.blocks.RadiosmitherBlockEntity;
import com.codinglitch.simpleradio.core.registry.SimpleRadioModules;
import com.codinglitch.simpleradio.core.registry.items.ModuleItem;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import static com.codinglitch.simpleradio.core.SimpleRadioComponents.MODULE;
import static com.codinglitch.simpleradio.core.SimpleRadioComponents.REFERENCE;

public class RadiosmitherMenu extends AbstractContainerMenu {
    /** How many module bays the station offers. The radio itself occupies slot 0. */
    public static final int MODULE_SLOTS = RadiosmitherBlockEntity.CONTAINER_SIZE - 1;

    public static final int TINKERING_X = 71;
    public static final int TINKERING_Y = 54;

    /**
     * Height of the band inserted between the station's display panel and the player inventory to make room for
     * the module bays. The stock background has no space for them: the frequency box spans x 90-140 and the
     * display animation covers x 9-151, y 45-79, so anything placed in the panel gets painted over.
     */
    public static final int BAND_HEIGHT = 24;
    public static final int BAND_Y = 95;

    public static final int MODULE_X = 9;
    public static final int MODULE_Y = 97;

    private final Container container;

    public RadiosmitherMenu(int id, Inventory inventory) {
        this(id, inventory, new SimpleContainer(RadiosmitherBlockEntity.CONTAINER_SIZE));
    }

    public RadiosmitherMenu(int id, Inventory inventory, Container container) {
        super(SimpleRadioMenus.RADIOSMITHER_MENU, id);
        checkContainerSize(container, RadiosmitherBlockEntity.CONTAINER_SIZE);
        this.container = container;
        this.container.startOpen(inventory.player);

        this.addSlot(new Slot(this.container, 0, TINKERING_X, TINKERING_Y) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return stack.getItem() instanceof Frequencing;
            }

            @Override
            public void setChanged() {
                super.setChanged();
                RadiosmitherMenu.this.slotsChanged(this.container);
            }
        });

        // Upgrade module bays. These only hold modules; they are consumed into the radio when Apply is pressed.
        for (int bay = 0; bay < MODULE_SLOTS; bay++) {
            this.addSlot(new Slot(this.container, bay + 1, MODULE_X + bay * 18, MODULE_Y) {
                @Override
                public boolean mayPlace(ItemStack stack) {
                    return RadiosmitherMenu.this.mayInstall(stack);
                }

                @Override
                public void setChanged() {
                    super.setChanged();
                    RadiosmitherMenu.this.slotsChanged(this.container);
                }
            });
        }

        // Shifted down by the inserted band.
        int m, l;
        for (m = 0; m < 3; ++m) {
            for (l = 0; l < 9; ++l) {
                this.addSlot(new Slot(inventory, l + m * 9 + 9, 8 + l * 18, 102 + BAND_HEIGHT + m * 18));
            }
        }
        for (m = 0; m < 9; ++m) {
            this.addSlot(new Slot(inventory, m, 8 + m * 18, 160 + BAND_HEIGHT));
        }
    }

    public void updateTinkering(String frequency, Frequency.Modulation modulation) {
        ItemStack tinkering = this.getTinkering();
        if (!tinkering.isEmpty() && tinkering.getItem() instanceof Frequencing frequencing) {
            frequencing.setFrequency(tinkering, frequency, modulation);

            if (tinkering.has(REFERENCE)) {
                tinkering.remove(REFERENCE);
            }
        }

        this.installModules();
    }

    /**
     * Retunes every blank module sitting in a bay to a different kind of upgrade.
     * This is how a player turns the module they crafted into a clarity module rather than a range one; the
     * grade, which comes from the metal it was made of, is unaffected.
     */
    public void setModuleType(ResourceLocation module) {
        if (SimpleRadioModules.get(module) == null) return;

        for (int bay = 1; bay < this.container.getContainerSize(); bay++) {
            ItemStack stack = this.container.getItem(bay);
            if (stack.isEmpty() || !(stack.getItem() instanceof ModuleItem)) continue;

            stack.set(MODULE, module.toString());
        }

        this.container.setChanged();
    }

    /**
     * @return whether this stack is a module the item currently being worked on will accept, and there is still
     * room for it. Also false when the bay would duplicate nothing useful, i.e. when no radio is present.
     */
    public boolean mayInstall(ItemStack stack) {
        ItemStack tinkering = this.getTinkering();
        if (tinkering.isEmpty()) return false;

        // Redstone dust is fuel rather than an upgrade: it recharges the battery when Apply is pressed.
        if (stack.is(Items.REDSTONE)) return Batteries.enabled();

        if (!(stack.getItem() instanceof ModuleItem)) return false;
        if (!(tinkering.getItem() instanceof Alterable alterable)) return false;

        return alterable.canAcceptUpgrade(stack);
    }

    /**
     * Consumes whatever modules are sitting in the bays into the radio in slot 0.
     * Installation is one-way: the module item is used up, matching how upgrades read on the finished radio.
     */
    public void installModules() {
        ItemStack tinkering = this.getTinkering();
        if (tinkering.isEmpty()) return;

        this.rechargeBattery(tinkering);

        if (!(tinkering.getItem() instanceof Alterable alterable)) return;

        for (int bay = 1; bay < this.container.getContainerSize(); bay++) {
            ItemStack stack = this.container.getItem(bay);
            if (stack.isEmpty() || !(stack.getItem() instanceof ModuleItem)) continue;
            if (!alterable.canAcceptUpgrade(stack)) continue;

            Module module = ModuleItem.getModule(stack);
            if (module == null) continue;

            // Stop at capacity rather than silently eating modules that would not fit.
            if (!Upgrades.hasRoom(tinkering)) break;

            if (Upgrades.install(tinkering, new InstalledModule(module.identifier, gradeOf(stack)))) {
                stack.shrink(1);
                this.container.setItem(bay, stack.isEmpty() ? ItemStack.EMPTY : stack);
            }
        }

        this.container.setChanged();
    }

    /**
     * Burns redstone dust from the bays into the radio's battery, consuming only as much as it takes to fill it.
     */
    private void rechargeBattery(ItemStack tinkering) {
        if (!Batteries.enabled()) return;

        for (int bay = 1; bay < this.container.getContainerSize(); bay++) {
            ItemStack stack = this.container.getItem(bay);
            if (!stack.is(Items.REDSTONE)) continue;

            int perDust = SimpleRadioLibrary.SERVER_CONFIG.battery.redstoneCharge;
            while (!stack.isEmpty() && Batteries.charge(tinkering) < Batteries.capacity(tinkering)) {
                Batteries.recharge(tinkering, perDust);
                stack.shrink(1);
            }

            this.container.setItem(bay, stack.isEmpty() ? ItemStack.EMPTY : stack);
        }
    }

    private static InstalledModule.Grade gradeOf(ItemStack stack) {
        if (stack.getItem() == SimpleRadioItems.NETHERITE_MODULE) return InstalledModule.Grade.NETHERITE;
        if (stack.getItem() == SimpleRadioItems.DIAMOND_MODULE) return InstalledModule.Grade.DIAMOND;
        if (stack.getItem() == SimpleRadioItems.GOLD_MODULE) return InstalledModule.Grade.GOLD;
        return InstalledModule.Grade.IRON;
    }

    @Override
    public ItemStack quickMoveStack(Player player, int slotIndex) {
        ItemStack newStack = ItemStack.EMPTY;
        Slot slot = this.slots.get(slotIndex);
        if (slot.hasItem()) {
            ItemStack originalStack = slot.getItem();
            newStack = originalStack.copy();
            if (slotIndex < this.container.getContainerSize()) {
                if (!this.moveItemStackTo(originalStack, this.container.getContainerSize(), this.slots.size(), true)) {
                    return ItemStack.EMPTY;
                }
            } else if (!this.moveItemStackTo(originalStack, 0, this.container.getContainerSize(), false)) {
                return ItemStack.EMPTY;
            }

            if (originalStack.isEmpty()) {
                slot.set(ItemStack.EMPTY);
            } else {
                slot.setChanged();
            }
        }

        return newStack;
    }

    @Override
    public boolean stillValid(Player player) {
        return this.container.stillValid(player);
    }

    public ItemStack getTinkering() {
        return container.getItem(0);
    }
}
