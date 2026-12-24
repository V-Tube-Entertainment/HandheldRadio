package com.envarcade.handheldradio.core.registry.items;

import com.envarcade.handheldradio.SimpleRadioApi;
import com.envarcade.handheldradio.central.AuditoryBlockEntity;
import com.envarcade.handheldradio.central.Frequencing;
import com.envarcade.handheldradio.central.Frequency;
import com.envarcade.handheldradio.central.Receiving;
import com.envarcade.handheldradio.central.Transmitting;
import com.envarcade.handheldradio.core.registry.blocks.DishArrayBlockEntity;
import com.envarcade.handheldradio.core.registry.blocks.DishPanelBlock;
import com.envarcade.handheldradio.routers.Router;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

import java.util.List;
import java.util.UUID;

import static com.envarcade.handheldradio.core.SimpleRadioComponents.*;

/**
 * Locks radios to each other: what a locked radio transmits is only static to any that is not locked with the same key.
 * A new key is blank, and is cut the first time it is used.
 */
public class CipherKeyItem extends Item {
    public CipherKeyItem(Properties properties) {
        super(properties);
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return stack.has(CIPHER);
    }

    /** Radios in the world. */
    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        BlockPos pos = context.getClickedPos();
        BlockState state = level.getBlockState(pos);
        UUID cipher = context.getItemInHand().get(CIPHER);

        BlockEntity blockEntity = level.getBlockEntity(pos);
        if (state.getBlock() instanceof DishPanelBlock) blockEntity = DishArrayBlockEntity.findArray(level, pos, state.getValue(DishPanelBlock.FACING));
        if (!(blockEntity instanceof AuditoryBlockEntity radio) || !(radio instanceof Receiving || radio instanceof Transmitting)) return InteractionResult.PASS;
        if (level.isClientSide) return InteractionResult.SUCCESS;

        if (cipher == null) {
            tell(context.getPlayer(), Component.translatable("message.handheldradio.cipher_key.blank"));
            return InteractionResult.CONSUME;
        }
        radio.cipher = cipher.equals(radio.cipher) ? null : cipher;
        radio.applyUpgrades();
        radio.setChanged();
        report(context.getPlayer(), radio.cipher, level);
        return InteractionResult.CONSUME;
    }

    /** Radios and blank keys in the other hand, or nothing at all to cut this one. */
    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack key = player.getItemInHand(hand);
        ItemStack other = player.getItemInHand(hand == InteractionHand.MAIN_HAND ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND);
        if (level.isClientSide) return InteractionResultHolder.success(key);

        UUID cipher = key.get(CIPHER);
        if (cipher == null) {
            boolean copies = other.getItem() instanceof CipherKeyItem && other.has(CIPHER);
            key.set(CIPHER, copies ? other.get(CIPHER) : UUID.randomUUID());
            tell(player, Component.translatable("message.handheldradio.cipher_key." + (copies ? "copied" : "cut"), Frequencing.fingerprint(key.get(CIPHER))));
            click(player, level);
        } else if (other.getItem() instanceof CipherKeyItem) {
            other.set(CIPHER, cipher);
            tell(player, Component.translatable("message.handheldradio.cipher_key.copied", Frequencing.fingerprint(cipher)));
            click(player, level);
        } else if (other.getItem() instanceof Receiving || other.getItem() instanceof Transmitting || other.getItem() instanceof Frequencing) {
            report(player, toggle(other, cipher), level);
        } else {
            return InteractionResultHolder.pass(key);
        }
        return InteractionResultHolder.consume(key);
    }

    /** @return what the radio is locked with now, which is nothing if it was locked with this key before. */
    public static UUID toggle(ItemStack radio, UUID cipher) {
        if (cipher.equals(radio.get(CIPHER))) radio.remove(CIPHER);
        else radio.set(CIPHER, cipher);

        // One that is being carried is working already.
        if (radio.has(REFERENCE) && radio.has(FREQUENCY) && radio.has(MODULATION)) {
            Frequency frequency = SimpleRadioApi.getInstance(false).frequencies().getOrCreate(radio.get(FREQUENCY), radio.get(MODULATION));
            apply(radio, frequency.getReceiver(radio.get(REFERENCE)), frequency.getTransmitter(radio.get(REFERENCE)));
        }
        return radio.get(CIPHER);
    }

    static void apply(ItemStack radio, Router... routers) {
        for (Router router : routers) {
            if (router != null) router.setCipher(radio.get(CIPHER));
        }
    }

    private static void report(Player player, UUID cipher, Level level) {
        tell(player, cipher == null
                ? Component.translatable("message.handheldradio.cipher_key.unlocked")
                : Component.translatable("message.handheldradio.cipher_key.locked", Frequencing.fingerprint(cipher)));
        if (player != null) click(player, level);
    }

    private static void click(Player player, Level level) {
        level.playSound(null, player.blockPosition(), SoundEvents.UI_BUTTON_CLICK.value(), SoundSource.PLAYERS, 0.2f, 1.6f);
    }

    private static void tell(Player player, Component message) {
        if (player != null) player.displayClientMessage(message, true);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> components, TooltipFlag flag) {
        components.add((stack.has(CIPHER)
                ? Component.translatable("tooltip.handheldradio.cipher_key", Frequencing.fingerprint(stack.get(CIPHER)))
                : Component.translatable("tooltip.handheldradio.cipher_key.blank")).withStyle(ChatFormatting.DARK_GRAY));
        super.appendHoverText(stack, context, components, flag);
    }
}
