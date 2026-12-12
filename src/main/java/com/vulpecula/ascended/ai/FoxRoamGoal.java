package com.vulpecula.ascended.ai;

import com.vulpecula.ascended.data.FoxBehavior;
import com.vulpecula.ascended.data.FoxData;
import com.vulpecula.ascended.data.ModAttachments;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.util.DefaultRandomPos;
import net.minecraft.world.entity.animal.Fox;
import net.minecraft.world.phys.Vec3;

import java.util.EnumSet;
import java.util.UUID;

/**
 * Lets a companion explore near its owner without wandering too far away.
 */
public final class FoxRoamGoal extends Goal {
    private static final double OWNER_RADIUS = 12.0D;
    private static final double RETURN_RADIUS = 14.0D;
    private static final double SPEED = 0.85D;

    private final Fox fox;
    private ServerPlayer owner;
    private int repathDelay;
    private int roamCooldown;

    public FoxRoamGoal(final Fox fox) {
        this.fox = fox;
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    @Override
    public boolean canUse() {
        if (roamCooldown > 0) {
            roamCooldown--;
            return false;
        }

        FoxData data = fox.getData(ModAttachments.FOX_DATA);
        if (!data.isTamed() || data.behavior() != FoxBehavior.ROAM
                || fox.isSleeping() || fox.isInLove() || fox.isPanicking()
                || fox.isInWaterOrBubble() || fox.isOnFire() || fox.getTarget() != null) {
            return false;
        }

        owner = findOwner(data.ownerUuid());
        if (owner == null) {
            return false;
        }

        if (fox.distanceToSqr(owner) > OWNER_RADIUS * OWNER_RADIUS) {
            return true;
        }

        Vec3 destination = findRoamPosition();
        if (destination == null) {
            return false;
        }

        fox.getNavigation().moveTo(destination.x, destination.y, destination.z, SPEED);
        return true;
    }

    @Override
    public boolean canContinueToUse() {
        if (owner == null || !owner.isAlive() || owner.level() != fox.level()) {
            return false;
        }

        FoxData data = fox.getData(ModAttachments.FOX_DATA);
        return data.isTamed() && data.behavior() == FoxBehavior.ROAM
                && !fox.isSleeping() && !fox.isInLove() && !fox.isPanicking()
                && !fox.isInWaterOrBubble() && !fox.isOnFire()
                && fox.getTarget() == null
                && fox.distanceToSqr(owner) <= RETURN_RADIUS * RETURN_RADIUS
                && !fox.getNavigation().isDone();
    }

    @Override
    public void start() {
        repathDelay = 0;
    }

    @Override
    public void stop() {
        fox.getNavigation().stop();
        owner = null;
        roamCooldown = 60 + fox.getRandom().nextInt(60);
    }

    @Override
    public void tick() {
        if (owner == null) {
            return;
        }

        fox.getLookControl().setLookAt(owner, 20.0F, 20.0F);
        if (fox.distanceToSqr(owner) > OWNER_RADIUS * OWNER_RADIUS) {
            if (fox.getNavigation().isDone() || repathDelay-- <= 0) {
                fox.getNavigation().moveTo(owner, SPEED);
                repathDelay = 20;
            }
        }
    }

    private Vec3 findRoamPosition() {
        for (int attempt = 0; attempt < 8; attempt++) {
            Vec3 candidate = DefaultRandomPos.getPos(fox, 8, 4);
            if (candidate != null && candidate.distanceToSqr(owner.position())
                    <= OWNER_RADIUS * OWNER_RADIUS) {
                return candidate;
            }
        }
        return null;
    }

    private ServerPlayer findOwner(final String ownerUuid) {
        try {
            ServerPlayer candidate = fox.level().getServer().getPlayerList()
                    .getPlayer(UUID.fromString(ownerUuid));
            return candidate != null && candidate.level() == fox.level() ? candidate : null;
        } catch (IllegalArgumentException exception) {
            return null;
        }
    }
}
