package com.envarcade.handheldradio.core.registry.items;

import com.envarcade.handheldradio.CommonSimpleRadio;
import com.envarcade.handheldradio.SimpleRadioApi;
import com.envarcade.handheldradio.SimpleRadioLibrary;
import com.envarcade.handheldradio.central.*;
import com.envarcade.handheldradio.central.Module;
import com.envarcade.handheldradio.core.Frequencies;
import com.envarcade.handheldradio.core.central.Alterable;
import com.envarcade.handheldradio.core.central.Batteries;
import com.envarcade.handheldradio.core.central.Upgrades;
import com.envarcade.handheldradio.core.central.WorldTicking;
import com.envarcade.handheldradio.core.registry.SimpleRadioFrequencing;
import com.envarcade.handheldradio.core.registry.SimpleRadioModules;
import com.envarcade.handheldradio.core.registry.SimpleRadioSounds;
import com.envarcade.handheldradio.radio.CommonRadioPlugin;
import com.envarcade.handheldradio.routers.*;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.Level;

import java.util.List;
import java.util.UUID;

import static com.envarcade.handheldradio.core.SimpleRadioComponents.*;

public class TransceiverItem extends Item implements Listening, Speaking, Receiving, Transmitting, WorldTicking, Alterable {
    public TransceiverItem(Properties settings) {
        super(settings);
    }

    /**
     * Handhelds are the only things that run on a battery, so they are the only things that take the power
     * modules. Range and clarity apply here as they do to the blocks.
     */
    @Override
    public boolean canAcceptUpgrade(Module upgrade) {
        return upgrade == SimpleRadioModules.RANGE
                || upgrade == SimpleRadioModules.CLARITY
                || upgrade == SimpleRadioModules.BATTERY
                || upgrade == SimpleRadioModules.SOLAR;
    }

    protected void setupRouters(Listener listener, Speaker speaker, Receiver receiver, Transmitter transmitter) {
        speaker.setRange(SimpleRadioLibrary.SERVER_CONFIG.transceiver.speakingRange);
        listener.setRange(SimpleRadioLibrary.SERVER_CONFIG.transceiver.listeningRange);
        speaker.setCategory(CommonRadioPlugin.TRANSCEIVERS_CATEGORY);

        transmitter.frequencingType(SimpleRadioFrequencing.TRANSCEIVER);
        receiver.frequencingType(SimpleRadioFrequencing.TRANSCEIVER);

        listener.setLink(this.getClass());
        speaker.setLink(this.getClass());
        receiver.setLink(this.getClass());
        transmitter.setLink(this.getClass());
    }

    private void activate(Level level, ItemStack stack, String frequencyName, Frequency.Modulation modulation, Entity entity, UUID owner) {
        CommonSimpleRadio.info("Activating transceiver with reference {}", owner);

        Listener listener = startListening(entity, owner);
        Speaker speaker = startSpeaking(entity, owner);
        Receiver receiver = startReceiving(entity, frequencyName, modulation, owner);
        Transmitter transmitter = startTransmitting(entity, frequencyName, modulation, owner);

        listener.setOwner(entity);
        speaker.setOwner(entity);
        receiver.setOwner(entity);
        transmitter.setOwner(entity);

        listener.tryAddRouter(transmitter);
        receiver.tryAddRouter(speaker);

        this.setupRouters(listener, speaker, receiver, transmitter);

        List<InstalledModule> upgrades = Upgrades.get(stack);
        listener.setUpgrades(upgrades);
        speaker.setUpgrades(upgrades);
        receiver.setUpgrades(upgrades);
        transmitter.setUpgrades(upgrades);
        CipherKeyItem.apply(stack, receiver, transmitter);

        // Set transmitter activation state only if a player isn't holding it
        transmitter.setActive(!(entity instanceof Player));
    }
    private void inactivate(Level level, String frequencyName, Frequency.Modulation modulation, UUID owner) {
        stopListening(owner, level.isClientSide);
        stopSpeaking(owner, level.isClientSide);
        stopReceiving(frequencyName, modulation, owner, level.isClientSide);
        stopTransmitting(frequencyName, modulation, owner, level.isClientSide);
    }

