package com.vulpecula.ascended.event;

import com.vulpecula.ascended.VulpeculaAscended;
import com.vulpecula.ascended.ai.FoxFollowOwnerGoal;
import com.vulpecula.ascended.ai.FoxSitGoal;
import com.vulpecula.ascended.ai.FoxTrustConstants;
import com.vulpecula.ascended.ai.FoxTrustGoal;
import com.vulpecula.ascended.data.FoxBehavior;
import com.vulpecula.ascended.data.FoxData;
import com.vulpecula.ascended.data.ModAttachments;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.animal.Fox;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;

import java.util.Collections;
import java.util.Set;
import java.util.WeakHashMap;
import java.util.UUID;

/**
 * Handles initialization, taming, and basic companion commands for vanilla foxes.
 */
public final class FoxEventHandler {
    private static final double TAMING_RANGE = 16.0D;
    private static final Set<Fox> FOXES_WITH_GOALS =
            Collections.newSetFromMap(new WeakHashMap<>());

    private FoxEventHandler() {
    }

    public static void onEntityJoinLevel(final EntityJoinLevelEvent event) {
        if (event.getLevel().isClientSide() || !(event.getEntity() instanceof Fox fox)) {
            return;
        }

        if (FOXES_WITH_GOALS.add(fox)) {
            // Custom goals are additive; vanilla goals are not removed.
            fox.goalSelector.addGoal(0, new FoxSitGoal(fox));
            fox.goalSelector.addGoal(2, new FoxFollowOwnerGoal(fox));
            fox.goalSelector.addGoal(2, new FoxTrustGoal(fox));
        }

        FoxData data = fox.getData(ModAttachments.FOX_DATA);
        VulpeculaAscended.LOGGER.debug(
                "Fox attachment ready: uuid={}, tamed={}, behavior={}",
                fox.getUUID(),
                data.isTamed(),
                data.behavior()
        );
    }

    public static void onFoxInteract(final PlayerInteractEvent.EntityInteract event) {
        // EntityInteract is fired once for each hand. Process only the main hand,
        // otherwise one click toggles FOLLOW -> SIT -> FOLLOW in the same tick.
        if (event.getLevel().isClientSide()
                || event.getHand() != net.minecraft.world.InteractionHand.MAIN_HAND
                || !(event.getTarget() instanceof Fox fox)) {
            return;
        }

        ServerPlayer player = (ServerPlayer) event.getEntity();
        ItemStack heldItem = player.getItemInHand(event.getHand());
        FoxData data = fox.getData(ModAttachments.FOX_DATA);

        if (data.isTamed()) {
            // Prevent vanilla feeding from putting a companion into love mode.
            // Food is reserved for taming wild foxes for now.
            if (isTamingFood(heldItem)) {
                event.setCanceled(true);
                event.setCancellationResult(InteractionResult.SUCCESS);
                if (player.getUUID().toString().equals(data.ownerUuid())) {
                    player.displayClientMessage(
                            Component.literal("Your fox is already tamed."),
                            true
                    );
                }
                return;
            }

            handleTamedFoxInteraction(event, fox, player, heldItem, data);
            return;
        }

        if (!isTamingFood(heldItem)) {
            return;
        }

        event.setCanceled(true);
        event.setCancellationResult(InteractionResult.SUCCESS);

        String playerUuid = player.getUUID().toString();
        if (data.hasTamingPlayer() && !playerUuid.equals(data.tamingPlayerUuid())) {
            player.displayClientMessage(
                    Component.literal("This fox is already getting used to another player."),
                    true
            );
            return;
        }

        int required = data.requiredTamingProgress() > 0
                ? data.requiredTamingProgress()
                : 2 + fox.getRandom().nextInt(9);
        int progress = data.tamingProgress() + 1;

        if (!player.getAbilities().instabuild) {
            heldItem.shrink(1);
        }

        if (progress >= required) {
            fox.setData(ModAttachments.FOX_DATA, data.withOwner(playerUuid));
            player.displayClientMessage(Component.literal("The fox trusts you now."), true);
            VulpeculaAscended.LOGGER.info(
                    "Fox tamed: fox={}, owner={}",
                    fox.getUUID(),
                    playerUuid
            );
            return;
        }

        fox.setData(ModAttachments.FOX_DATA, data.withTamingAttempt(playerUuid, progress, required));
        player.displayClientMessage(
                Component.literal("The fox is getting used to you... (" + progress + "/" + required + ")"),
                true
        );
    }

