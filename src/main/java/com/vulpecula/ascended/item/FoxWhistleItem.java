package com.vulpecula.ascended.item;

import com.vulpecula.ascended.data.FoxBehavior;
import com.vulpecula.ascended.data.FoxData;
import com.vulpecula.ascended.data.ModAttachments;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.animal.Fox;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

import java.util.List;

/**
 * Calls the owner's nearby fox companions and switches them to FOLLOW.
 */
public final class FoxWhistleItem extends Item {
    public FoxWhistleItem(final Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(
            final Level level, final net.minecraft.world.entity.player.Player player,
            final InteractionHand hand
    ) {
        ItemStack stack = player.getItemInHand(hand);
        if (!level.isClientSide() && player instanceof ServerPlayer serverPlayer) {
            List<Fox> foxes = level.getEntitiesOfClass(
                    Fox.class, player.getBoundingBox().inflate(32.0D),
                    fox -> {
                        FoxData data = fox.getData(ModAttachments.FOX_DATA);
                        return data.isTamed()
                                && serverPlayer.getUUID().toString().equals(data.ownerUuid());
                    }
            );

            int called = 0;
            for (Fox fox : foxes) {
                FoxData data = fox.getData(ModAttachments.FOX_DATA);
                if (data.behavior() != FoxBehavior.FOLLOW) {
                    fox.setData(ModAttachments.FOX_DATA, data.withBehavior(FoxBehavior.FOLLOW));
                    fox.setSitting(false);
                    fox.getNavigation().stop();
                }
                called++;
            }

            level.playSound(null, player.blockPosition(), SoundEvents.NOTE_BLOCK_CHIME.value(),
                    SoundSource.PLAYERS, 1.0F, 1.35F);
            serverPlayer.displayClientMessage(
                    Component.literal(called == 0
                            ? "No fox companions heard your whistle."
                            : "You called " + called + " fox companion(s)."),
                    true
            );
        }

        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
    }
}