    public void begin(ItemStack stack, Entity entity) {
        Level level = entity.level();

        // A flat radio will not key up at all.
        if (Batteries.isDead(stack)) {
            level.playSound(
                    entity, entity.blockPosition(),
                    SimpleRadioSounds.RADIO_CLOSE,
                    SoundSource.PLAYERS,
                    0.6f, 0.6f
            );
            return;
        }

        // Play the sound
        level.playSound(
                entity, entity.blockPosition(),
                SimpleRadioSounds.RADIO_OPEN,
                SoundSource.PLAYERS,
                1f,1f
        );

        // Get the transmitter and activate it
        if (stack.has(REFERENCE) && stack.has(FREQUENCY) && stack.has(MODULATION)) {
            Frequency frequency = SimpleRadioApi.getInstance(level.isClientSide).frequencies().get(stack.get(FREQUENCY), stack.get(MODULATION));
            Transmitter transmitter = frequency.getTransmitter(stack.get(REFERENCE));
            if (transmitter != null) transmitter.setActive(true);
        }

        // required to change the arm pose for accessories
        stack.set(USING, true);
    }
    public void end(ItemStack stack, Entity entity) {
        Level level = entity.level();

        // Play the sound
        level.playSound(
                entity, entity.blockPosition(),
                SimpleRadioSounds.RADIO_CLOSE,
                SoundSource.PLAYERS,
                1f,1f
        );

        // Add cooldowns
        if (entity instanceof Player player) {
            player.getCooldowns().addCooldown(this, this.getCooldown());
        }

        // Get the transmitter and deactivate it
        if (stack.has(REFERENCE) && stack.has(FREQUENCY) && stack.has(MODULATION)) {
            Frequency frequency = SimpleRadioApi.getInstance(level.isClientSide).frequencies().get(stack.get(FREQUENCY), stack.get(MODULATION));
            Transmitter transmitter = frequency.getTransmitter(stack.get(REFERENCE));
            if (transmitter != null) transmitter.setActive(false);
        }

        // required to change the arm pose for accessories
        stack.set(USING, false);
    }

    public int getCooldown() {
        return SimpleRadioLibrary.SERVER_CONFIG.transceiver.cooldown;
    }

    /**
     * @return how loudly this radio is currently transmitting, taken from its own transmitter rather than the
     * listener, so ambient noise picked up by other radios does not run this one's battery down.
     */
    private static float transmissionActivity(ItemStack stack, Level level) {
        if (!stack.has(REFERENCE) || !stack.has(FREQUENCY) || !stack.has(MODULATION)) return 0;

        Frequency frequency = SimpleRadioApi.getInstance(level.isClientSide).frequencies().get(
                stack.get(FREQUENCY), stack.get(MODULATION)
        );
        if (frequency == null) return 0;

        Transmitter transmitter = frequency.getTransmitter(stack.get(REFERENCE));
        return transmitter == null ? 0 : transmitter.getActivity();
    }

    @Override
    public void verifyComponentsAfterLoad(ItemStack stack) {
        super.verifyComponentsAfterLoad(stack);

        if (stack.has(ACTIVATED))
            stack.remove(ACTIVATED);
    }

    @Override
    public void onDestroyed(ItemEntity itemEntity) {
        super.onDestroyed(itemEntity);

        ItemStack stack = itemEntity.getItem();
        if (stack.has(FREQUENCY) && stack.has(MODULATION) && stack.has(MODULATION)) {
            inactivate(itemEntity.level(),
                    stack.get(FREQUENCY),
                    stack.get(MODULATION),
                    stack.get(REFERENCE)
            );
        }
    }

