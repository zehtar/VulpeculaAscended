package com.vulpecula.ascended.event;

import com.vulpecula.ascended.VulpeculaAscended;
import com.vulpecula.ascended.ai.FoxFollowOwnerGoal;
import com.vulpecula.ascended.ai.FoxRoamGoal;
import com.vulpecula.ascended.ai.FoxSitGoal;
import com.vulpecula.ascended.ai.FoxTrustConstants;
import com.vulpecula.ascended.ai.FoxTrustGoal;
import com.vulpecula.ascended.data.FoxBehavior;
import com.vulpecula.ascended.data.FoxData;
import com.vulpecula.ascended.data.ModAttachments;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.animal.Fox;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;

import java.util.Collections;
import java.util.Set;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.UUID;

/**
 * Handles initialization, taming, and companion commands for vanilla foxes.
 */
public final class FoxEventHandler {
    private static final double TAMING_RANGE = 16.0D;
    private static final double TELEPORT_DISTANCE = 24.0D;
    private static final Set<Fox> FOXES_WITH_GOALS =
            Collections.newSetFromMap(new WeakHashMap<>());
    private static final Map<Fox, Integer> TELEPORT_COOLDOWNS = new WeakHashMap<>();
    private static final Set<Fox> FOXES_WITH_OWNER_TRUST =
            Collections.newSetFromMap(new WeakHashMap<>());

    private FoxEventHandler() {
    }

    public static void onEntityJoinLevel(final EntityJoinLevelEvent event) {
        if (event.getLevel().isClientSide() || !(event.getEntity() instanceof Fox fox)) {
            return;
        }

        if (FOXES_WITH_GOALS.add(fox)) {
            // Add companion goals without removing vanilla fox goals.
            fox.goalSelector.addGoal(0, new FoxSitGoal(fox));
            fox.goalSelector.addGoal(2, new FoxFollowOwnerGoal(fox));
            fox.goalSelector.addGoal(2, new FoxRoamGoal(fox));
            fox.goalSelector.addGoal(2, new FoxTrustGoal(fox));
        }

        FoxData data = fox.getData(ModAttachments.FOX_DATA);
        ensureOwnerTrusted(fox, data);
        VulpeculaAscended.LOGGER.debug(
                "Fox attachment ready: uuid={}, tamed={}, behavior={}",
                fox.getUUID(), data.isTamed(), data.behavior()
        );
    }

