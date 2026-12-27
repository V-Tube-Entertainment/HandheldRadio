package com.envarcade.handheldradio.client.core.registry.screens;

import com.envarcade.handheldradio.CommonSimpleRadio;
import com.envarcade.handheldradio.central.Frequencing;
import com.envarcade.handheldradio.central.Frequency;
import com.envarcade.handheldradio.client.core.central.BaseButton;
import com.envarcade.handheldradio.client.core.registry.renderers.FrequencingRenderer;
import com.envarcade.handheldradio.central.Module;
import com.envarcade.handheldradio.core.networking.packets.ServerboundModuleUpdatePacket;
import com.envarcade.handheldradio.core.networking.packets.ServerboundRadioUpdatePacket;
import com.envarcade.handheldradio.core.registry.SimpleRadioModules;
import com.envarcade.handheldradio.core.registry.menus.RadiosmitherMenu;
import com.envarcade.handheldradio.platform.ClientServices;
import com.envarcade.handheldradio.radio.FrequenciesImpl;
import com.envarcade.handheldradio.radio.RadioManager;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerListener;
import net.minecraft.world.item.ItemStack;

import java.util.List;

public class RadiosmitherScreen extends AbstractContainerScreen<RadiosmitherMenu> implements ContainerListener {

    // -- Resources -- \\
    private static final ResourceLocation TEXTURE = CommonSimpleRadio.id("textures/gui/container/radiosmither.png");

    private static final Component AM = Component.translatable("screen.handheldradio.radiosmither.am");
    private static final Component FM = Component.translatable("screen.handheldradio.radiosmither.fm");
    private static final Component AM_DESCRIPTION = Component.translatable("screen.handheldradio.radiosmither.am_description");
    private static final Component FM_DESCRIPTION = Component.translatable("screen.handheldradio.radiosmither.fm_description");

    // -- Constants -- \\
    private static final int INCREMENT_THRESHOLD = 5;

    /** Height of the background as it exists in radiosmither.png, before the module band is inserted. */
    private static final int STOCK_HEIGHT = 183;
    /** A row of the background that is plain panel across its whole width, used to stretch the band. */
    private static final int FILLER_ROW = 94;

    // Colours taken from radiosmither.png, for the parts drawn here
    private static final int SLOT = 0xFFB99A6E;
    private static final int SLOT_SHADOW = 0xFF8A6B47;
    private static final int SLOT_LIGHT = 0xFFF3E5C6;
    private static final int BRASS = 0xFFD39E4A;
    private static final int BRASS_LIGHT = 0xFFFFE69A;
    private static final int BRASS_SHADOW = 0xFF7D4A2A;
    private static final int NAMEPLATE_TEXT = 0xFFFFE69A;
    private static final int PANEL_TEXT = 0xFF5C432B;

    // -- Fields -- \\
    public ModulationButton FM_BUTTON;
    public ModulationButton AM_BUTTON;

    public KnobButton KNOB;

    public BaseButton APPLY_BUTTON;

    /** Cycles which kind of upgrade the modules in the bays will become. */
    public Button MODULE_BUTTON;
    private int moduleIndex = 0;

    public EditBox FREQUENCY;

    protected String lastValidFrequency = FrequenciesImpl.DEFAULT_FREQUENCY;
    public Frequency.Modulation modulation;

    protected int holdingFor = 0;
    protected int increment = 0;

    protected float time = 0;

    public RadiosmitherScreen(RadiosmitherMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.imageHeight = STOCK_HEIGHT + RadiosmitherMenu.BAND_HEIGHT;
        this.titleLabelY = 6;
        this.inventoryLabelY = this.imageHeight - 94 + 2;
    }

    private List<Module> modules() {
        return SimpleRadioModules.getAll();
    }

    private Component moduleLabel() {
        List<Module> modules = modules();
        if (modules.isEmpty()) return CommonComponents.EMPTY;

        ResourceLocation identifier = modules.get(Math.floorMod(moduleIndex, modules.size())).identifier;
        return Component.translatable("module." + identifier.getNamespace() + "." + identifier.getPath());
    }

    /**
     * Steps to the next upgrade type and retunes whatever modules are in the bays. The server owns the actual
     * change; this only asks for it.
     */
    private void cycleModule() {
        List<Module> modules = modules();
        if (modules.isEmpty()) return;

        this.moduleIndex = Math.floorMod(this.moduleIndex + 1, modules.size());
        this.MODULE_BUTTON.setMessage(moduleLabel());

        ClientServices.NETWORKING.sendToServer(new ServerboundModuleUpdatePacket(
                modules.get(this.moduleIndex).identifier.toString()
        ));
    }

