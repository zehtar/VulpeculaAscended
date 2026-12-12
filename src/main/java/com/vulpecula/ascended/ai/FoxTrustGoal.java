package com.vulpecula.ascended.ai;

import com.vulpecula.ascended.data.FoxData;
import com.vulpecula.ascended.data.ModAttachments;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.animal.Fox;

import java.util.EnumSet;
import java.util.UUID;

/**
 * Lets a wild fox cautiously approach the player it is getting used to.
 *
 * The goal has a higher priority than the vanilla player-avoidance goal,
 * but it does not replace or remove any vanilla goals.
 */
public final class FoxTrustGoal extends Goal {
    private static final double START_DISTANCE = 8.0D;
    private static final double STOP_DISTANCE = 2.5D;
    private static final double CONTINUE_DISTANCE = 10.0D;
    private static final double WALK_SPEED = 0.8D;
    private static final int PATH_REFRESH_TICKS = 10;

    private final Fox fox;
    private ServerPlayer player;
    private int pathRefreshCooldown;

    public FoxTrustGoal(final Fox fox) {
        this.fox = fox;
        this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    @Override
    public boolean canUse() {
        FoxData data = fox.getData(ModAttachments.FOX_DATA);
        if (data.isTamed()
                || !data.hasTamingPlayer()
                || data.familiarityTicks() < FoxTrustConstants.REQUIRED_FAMILIARITY_TICKS
                || fox.isInLove()
                || fox.isPanicking()
                || fox.getTarget() != null) {
            return false;
        }

        ServerPlayer candidate = findTamingPlayer(data.tamingPlayerUuid());
        if (candidate == null || fox.distanceToSqr(candidate) > START_DISTANCE * START_DISTANCE) {
            return false;
        }

        player = candidate;
        return true;
    }

    @Override
    public boolean canContinueToUse() {
        if (player == null || !player.isAlive() || player.level() != fox.level()) {
            return false;
        }

        FoxData data = fox.getData(ModAttachments.FOX_DATA);
        return !data.isTamed()
                && data.hasTamingPlayer()
                && data.tamingPlayerUuid().equals(player.getUUID().toString())
                && data.familiarityTicks() >= FoxTrustConstants.REQUIRED_FAMILIARITY_TICKS
                && !fox.isInLove()
                && !fox.isPanicking()
                && fox.getTarget() == null
                && fox.distanceToSqr(player) <= CONTINUE_DISTANCE * CONTINUE_DISTANCE;
    }

    @Override
    public void start() {
        fox.getNavigation().stop();
        pathRefreshCooldown = 0;
    }

    @Override
    public void stop() {
        fox.getNavigation().stop();
        player = null;
    }

    @Override
    public void tick() {
        if (player == null) {
            return;
        }

        fox.getLookControl().setLookAt(player, 30.0F, 30.0F);

        if (fox.distanceToSqr(player) > STOP_DISTANCE * STOP_DISTANCE) {
            if (pathRefreshCooldown-- <= 0 || fox.getNavigation().isDone()) {
                fox.getNavigation().moveTo(player, WALK_SPEED);
                pathRefreshCooldown = PATH_REFRESH_TICKS;
            }
        } else {
            fox.getNavigation().stop();
            pathRefreshCooldown = 0;
        }
    }

    private ServerPlayer findTamingPlayer(final String playerUuid) {
        if (!(fox.level() instanceof ServerLevel serverLevel)) {
            return null;
        }

        try {
            UUID uuid = UUID.fromString(playerUuid);
            ServerPlayer found = serverLevel.getServer().getPlayerList().getPlayer(uuid);
            return found != null && found.level() == fox.level() ? found : null;
        } catch (IllegalArgumentException exception) {
            return null;
        }
    }
}
