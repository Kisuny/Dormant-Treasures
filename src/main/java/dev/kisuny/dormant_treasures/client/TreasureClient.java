package dev.kisuny.dormant_treasures.client;

import dev.kisuny.dormant_treasures.DormantTreasures;
import dev.kisuny.dormant_treasures.network.FeedPayload;
import dev.kisuny.dormant_treasures.treasure.AwakeningStep;
import dev.kisuny.dormant_treasures.treasure.DormantTreasure;
import dev.kisuny.dormant_treasures.treasure.TreasureTier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.ItemInHandRenderer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.ComputeFovModifierEvent;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.network.PacketDistributor;

@EventBusSubscriber(modid = DormantTreasures.MOD_ID, value = Dist.CLIENT)
public final class TreasureClient {
    enum State {
        IDLE(1), FEEDING(10), REFUSING(12), RAISING(14), MINIGAME(1), OPENING(5), SHOWING_TREASURE(1);

        private final int ticks;

        State(int ticks) {
            this.ticks = ticks;
        }
    }

    static State state = State.IDLE;
    static TreasureTier style = TreasureTier.DEFAULT;
    static ItemStack openedShell = ItemStack.EMPTY;
    static ItemStack offeredItem = ItemStack.EMPTY;

    private static int stateTicks;
    private static int usedSlot;
    private static int shakeTicks;
    private static int flashTicks;
    private static float offhandHeight;
    private static float lastOffhandHeight;

    private static boolean finalItem;
    private static boolean attackReleased = true;
    private static boolean keepFeeding;
    private static int feedingSpeed;
    private static int expectedProgress;

    static boolean isActive(LocalPlayer player) {
        return state == State.OPENING || state == State.SHOWING_TREASURE || DormantTreasure.is(player.getMainHandItem());
    }

    static float stateProgress(float partialTick) {
        return Math.min(1F, (stateTicks + partialTick) / stateDuration());
    }

    private static int stateDuration() {
        return switch (state) {
            case FEEDING -> state.ticks - feedingSpeed;
            case SHOWING_TREASURE -> style.hits() * 9;
            default -> state.ticks;
        };
    }

    static float openProgress(float partialTick) {
        return switch (state) {
            case RAISING -> 0.2F * stateProgress(partialTick);
            case MINIGAME -> Mth.lerp(TreasureMinigame.progress(), 0.2F, 1F);
            case OPENING -> 1F;
            default -> 0F;
        };
    }

    static float shakeAmount(float partialTick) {
        return Math.max(0F, shakeTicks - partialTick) / 10F;
    }

    static float flashAmount(float partialTick) {
        return Math.max(0F, flashTicks - partialTick) / 6F;
    }

    static float offhandHeight(float partialTick) {
        return Mth.lerp(partialTick, lastOffhandHeight, offhandHeight);
    }

    static void flash() {
        flashTicks = 6;
    }

    static void shake(LocalPlayer player) {
        shakeTicks = 10;
        HandParticles.smoke(TreasureHandRenderer.shellPos());
        player.playSound(SoundEvents.VAULT_INSERT_ITEM_FAIL, 0.8F, 1F);
    }

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft minecraft = Minecraft.getInstance();
        LocalPlayer player = minecraft.player;
        if (!minecraft.options.keyAttack.isDown()) {
            attackReleased = true;
            keepFeeding = false;
            feedingSpeed = 0;
        }
        if (minecraft.isPaused()) return;
        if (player == null || !isActive(player) || state != State.IDLE && player.getInventory().selected != usedSlot) {
            reset();
            return;
        }

        HandParticles.tick();
        shakeTicks = Math.max(0, shakeTicks - 1);
        flashTicks = Math.max(0, flashTicks - 1);
        lastOffhandHeight = offhandHeight;
        boolean offhandVisible = state != State.IDLE || keepFeeding || !player.getOffhandItem().isEmpty();
        offhandHeight = Mth.approach(offhandHeight, offhandVisible ? 1F : 0F, 0.25F);

        stateTicks++;
        switch (state) {
            case IDLE -> {
                if (keepFeeding && DormantTreasure.of(player.getMainHandItem()).progress() >= expectedProgress) use(player);
            }
            case FEEDING -> tickFeeding(player);
            case REFUSING -> tickRefusing(player);
            case RAISING -> {
                if (stateTicks >= state.ticks) setState(player, State.MINIGAME);
            }
            case MINIGAME -> {
                TreasureMinigame.tick(player);
                if (TreasureMinigame.finished()) {
                    setState(player, State.OPENING);
                    PacketDistributor.sendToServer(FeedPayload.INSTANCE);
                }
            }
            case OPENING -> tickOpening(player);
            case SHOWING_TREASURE -> {
                if (stateTicks >= stateDuration()) {
                    reset();
                    ItemInHandRenderer handRenderer = minecraft.gameRenderer.itemInHandRenderer;
                    handRenderer.itemUsed(InteractionHand.MAIN_HAND);
                    handRenderer.itemUsed(InteractionHand.OFF_HAND);
                }
            }
        }