    private void updateFrequency(String input) {
        if (RadioManager.getInstance().frequencies().check(input)) {
            this.lastValidFrequency = input;
        }
    }

    private void setModulation(Frequency.Modulation modulation) {
        this.modulation = modulation;

        if (modulation != null) {
            if (modulation == Frequency.Modulation.FREQUENCY) {
                FM_BUTTON.selected(true);
                AM_BUTTON.selected(false);
            } else if (modulation == Frequency.Modulation.AMPLITUDE) {
                AM_BUTTON.selected(true);
                FM_BUTTON.selected(false);
            }
        } else {
            FM_BUTTON.selected(false);
            AM_BUTTON.selected(false);
        }
    }

    protected void incrementFrequency() { incrementFrequency(1); }
    protected void incrementFrequency(int increment) {
        String freq = this.FREQUENCY.getValue();
        if (!freq.isEmpty()) {
            this.FREQUENCY.setValue(RadioManager.getInstance().frequencies().incrementFrequency(freq, increment));
        }
    }

    @Override
    protected void containerTick() {
        super.containerTick();

        ItemStack tinkering = this.menu.getTinkering();
        if (tinkering != null && tinkering.getItem() instanceof Frequencing) {
            if (!FREQUENCY.isFocused() && !RadioManager.getInstance().frequencies().check(FREQUENCY.getValue())) {
                if (!RadioManager.getInstance().frequencies().check(lastValidFrequency)) lastValidFrequency = FrequenciesImpl.DEFAULT_FREQUENCY;
                FREQUENCY.setValue(lastValidFrequency);
            }
        } else {
            FREQUENCY.setValue("");
        }


        if (this.minecraft != null) {
            int y = (int)(this.minecraft.mouseHandler.ypos() * (double)this.minecraft.getWindow().getGuiScaledHeight() / (double)this.minecraft.getWindow().getScreenHeight());

            // Incrementing
            if (KNOB.selected) {
                int centerY = KNOB.getY() + (KNOB.getHeight()/2);
                increment = (centerY - y) / 5;
            } else {
                increment = 0;
            }

            if (increment != 0) {
                holdingFor++;
            }

            if (holdingFor > INCREMENT_THRESHOLD)
                incrementFrequency(increment * (1 + Math.round(holdingFor / 5f)));
        }
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float delta, int mouseX, int mouseY) {
        int x = (this.width - imageWidth) / 2;
        int y = (this.height - imageHeight) / 2;

        int band = RadiosmitherMenu.BAND_HEIGHT;
        int bandY = RadiosmitherMenu.BAND_Y;

        // Everything above the band, then the band itself, then everything below it pushed down.
        graphics.blit(TEXTURE, x, y, 0, 0, imageWidth, bandY);
        for (int row = 0; row < band; row++) {
            // Stretching a plain row rather than filling with a flat colour keeps the panel's side borders.
            graphics.blit(TEXTURE, x, y + bandY + row, 0, FILLER_ROW, imageWidth, 1);
        }
        graphics.blit(TEXTURE, x, y + bandY + band, 0, bandY, imageWidth, STOCK_HEIGHT - bandY);

        renderModuleBays(graphics, x, y);
    }

    /** The band is not part of the background, so its bays are drawn here to match the slots that are. */
    private void renderModuleBays(GuiGraphics graphics, int x, int y) {
        for (int bay = 0; bay < RadiosmitherMenu.MODULE_SLOTS; bay++) {
            int slotX = x + RadiosmitherMenu.MODULE_X - 1 + bay * 18;
            int slotY = y + RadiosmitherMenu.MODULE_Y - 1;

            graphics.fill(slotX, slotY, slotX + 18, slotY + 18, SLOT_LIGHT);
            graphics.fill(slotX, slotY, slotX + 17, slotY + 17, SLOT_SHADOW);
            graphics.fill(slotX + 1, slotY + 1, slotX + 17, slotY + 17, SLOT);
        }
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
        this.renderBackground(graphics, mouseX, mouseY, delta);
        super.render(graphics, mouseX, mouseY, delta);
        renderTooltip(graphics, mouseX, mouseY);

        if (modulation != null) {
            this.time = (this.time + delta * 0.1f) % 5;

            int x = (int) ((time/5) * 142);

            int iconX = 70;
            switch (modulation) {
                case AMPLITUDE -> {
                    int iconY = 218;
                    graphics.blit(TEXTURE, this.leftPos + 9, this.topPos + 46, iconX + x, iconY, 142 - x, 31, 256, 256);
                    graphics.blit(TEXTURE, (this.leftPos + 151) - x, this.topPos + 46, iconX, iconY, x, 31, 256, 256);
                }
                case FREQUENCY -> {
                    int iconY = 184;
                    graphics.blit(TEXTURE, this.leftPos + 9, this.topPos + 45, iconX + x, iconY, 142 - x, 34, 256, 256);
                    graphics.blit(TEXTURE, (this.leftPos + 151) - x, this.topPos + 45, iconX, iconY, x, 34, 256, 256);
                }
            }
        }

        this.FREQUENCY.render(graphics, mouseX, mouseY, delta);
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        graphics.drawString(this.font, this.title, this.titleLabelX, this.titleLabelY, NAMEPLATE_TEXT, false);
        graphics.drawString(this.font, this.playerInventoryTitle, this.inventoryLabelX, this.inventoryLabelY, PANEL_TEXT, false);
    }

