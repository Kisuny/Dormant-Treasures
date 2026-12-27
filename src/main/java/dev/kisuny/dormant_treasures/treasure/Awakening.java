package dev.kisuny.dormant_treasures.treasure;

import dev.kisuny.dormant_treasures.TreasuresRegistry;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

public final class Awakening {
    public static void feed(ServerPlayer player) {
        ItemStack shell = player.getMainHandItem();
        DormantTreasure treasure = DormantTreasure.of(shell);
        if (!DormantTreasure.is(shell) || treasure.item().isEmpty() || player.getCooldowns().isOnCooldown(shell.getItem())) return;
        AwakeningStep step = AwakeningStep.of(player.level(), shell);
        if (step == null) return;
        if (step.done()) {
            player.setItemInHand(InteractionHand.MAIN_HAND, treasure.item());
            showToOthers(player);
            return;
        }
        ItemStack offered = step.findIn(player);
        if (offered.isEmpty()) return;
        offered.consume(1, player);
        shell.set(TreasuresRegistry.TREASURE, treasure.fed());
        player.getCooldowns().addCooldown(shell.getItem(), 3);
        player.level().playSound(null, player, SoundEvents.VAULT_INSERT_ITEM, SoundSource.PLAYERS, 0.7F, 0.9F + player.getRandom().nextFloat() * 0.2F);
    }

    private static void showToOthers(ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        Vec3 hands = player.getEyePosition().add(player.getLookAngle().scale(0.7)).subtract(0, 0.4, 0);
        level.playSound(player, player, SoundEvents.VAULT_OPEN_SHUTTER, SoundSource.PLAYERS, 1F, 1F);
        level.playSound(player, player, SoundEvents.AMETHYST_CLUSTER_BREAK, SoundSource.PLAYERS, 1F, 0.8F);
        for (ServerPlayer viewer : level.players()) if (viewer != player) level.sendParticles(viewer, ParticleTypes.FIREWORK, false, hands.x, hands.y, hands.z, 24, 0.05, 0.05, 0.05, 0.12);
    }
}