    private static void handleTamedFoxInteraction(
            final PlayerInteractEvent.EntityInteract event,
            final Fox fox,
            final ServerPlayer player,
            final ItemStack heldItem,
            final FoxData data
    ) {
        if (!player.getUUID().toString().equals(data.ownerUuid()) || !heldItem.isEmpty()) {
            return;
        }

        VulpeculaAscended.LOGGER.debug(
                "Tamed fox interaction: fox={}, hand={}",
                fox.getUUID(),
                event.getHand()
        );

        event.setCanceled(true);
        event.setCancellationResult(InteractionResult.SUCCESS);

        FoxBehavior nextBehavior = data.behavior() == FoxBehavior.SIT
                ? FoxBehavior.FOLLOW
                : FoxBehavior.SIT;
        fox.setData(ModAttachments.FOX_DATA, data.withBehavior(nextBehavior));
        fox.getNavigation().stop();
        VulpeculaAscended.LOGGER.info(
                "Fox command: fox={}, previous={}, next={}",
                fox.getUUID(),
                data.behavior(),
                nextBehavior
        );

        if (nextBehavior == FoxBehavior.SIT) {
            player.displayClientMessage(Component.literal("Fox: stay."), true);
        } else {
            player.displayClientMessage(Component.literal("Fox: follow me."), true);
        }
    }

    public static void onEntityTick(final EntityTickEvent.Post event) {
        if (!(event.getEntity() instanceof Fox fox) || fox.level().isClientSide()) {
            return;
        }

        FoxData data = fox.getData(ModAttachments.FOX_DATA);
        if (!data.hasTamingPlayer() || data.isTamed()) {
            return;
        }

        UUID playerUuid;
        try {
            playerUuid = UUID.fromString(data.tamingPlayerUuid());
        } catch (IllegalArgumentException exception) {
            fox.setData(ModAttachments.FOX_DATA, data.resetTaming());
            return;
        }

        ServerPlayer player = fox.level().getServer().getPlayerList().getPlayer(playerUuid);
        if (player == null
                || player.level() != fox.level()
                || player.distanceToSqr(fox) > TAMING_RANGE * TAMING_RANGE) {
            fox.setData(ModAttachments.FOX_DATA, data.resetTaming());
            VulpeculaAscended.LOGGER.debug("Fox taming progress reset: fox={}", fox.getUUID());
            return;
        }

        if (data.familiarityTicks() < FoxTrustConstants.REQUIRED_FAMILIARITY_TICKS) {
            fox.setData(
                    ModAttachments.FOX_DATA,
                    data.withFamiliarityTicks(data.familiarityTicks() + 1)
            );
        }
    }

    private static boolean isTamingFood(final ItemStack stack) {
        if (stack.isEmpty()) {
            return false;
        }

        Item item = stack.getItem();
        return item == Items.SWEET_BERRIES
                || item == Items.GLOW_BERRIES
                || item == Items.CHICKEN
                || item == Items.COOKED_CHICKEN
                || item == Items.RABBIT
                || item == Items.COOKED_RABBIT
                || item == Items.BEEF
                || item == Items.COOKED_BEEF
                || item == Items.PORKCHOP
                || item == Items.COOKED_PORKCHOP
                || item == Items.MUTTON
                || item == Items.COOKED_MUTTON
                || item == Items.COD
                || item == Items.COOKED_COD
                || item == Items.SALMON
                || item == Items.COOKED_SALMON;
    }
}