    @Override
    public boolean mouseReleased(double $$0, double $$1, int $$2) {
        if (KNOB.isHoveredOrFocused()) {
            KNOB.onReleased();
        }

        if (APPLY_BUTTON.isHoveredOrFocused()) {
            APPLY_BUTTON.selected = false;
            APPLY_BUTTON.setFocused(false);
        }

        return super.mouseReleased($$0, $$1, $$2);
    }

    @Override
    protected void init() {
        super.init();

        this.FREQUENCY = new EditBox(this.font, this.leftPos + 90, this.topPos + 28, 50, 12, Component.translatable("screen.handheldradio.radiosmither.frequency"));
        this.FREQUENCY.setTextColor(FrequencingRenderer.DISPLAY_TEXT);
        this.FREQUENCY.setTextColorUneditable(FrequencingRenderer.DISPLAY_TEXT);
        this.FREQUENCY.setCanLoseFocus(true);
        this.FREQUENCY.setBordered(false);
        this.FREQUENCY.setMaxLength(FrequenciesImpl.FREQUENCY_DIGITS + 1);
        this.FREQUENCY.setResponder(this::updateFrequency);
        this.FREQUENCY.setValue("");
        this.FREQUENCY.setFilter(s -> s.isEmpty() || s.matches("^\\d[.\\d]*$"));
        this.lastValidFrequency = FrequenciesImpl.DEFAULT_FREQUENCY;
        this.addWidget(FREQUENCY);
        this.FREQUENCY.setEditable(this.menu.getSlot(0).hasItem());

        this.AM_BUTTON = new ModulationButton(this.leftPos + 8, this.topPos + 23, false, () -> {
            AM_BUTTON.selected(true);
            FM_BUTTON.selected(false);

            modulation = Frequency.Modulation.AMPLITUDE;
        });

        this.FM_BUTTON = new ModulationButton(this.leftPos + 46, this.topPos + 23, true, () -> {
            FM_BUTTON.selected(true);
            AM_BUTTON.selected(false);

            modulation = Frequency.Modulation.FREQUENCY;
        });

        // Sits in the band alongside the module bays, wide enough to name the selected upgrade.
        int moduleButtonX = RadiosmitherMenu.MODULE_X + RadiosmitherMenu.MODULE_SLOTS * 18 + 4;
        this.MODULE_BUTTON = new BrassButton(
                this.leftPos + moduleButtonX, this.topPos + RadiosmitherMenu.MODULE_Y - 1,
                imageWidth - moduleButtonX - 8, 18,
                moduleLabel(), button -> cycleModule()
        );
        this.MODULE_BUTTON.setTooltip(Tooltip.create(Component.translatable("screen.handheldradio.radiosmither.module_type")));
        this.addRenderableWidget(this.MODULE_BUTTON);

        this.KNOB = new KnobButton(this.leftPos + 154, this.topPos + 44);

        this.APPLY_BUTTON = new BaseButton(
                this.leftPos + 153, this.topPos + 24,
                16, 16,
                176, 0,
                TEXTURE, CommonComponents.EMPTY, () -> {
                    APPLY_BUTTON.selected = true;

                    if (this.FREQUENCY.getValue().isEmpty() || this.modulation == null) return;
                    ClientServices.NETWORKING.sendToServer(new ServerboundRadioUpdatePacket(this.FREQUENCY.getValue(), this.modulation));
        });
        this.APPLY_BUTTON.hoverIconX = 208;
        this.APPLY_BUTTON.hoverIconY = 0;
        this.APPLY_BUTTON.selectedIconX = 192;
        this.APPLY_BUTTON.selectedIconY = 0;

        this.addRenderableWidget(AM_BUTTON);
        this.addRenderableWidget(FM_BUTTON);

        this.addRenderableWidget(KNOB);

        this.addRenderableWidget(APPLY_BUTTON);

        this.menu.addSlotListener(this);
    }