    public void entityTick(ItemStack stack, Entity entity) {
        if (entity.isRemoved()) return;

        Level level = entity.level();

        // Battery handling runs before any of the early returns below, so a radio keeps charging and draining
        // regardless of what state its routers happen to be in.
        if (!level.isClientSide) {
            Batteries.tickSolar(stack, entity);

            boolean transmitting = stack.getOrDefault(USING, false);
            if (!Batteries.tickDrain(stack, entity, transmitting, transmissionActivity(stack, level)) && transmitting) {
                // Ran flat mid-sentence: shut the transmission down rather than letting it run for free.
                this.end(stack, entity);
            }

            if (Batteries.isDead(stack)) return;
        }

        String frequency = stack.get(FREQUENCY);
        Frequency.Modulation modulation = stack.get(MODULATION);
        tick(stack, level);
        if (frequency == null || modulation == null) return;

        Frequencies frequencies = SimpleRadioApi.getInstance(level.isClientSide).frequencies();
        if (!frequencies.check(frequency)) {
            CommonSimpleRadio.info("Invalid frequency {}, replacing with default", frequency);
            frequency = this.getDefaultFrequency();
            stack.set(FREQUENCY, frequency);
        }

        // Mode-switch deactivation (i.e. item is dropped)
        Router activeRouter = null;
        if (stack.has(REFERENCE)) {
            activeRouter = SimpleRadioApi.getRouterSided(
                    stack.get(REFERENCE), level.isClientSide
            );
        }

        if (activeRouter != null) {
            if (activeRouter.getOwner() == null) { // Invalid router, not ours
                activeRouter = null;
            } else if (!activeRouter.getOwner().getUUID().equals(entity.getUUID())) { // Found router does not match ours, discard
                activeRouter = null;
            } else if (stack.has(REFERENCE)) { // Check for a duplicate UUID from a different ItemStack
                Iterable<ItemStack> items = List.of();
                if (entity instanceof Player player) {
                    items = player.getInventory().items;
                } else if (entity instanceof LivingEntity livingEntity) {
                    items = livingEntity.getAllSlots();
                }

                for (ItemStack slotStack : items) {
                    if (slotStack.isEmpty()) continue;

                    if (!slotStack.has(REFERENCE)) continue;
                    if (!slotStack.get(REFERENCE).equals(stack.get(REFERENCE))) continue;

                    if (!slotStack.equals(stack)) {
                        stack.remove(REFERENCE);
                        break;
                    }
                }

                if (!stack.has(REFERENCE)) activeRouter = null;
            }
        }

        // Transceiver activation
        UUID activationUUID = null;
        if (entity.level().isClientSide) {

            if (stack.has(REFERENCE) && activeRouter == null) {
                activationUUID = stack.get(REFERENCE);
            }

        } else {
            if (activeRouter != null) return;

            if (!stack.has(REFERENCE)) {
                activationUUID = UUID.randomUUID();
                stack.set(REFERENCE, activationUUID);
            } else {
                activationUUID = stack.get(REFERENCE);
            }
        }

        if (activationUUID == null) return;

        CommonSimpleRadio.debug("Activated transceiver using UUID {}!", activationUUID);

        frequency = stack.get(FREQUENCY);
        modulation = stack.get(MODULATION);
        activate(level, stack, frequency, modulation, entity, activationUUID);
    }

    @Override
    public void inventoryTick(ItemStack stack, Level level, Entity entity, int slot, boolean selected) {
        super.inventoryTick(stack, level, entity, slot, selected);
        if (selected) return;

        entityTick(stack, entity);
    }

    @Override
    public void worldTick(ItemEntity item, Level level) {
        entityTick(item.getItem(), item);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> components, TooltipFlag tooltip) {
        appendTooltip(stack, components);

        if (Batteries.enabled()) {
            components.add(Component.translatable(
                    "tooltip.handheldradio.charge",
                    Batteries.charge(stack), Batteries.capacity(stack)
            ).withStyle(Batteries.isDead(stack) ? ChatFormatting.RED : ChatFormatting.DARK_GRAY));
        }

        super.appendHoverText(stack, context, components, tooltip);
    }

    // A charge bar in place of the durability bar, so the battery is readable at a glance in the hotbar.
    @Override
    public boolean isBarVisible(ItemStack stack) {
        return Batteries.enabled() && Batteries.charge(stack) < Batteries.capacity(stack);
    }

    @Override
    public int getBarWidth(ItemStack stack) {
        return Math.round(13f * Batteries.charge(stack) / Batteries.capacity(stack));
    }

    @Override
    public int getBarColor(ItemStack stack) {
        float ratio = (float) Batteries.charge(stack) / Batteries.capacity(stack);
        return Mth.hsvToRgb(ratio / 3f, 1f, 1f);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        player.startUsingItem(hand);

        ItemStack stack = player.getItemInHand(hand);
        begin(stack, player);

        return InteractionResultHolder.consume(stack);
    }

    @Override
    public void releaseUsing(ItemStack stack, Level level, LivingEntity user, int remainingUseTicks) {
        end(stack, user);

        super.releaseUsing(stack, level, user, remainingUseTicks);
    }

    @Override
    public int getUseDuration(ItemStack stack, LivingEntity entity) {
        return 72000;
    }

    @Override
    public UseAnim getUseAnimation(ItemStack stack) {
        return UseAnim.TOOT_HORN;
    }
}
