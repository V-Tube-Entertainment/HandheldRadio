package com.envarcade.handheldradio.core.registry.items;

import com.envarcade.handheldradio.CompatCore;
import com.envarcade.handheldradio.ServerSimpleRadioApi;
import com.envarcade.handheldradio.central.AuditoryBlockEntity;
import com.envarcade.handheldradio.central.Frequency;
import com.envarcade.handheldradio.central.WorldlyPosition;
import com.envarcade.handheldradio.central.DishTarget;
import com.envarcade.handheldradio.core.registry.SimpleRadioFrequencing;
import com.envarcade.handheldradio.core.registry.blocks.DishArrayBlockEntity;
import com.envarcade.handheldradio.core.registry.blocks.DishPanelBlock;
import com.envarcade.handheldradio.radio.RadioReceiver;
import com.envarcade.handheldradio.radio.RadioTransmitter;
import com.envarcade.handheldradio.radio.SignalReport;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static com.envarcade.handheldradio.core.SimpleRadioComponents.*;

/**
 * Shows how well a radio comes through, and tells tracking bearings what to follow.
 */
public class SignalMeterItem extends Item {
    private static final int INTERVAL = 10;
    private static final int BARS = 10;

    public SignalMeterItem(Properties properties) {
        super(properties);
    }

    // ---- Linking ---- \

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        Player player = context.getPlayer();
        BlockPos pos = context.getClickedPos();
        if (player == null) return InteractionResult.PASS;

        BlockEntity blockEntity = level.getBlockEntity(pos);
        BlockState state = level.getBlockState(pos);
        if (state.getBlock() instanceof DishPanelBlock) blockEntity = DishArrayBlockEntity.findArray(level, pos, state.getValue(DishPanelBlock.FACING));

        ItemStack stack = context.getItemInHand();
        if (blockEntity instanceof AuditoryBlockEntity radio && radio.id != null) {
            if (!level.isClientSide) link(stack, player, radio.id, radio.frequency, blockEntity.getBlockPos(), level);
        } else if (player.isSecondaryUseActive()) {
            if (!level.isClientSide) {
                // Where this really is, should it be on a vehicle.
                Vec3 at = CompatCore.projectPoint(level, Vec3.atCenterOf(pos));
                stack.set(DISH_TARGET, new DishTarget(Optional.empty(), BlockPos.containing(at), level.dimension()));
                player.displayClientMessage(Component.translatable("message.handheldradio.signal_meter.place", BlockPos.containing(at).toShortString()), true);
            }
        } else {
            return InteractionResult.PASS;
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    public static void link(ItemStack stack, Player player, UUID reference, @Nullable Frequency frequency, BlockPos pos, Level level) {
        DishTarget target = new DishTarget(Optional.of(reference), pos, level.dimension());
        stack.set(DISH_TARGET, target.update(target.findRouter()));
        if (frequency != null) {
            stack.set(FREQUENCY, frequency.getFrequency());
            stack.set(MODULATION, frequency.getModulation());
        }
        player.displayClientMessage(Component.translatable("message.handheldradio.signal_meter.linked", String.valueOf(frequency)), true);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!player.isSecondaryUseActive() || !stack.has(DISH_TARGET)) return InteractionResultHolder.pass(stack);

        stack.remove(DISH_TARGET);
        if (!level.isClientSide) player.displayClientMessage(Component.translatable("message.handheldradio.signal_meter.cleared"), true);
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    // ---- Reading ---- \

    @Override
    public void inventoryTick(ItemStack stack, Level level, Entity entity, int slot, boolean selected) {
        if (level.isClientSide || !(entity instanceof Player player) || level.getGameTime() % INTERVAL != 0) return;
        if (!selected && player.getOffhandItem() != stack) return;
        if (!stack.has(FREQUENCY) || !stack.has(MODULATION)) return;

        player.displayClientMessage(describe(stack, read(stack, player)), true);
    }

    /**
     * Reads the linked radio if it is on the air, or whatever comes through best otherwise. A linked receiver has nothing
     * to pick up here, so for one of those this is what it hears itself.
     */
    @Nullable
    public static SignalReport read(ItemStack stack, Player player) {
        Frequency frequency = ServerSimpleRadioApi.getInstance().frequencies().getOrCreate(stack.get(FREQUENCY), stack.get(MODULATION));
        RadioReceiver here = new RadioReceiver(frequency, WorldlyPosition.of(player.getEyePosition().toVector3f(), player.level()));
        here.frequencingType(SimpleRadioFrequencing.TRANSCEIVER);

        DishTarget target = stack.get(DISH_TARGET);
        if (target != null && target.reference().isPresent()) {
            UUID reference = target.reference().get();
            if (frequency.getTransmitter(reference) instanceof RadioTransmitter transmitter) {
                return transmitter.isActive() ? SignalReport.measure(transmitter, here) : null;
            }
            if (frequency.getReceiver(reference) instanceof RadioReceiver receiver) return SignalReport.strongest(receiver);
        }
        return SignalReport.strongest(here);
    }

    private static Component describe(ItemStack stack, @Nullable SignalReport report) {
        MutableComponent text = Component.literal(stack.get(FREQUENCY) + stack.get(MODULATION).shorthand + "  ").withStyle(ChatFormatting.GRAY);
        if (report == null) return text.append(Component.translatable("message.handheldradio.signal_meter.silent"));

        ChatFormatting colour = report.strength() > 0.66f ? ChatFormatting.GREEN : report.strength() > 0.33f ? ChatFormatting.YELLOW : ChatFormatting.RED;
        int filled = report.strength() <= 0 ? 0 : Math.max(1, Math.round(report.strength() * BARS));
        text.append(Component.literal("|".repeat(filled)).withStyle(colour));
        text.append(Component.literal("|".repeat(BARS - filled)).withStyle(ChatFormatting.DARK_GRAY));
        text.append(Component.literal(" " + report.percentage() + "%").withStyle(colour));

        if (report.distance() >= 0) text.append("  ").append(Component.translatable("message.handheldradio.signal_meter.distance", Math.round(report.distance())));
        if (report.aim() < 0.995f) text.append("  ").append(Component.translatable("message.handheldradio.signal_meter.aim", Math.round(report.aim() * 100)));
        if (report.transmitter().cipher != null) text.append("  ").append(Component.translatable("message.handheldradio.signal_meter.locked"));
        int environment = Math.round(report.environment() * 100);
        if (environment != 0) text.append("  ").append(Component.translatable("message.handheldradio.signal_meter.environment", (environment > 0 ? "+" : "") + environment));
        return text;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> components, TooltipFlag flag) {
        if (stack.has(FREQUENCY) && stack.has(MODULATION)) {
            components.add(Component.literal(stack.get(FREQUENCY) + stack.get(MODULATION).shorthand).withStyle(ChatFormatting.DARK_GRAY));
        }
        DishTarget target = stack.get(DISH_TARGET);
        if (target != null) {
            components.add(Component.translatable("tooltip.handheldradio.signal_meter.target", target.position().toShortString()).withStyle(ChatFormatting.DARK_GRAY));
        }
        super.appendHoverText(stack, context, components, flag);
    }
}
