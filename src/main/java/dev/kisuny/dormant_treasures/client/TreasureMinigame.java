package dev.kisuny.dormant_treasures.client;

import dev.kisuny.dormant_treasures.treasure.TreasureTier;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;

final class TreasureMinigame {
    private static TreasureTier style = TreasureTier.DEFAULT;
    private static int hits;
    private static int beat;
    private static int lastUsedBeat;
    private static int ticksSinceBeat;
    private static int interval;
    private static int totalTicks;

    static void start(TreasureTier newStyle) {
        style = newStyle;
        hits = beat = lastUsedBeat = ticksSinceBeat = totalTicks = 0;
        interval = 24;
    }

    static boolean finished() {
        return hits >= style.hits();
    }

    static float progress() {
        return (float) hits / style.hits();
    }

    static float pulse(float partialTick) {
        return beat == 0 ? 0F : Math.max(0F, 1F - (ticksSinceBeat + partialTick) / 6F);
    }

    static void tick(LocalPlayer player) {
        totalTicks++;
        ticksSinceBeat++;
        if (ticksSinceBeat == interval - 8) HandParticles.ring(TreasureHandRenderer.shellPos(), style.color(), 8);
        if (ticksSinceBeat < interval) return;
        beat++;
        ticksSinceBeat = 0;
        interval = Math.max(14, 24 - 3 * hits);
        player.playSound(SoundEvents.WARDEN_HEARTBEAT, 1F, 0.8F + 0.4F * progress());
        if (beat == 3 && hits == 0) player.displayClientMessage(Component.translatable("dormant_treasures.strike", Component.keybind("key.attack")), true);
        if (totalTicks >= 300 && lastUsedBeat < beat) {
            lastUsedBeat = beat;
            hit(player);
        }
    }

    static void click(LocalPlayer player) {
        boolean late = beat > 0 && ticksSinceBeat <= 6;
        boolean early = ticksSinceBeat >= interval - 3;
        int clickedBeat = late ? beat : beat + 1;
        if (clickedBeat <= lastUsedBeat) return;
        lastUsedBeat = clickedBeat;
        if (late || early) hit(player);
        else TreasureClient.shake(player);
    }

    private static void hit(LocalPlayer player) {
        hits++;
        TreasureClient.flash();
        HandParticles.shards(TreasureHandRenderer.shellPos());
        HandParticles.sparks(TreasureHandRenderer.shellPos(), style.color(), 8, 0.03F);
        player.playSound(SoundEvents.AMETHYST_CLUSTER_BREAK, 0.9F, 0.9F + 0.4F * progress());
    }
}