        if (state == State.IDLE || state == State.FEEDING || state == State.REFUSING) RequiredItemsRenderer.tick(player);
        else RequiredItemsRenderer.clear();
    }

    @SubscribeEvent
    public static void onInteraction(InputEvent.InteractionKeyMappingTriggered event) {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null || !event.isAttack() || !isActive(player)) return;
        event.setSwingHand(false);
        event.setCanceled(true);
        if (!attackReleased) return;
        if (state == State.MINIGAME) {
            attackReleased = false;
            TreasureMinigame.click(player);
        } else if (state == State.IDLE && !player.getCooldowns().isOnCooldown(player.getMainHandItem().getItem())) {
            attackReleased = false;
            use(player);
        }
    }

    @SubscribeEvent
    public static void onComputeFov(ComputeFovModifierEvent event) {
        float effectScale = Minecraft.getInstance().options.fovEffectScale().get().floatValue();
        event.setNewFovModifier(event.getNewFovModifier() * (1F - 0.07F * openProgress(0F) * effectScale));
    }

    private static void use(LocalPlayer player) {
        ItemStack shell = player.getMainHandItem();
        ItemStack offhandItem = player.getOffhandItem();
        AwakeningStep step = AwakeningStep.of(player.level(), shell);
        keepFeeding = false;
        if (step != null && step.done()) {
            startOpening(player);
            return;
        }
        boolean wrongOffhand = !offhandItem.isEmpty() && step != null && !step.accepts(offhandItem);
        ItemStack accepted = step == null || wrongOffhand ? ItemStack.EMPTY : step.findIn(player);
        if (accepted.isEmpty()) {
            offeredItem = offhandItem.copyWithCount(1);
            setState(player, State.REFUSING);
            return;
        }
        keepFeeding = true;
        expectedProgress = DormantTreasure.of(shell).progress() + 1;
        finalItem = step.last();
        offeredItem = accepted.copyWithCount(1);
        setState(player, State.FEEDING);
    }

    private static void startOpening(LocalPlayer player) {
        openedShell = player.getMainHandItem().copy();
        style = TreasureTier.of(player.registryAccess(), openedShell);
        TreasureMinigame.start(style);
        player.playSound(SoundEvents.VAULT_ACTIVATE, 0.8F, 0.9F);
        setState(player, State.RAISING);
    }

    private static void tickFeeding(LocalPlayer player) {
        if (stateTicks == stateDuration() * 7 / 10) {
            PacketDistributor.sendToServer(FeedPayload.INSTANCE);
            flash();
            HandParticles.itemCrumbs(offeredItem, TreasureHandRenderer.shellPos());
            HandParticles.sparks(TreasureHandRenderer.shellPos(), TreasureTier.DEFAULT.color(), 6, 0.018F);
        }
        if (stateTicks < stateDuration()) return;
        feedingSpeed = Math.min(6, feedingSpeed + 1);
        offeredItem = ItemStack.EMPTY;
        if (finalItem) startOpening(player);
        else setState(player, State.IDLE);
    }

    private static void tickRefusing(LocalPlayer player) {
        if (stateTicks == 4) shake(player);
        if (stateTicks >= state.ticks) {
            offeredItem = ItemStack.EMPTY;
            setState(player, State.IDLE);
        }
    }

    private static void tickOpening(LocalPlayer player) {
        if (stateTicks < state.ticks || DormantTreasure.is(player.getMainHandItem())) {
            if (stateTicks >= 60) setState(player, State.IDLE);
            return;
        }
        setState(player, State.SHOWING_TREASURE);
        HandParticles.clear();
        HandParticles.shards(TreasureHandRenderer.shellPos());
        HandParticles.sparks(TreasureHandRenderer.shellPos(), style.color(), style.hits() * 10, 0.05F);
        player.playSound(SoundEvents.AMETHYST_CLUSTER_BREAK, 1F, 0.8F);
        player.playSound(SoundEvents.VAULT_OPEN_SHUTTER, 1F, 1F);
        if (style.hits() > 3) {
            player.playSound(SoundEvents.FIREWORK_ROCKET_LARGE_BLAST, 0.5F, 0.9F);
            player.playSound(SoundEvents.FIREWORK_ROCKET_TWINKLE, 0.6F, 1F);
        }
        if (style.hits() > 4) player.playSound(SoundEvents.BELL_BLOCK, 1F, 0.7F);
    }

    private static void setState(LocalPlayer player, State newState) {
        state = newState;
        stateTicks = 0;
        usedSlot = player.getInventory().selected;
    }

    private static void reset() {
        state = State.IDLE;
        stateTicks = shakeTicks = flashTicks = 0;
        offhandHeight = lastOffhandHeight = 0F;
        offeredItem = ItemStack.EMPTY;
        keepFeeding = false;
        HandParticles.clear();
        RequiredItemsRenderer.clear();
    }
}
