package com.vulpecula.ascended.ai;

import com.vulpecula.ascended.data.FoxBehavior;
import com.vulpecula.ascended.data.FoxData;
import com.vulpecula.ascended.data.ModAttachments;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.animal.Fox;

import java.util.EnumSet;

/**
 * Holds a tamed fox in place while its companion command is SIT.
 */
public final class FoxSitGoal extends Goal {
    private final Fox fox;

    public FoxSitGoal(final Fox fox) {
        this.fox = fox;
        setFlags(EnumSet.of(Flag.MOVE, Flag.JUMP));
    }

    @Override
    public boolean canUse() {
        FoxData data = fox.getData(ModAttachments.FOX_DATA);
        return data.isTamed()
                && data.behavior() == FoxBehavior.SIT
                && !fox.isPanicking()
                && !fox.isInLove()
                && fox.getTarget() == null
                && !fox.isInWaterOrBubble()
                && !fox.isOnFire()
                && !fox.isSleeping();
    }

    @Override
    public boolean canContinueToUse() {
        return canUse();
    }

    @Override
    public void start() {
        fox.getNavigation().stop();
        fox.setSitting(true);
    }

    @Override
    public void stop() {
        fox.setSitting(false);
    }

    @Override
    public void tick() {
        fox.getNavigation().stop();
        // Vanilla fox AI can update its sitting flag, so keep the commanded pose active.
        fox.setSitting(true);
    }
}
