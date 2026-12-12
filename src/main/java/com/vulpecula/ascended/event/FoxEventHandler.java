package com.vulpecula.ascended.event;

import com.vulpecula.ascended.VulpeculaAscended;
import com.vulpecula.ascended.ai.FoxTrustGoal;
import com.vulpecula.ascended.ai.FoxTrustConstants;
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
 * Handles initialization and taming interactions for vanilla foxes.
 */
public final class FoxEventHandler {
    private static final double TAMING_RANGE = 16.0D;
    private static final Set<Fox> FOXES_WITH_TRUST_GOAL =
            Collections.newSetFromMap(new WeakHashMap<>());

    private FoxEventHandler() {
    }

    public static void onEntityJoinLevel(final EntityJoinLevelEvent event) {
        if (event.getLevel().isClientSide()) {
            return;
        }

        if (!(event.getEntity() instanceof Fox fox)) {
            return;
        }

        if (FOXES_WITH_TRUST_GOAL.add(fox)) {
            // Priority 2 takes precedence over the vanilla player-avoidance goal (priority 4).
            // Panic and breeding conditions are checked by the custom goal itself.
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
        if (event.getLevel().isClientSide() || !(event.getTarget() instanceof Fox fox)) {
            return;
        }

        ServerPlayer player = (ServerPlayer) event.getEntity();
        ItemStack heldItem = player.getItemInHand(event.getHand());

        if (!isTamingFood(heldItem)) {
            return;
        }

        FoxData data = fox.getData(ModAttachments.FOX_DATA);
        if (data.isTamed()) {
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
