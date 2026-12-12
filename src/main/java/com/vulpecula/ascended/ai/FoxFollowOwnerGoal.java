package com.vulpecula.ascended.ai;

import com.vulpecula.ascended.data.FoxBehavior;
import com.vulpecula.ascended.data.FoxData;
import com.vulpecula.ascended.data.ModAttachments;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.animal.Fox;

import java.util.EnumSet;
import java.util.UUID;

/**
 * Makes a tamed fox follow its owner while preserving its vanilla AI.
 */
public final class FoxFollowOwnerGoal extends Goal {
    private static final double OWNER_CONTROL_DISTANCE = 16.0D;
    private static final double STOP_DISTANCE = 2.5D;
    private static final double MAX_FOLLOW_DISTANCE = 64.0D;
    private static final double SPEED = 1.15D;
    private static final int PATH_REFRESH_TICKS = 10;

    private final Fox fox;
    private ServerPlayer owner;
    private int pathRefreshCooldown;

    public FoxFollowOwnerGoal(final Fox fox) {
        this.fox = fox;
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    @Override
    public boolean canUse() {
        FoxData data = fox.getData(ModAttachments.FOX_DATA);
        if (!data.isTamed() || data.behavior() != FoxBehavior.FOLLOW
                || fox.isSleeping() || fox.isInLove()
                || fox.isPanicking() || fox.getTarget() != null) {
            return false;
        }

        ServerPlayer candidate = findOwner(data.ownerUuid());
        // Keep this goal active near the owner too: otherwise vanilla fox AI can
        // start avoiding the player immediately after the fox is tamed.
        if (candidate == null || fox.distanceToSqr(candidate) > OWNER_CONTROL_DISTANCE * OWNER_CONTROL_DISTANCE) {
            return false;
        }

        owner = candidate;
        return true;
    }

    @Override
    public boolean canContinueToUse() {
        if (owner == null || !owner.isAlive() || owner.level() != fox.level()) {
            return false;
        }

        FoxData data = fox.getData(ModAttachments.FOX_DATA);
        return data.isTamed()
                && data.behavior() == FoxBehavior.FOLLOW
                && !fox.isSleeping()
                && !fox.isInLove()
                && !fox.isPanicking()
                && fox.getTarget() == null
                && fox.distanceToSqr(owner) <= OWNER_CONTROL_DISTANCE * OWNER_CONTROL_DISTANCE;
    }

    @Override
    public void start() {
        pathRefreshCooldown = 0;
    }

    @Override
    public void stop() {
        fox.getNavigation().stop();
        owner = null;
    }

    @Override
    public void tick() {
        if (owner == null) {
            return;
        }

        fox.getLookControl().setLookAt(owner, 30.0F, 30.0F);
        if (fox.distanceToSqr(owner) > STOP_DISTANCE * STOP_DISTANCE
                && (pathRefreshCooldown-- <= 0 || fox.getNavigation().isDone())) {
            fox.getNavigation().moveTo(owner, SPEED);
            pathRefreshCooldown = PATH_REFRESH_TICKS;
        } else if (fox.distanceToSqr(owner) <= STOP_DISTANCE * STOP_DISTANCE) {
            fox.getNavigation().stop();
            pathRefreshCooldown = 0;
        }
    }

    private ServerPlayer findOwner(final String ownerUuid) {
        try {
            UUID uuid = UUID.fromString(ownerUuid);
            ServerPlayer candidate = fox.level().getServer().getPlayerList().getPlayer(uuid);
            return candidate != null && candidate.level() == fox.level() ? candidate : null;
        } catch (IllegalArgumentException exception) {
            return null;
        }
    }
}