    @Override
    public void removed() {
        super.removed();
        this.menu.removeSlotListener(this);
    }

    @Override
    public void slotChanged(AbstractContainerMenu abstractContainerMenu, int slot, ItemStack stack) {
        if (slot == 0) {
            if (!stack.isEmpty() && stack.getItem() instanceof Frequencing frequencing) {
                Frequency frequency = frequencing.getFrequency(stack);
                // One that came straight from a machine has never been tuned
                String numbers = frequency == null ? FrequenciesImpl.DEFAULT_FREQUENCY : frequency.getFrequency();
                this.lastValidFrequency = numbers;

                this.FREQUENCY.setValue(numbers);
                this.FREQUENCY.setEditable(true);
                this.setFocused(this.FREQUENCY);

                setModulation(frequency == null ? Frequency.Modulation.FREQUENCY : frequency.getModulation());
            } else {
                this.FREQUENCY.setValue("");
                this.FREQUENCY.setEditable(false);

                setModulation(null);
            }
        }
    }

    @Override
    public void dataChanged(AbstractContainerMenu abstractContainerMenu, int i, int i1) {

    }


    /** A plain button drawn as a brass plate. */
    private static class BrassButton extends Button {
        private BrassButton(int x, int y, int width, int height, Component message, OnPress onPress) {
            super(x, y, width, height, message, onPress, DEFAULT_NARRATION);
        }

        @Override
        protected void renderWidget(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
            int left = getX(), top = getY(), right = left + getWidth(), bottom = top + getHeight();
            graphics.fill(left, top, right, bottom, BRASS_SHADOW);
            graphics.fill(left, top, right - 1, bottom - 1, BRASS_LIGHT);
            graphics.fill(left + 1, top + 1, right - 1, bottom - 1, isHoveredOrFocused() ? 0xFFF0C665 : BRASS);

            Font font = Minecraft.getInstance().font;
            int textLeft = left + (getWidth() - font.width(getMessage())) / 2;
            graphics.drawString(font, getMessage(), Math.max(left + 2, textLeft), top + (getHeight() - 8) / 2, 0xFF3A2616, false);
        }
    }

    public class KnobButton extends BaseButton {
        public KnobButton(int x, int y) {
            super(x, y, 16, 37, 176, 16, TEXTURE);
            this.hoverIconX = 208;
            this.hoverIconY = 16;
            this.selectedIconX = 192;
            this.selectedIconY = 16;
        }

        @Override
        public void blit(GuiGraphics graphics, int iconX, int iconY) {
            if (this.selected) {
                if (increment != 0) {
                    if (holdingFor % 2 == 0) {
                        super.blit(graphics, this.iconX, this.iconY);
                    } else {
                        super.blit(graphics, this.selectedIconX, this.selectedIconY);
                    }
                    return;
                } else {
                    super.blit(graphics, this.iconX, this.iconY);
                    return;
                }
            }

            super.blit(graphics, iconX, iconY);
        }

        @Override
        public void onPress() {
            this.selected = true;

            RadiosmitherScreen.this.holdingFor = 0;

            if (RadiosmitherScreen.this.minecraft != null) {
                int y = (int)(RadiosmitherScreen.this.minecraft.mouseHandler.ypos() * (double)RadiosmitherScreen.this.minecraft.getWindow().getGuiScaledHeight() / (double)RadiosmitherScreen.this.minecraft.getWindow().getScreenHeight());

                if (y < (this.getY() + this.height*0.25)) {
                    incrementFrequency(1);
                } else if (y > (this.getY() + this.height*0.75)) {
                    incrementFrequency(-1);
                }
            }
        }

        public void onReleased() {
            this.selected = false;
            this.setFocused(false);

            RadiosmitherScreen.this.increment = 0;
            RadiosmitherScreen.this.holdingFor = 0;
        }
    }

    public static class ModulationButton extends BaseButton {
        public ModulationButton(int x, int y, boolean isFM, Runnable onPress) {
            super(x, y, 35, 18, isFM ? 0 : 35, 184, TEXTURE, CommonComponents.EMPTY, onPress);
            this.selectedIconX = this.iconX;
            this.selectedIconY = 202;
            this.hoverIconX = this.iconX;
            this.hoverIconY = 220;

            this.setTooltip(Tooltip.create(isFM ? FM_DESCRIPTION : AM_DESCRIPTION, null));
        }

        public void selected(boolean selected) {
            this.selected = selected;
        }
    }
}