    public static void onFoxInteract(final PlayerInteractEvent.EntityInteract event) {
        if (event.getLevel().isClientSide()
                || event.getHand() != InteractionHand.MAIN_HAND
                || !(event.getTarget() instanceof Fox fox)) {
            return;
        }

        ServerPlayer player = (ServerPlayer) event.getEntity();
        ItemStack heldItem = player.getItemInHand(event.getHand());
        FoxData data = fox.getData(ModAttachments.FOX_DATA);

        if (data.isTamed()) {
            if (isTamingFood(heldItem)) {
                event.setCanceled(true);
                event.setCancellationResult(InteractionResult.SUCCESS);
                if (player.getUUID().toString().equals(data.ownerUuid())) {
                    player.displayClientMessage(Component.literal("Your fox is already tamed."), true);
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
                    Component.literal("This fox is already getting used to another player."), true
            );
            return;
        }

        int required = data.requiredTamingProgress() > 0
                ? data.requiredTamingProgress() : 2 + fox.getRandom().nextInt(9);
        int progress = data.tamingProgress() + 1;

        if (!player.getAbilities().instabuild) {
            heldItem.shrink(1);
        }

        if (progress >= required) {
            FoxData tamedData = data.withOwner(playerUuid);
            fox.setData(ModAttachments.FOX_DATA, tamedData);
            ensureOwnerTrusted(fox, tamedData);
            player.displayClientMessage(Component.literal("The fox trusts you now."), true);
            VulpeculaAscended.LOGGER.info("Fox tamed: fox={}, owner={}", fox.getUUID(), playerUuid);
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

        event.setCanceled(true);
        event.setCancellationResult(InteractionResult.SUCCESS);

        FoxBehavior nextBehavior = switch (data.behavior()) {
            case FOLLOW -> FoxBehavior.SIT;
            case SIT -> FoxBehavior.ROAM;
            case ROAM, WILD -> FoxBehavior.FOLLOW;
        };
        fox.setData(ModAttachments.FOX_DATA, data.withBehavior(nextBehavior));
        fox.getNavigation().stop();
        fox.setSitting(false);

        String message = switch (nextBehavior) {
            case FOLLOW -> "Fox: follow me.";
            case SIT -> "Fox: stay.";
            case ROAM -> "Fox: roam nearby.";
            case WILD -> "Fox: follow me.";
        };
        player.displayClientMessage(Component.literal(message), true);
        VulpeculaAscended.LOGGER.info(
                "Fox command: fox={}, previous={}, next={}",
                fox.getUUID(), data.behavior(), nextBehavior
        );
    }

    public static void onEntityTick(final EntityTickEvent.Post event) {
        if (!(event.getEntity() instanceof Fox fox) || fox.level().isClientSide()) {
            return;
        }

        FoxData data = fox.getData(ModAttachments.FOX_DATA);
        if (data.isTamed()) {
            ensureOwnerTrusted(fox, data);
            tryTeleportToOwner(fox, data);
            return;
        }

        if (!data.hasTamingPlayer()) {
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
        if (player == null || player.level() != fox.level()
                || player.distanceToSqr(fox) > TAMING_RANGE * TAMING_RANGE) {
            fox.setData(ModAttachments.FOX_DATA, data.resetTaming());
            VulpeculaAscended.LOGGER.debug("Fox taming progress reset: fox={}", fox.getUUID());
            return;
        }

        if (data.familiarityTicks() < FoxTrustConstants.REQUIRED_FAMILIARITY_TICKS) {
            fox.setData(ModAttachments.FOX_DATA,
                    data.withFamiliarityTicks(data.familiarityTicks() + 1));
        }
    }

    /**
     * Adds the mod owner to vanilla fox trust so vanilla avoidance goals
     * recognize the owner as a trusted player. Also upgrades existing pets.
     */
    private static void ensureOwnerTrusted(final Fox fox, final FoxData data) {
        if (!data.isTamed() || FOXES_WITH_OWNER_TRUST.contains(fox)) {
            return;
        }

        try {
            fox.addTrustedUUID(UUID.fromString(data.ownerUuid()));
            FOXES_WITH_OWNER_TRUST.add(fox);
            VulpeculaAscended.LOGGER.debug(
                    "Vanilla fox trust synchronized: fox={}, owner={}", fox.getUUID(), data.ownerUuid()
            );
        } catch (IllegalArgumentException exception) {
            VulpeculaAscended.LOGGER.warn(
                    "Invalid fox owner UUID: fox={}, owner={}", fox.getUUID(), data.ownerUuid()
            );
        }
    }

    private static void tryTeleportToOwner(final Fox fox, final FoxData data) {
        int cooldown = TELEPORT_COOLDOWNS.getOrDefault(fox, 0);
        if (cooldown > 0) {
            TELEPORT_COOLDOWNS.put(fox, cooldown - 1);
            return;
        }

        if (data.behavior() != FoxBehavior.FOLLOW
                || fox.isSleeping() || fox.isInLove() || fox.isPanicking()
                || fox.isInWaterOrBubble() || fox.isOnFire() || fox.getTarget() != null) {
            return;
        }

        ServerPlayer owner;
        try {
            owner = fox.level().getServer().getPlayerList()
                    .getPlayer(UUID.fromString(data.ownerUuid()));
        } catch (IllegalArgumentException exception) {
            return;
        }

        if (owner == null || owner.level() != fox.level()
                || fox.distanceToSqr(owner) < TELEPORT_DISTANCE * TELEPORT_DISTANCE) {
            TELEPORT_COOLDOWNS.remove(fox);
            return;
        }

        TELEPORT_COOLDOWNS.put(fox, 40);
        for (int attempt = 0; attempt < 10; attempt++) {
            BlockPos candidate = owner.blockPosition().offset(
                    fox.getRandom().nextInt(7) - 3,
                    0,
                    fox.getRandom().nextInt(7) - 3
            );
            BlockPos landing = fox.level().getHeightmapPos(
                    Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, candidate
            );
            BlockState feet = fox.level().getBlockState(landing);
            BlockState floor = fox.level().getBlockState(landing.below());

            if (!feet.getFluidState().isEmpty()
                    || !floor.isFaceSturdy(fox.level(), landing.below(), Direction.UP)
                    || feet.isBurning(fox.level(), landing)) {
                continue;
            }

            if (fox.randomTeleport(landing.getX() + 0.5D, landing.getY(),
                    landing.getZ() + 0.5D, true)) {
                fox.getNavigation().stop();
                TELEPORT_COOLDOWNS.remove(fox);
                VulpeculaAscended.LOGGER.debug(
                        "Fox teleported to owner: fox={}, owner={}", fox.getUUID(), owner.getUUID()
                );
                return;
            }
        }
    }

    private static boolean isTamingFood(final ItemStack stack) {
        if (stack.isEmpty()) {
            return false;
        }

        Item item = stack.getItem();
        return item == Items.SWEET_BERRIES || item == Items.GLOW_BERRIES
                || item == Items.CHICKEN || item == Items.COOKED_CHICKEN
                || item == Items.RABBIT || item == Items.COOKED_RABBIT
                || item == Items.BEEF || item == Items.COOKED_BEEF
                || item == Items.PORKCHOP || item == Items.COOKED_PORKCHOP
                || item == Items.MUTTON || item == Items.COOKED_MUTTON
                || item == Items.COD || item == Items.COOKED_COD
                || item == Items.SALMON || item == Items.COOKED_SALMON;
    }
}
