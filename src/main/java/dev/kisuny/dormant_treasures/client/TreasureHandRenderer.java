package dev.kisuny.dormant_treasures.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import dev.kisuny.dormant_treasures.DormantTreasures;
import dev.kisuny.dormant_treasures.client.TreasureClient.State;
import dev.kisuny.dormant_treasures.treasure.DormantTreasure;
import dev.kisuny.dormant_treasures.treasure.TreasureTier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.FastColor;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderHandEvent;
import net.neoforged.neoforge.client.model.pipeline.VertexConsumerWrapper;
import org.joml.Matrix4f;
import org.joml.Vector3f;

@EventBusSubscriber(modid = DormantTreasures.MOD_ID, value = Dist.CLIENT)
public final class TreasureHandRenderer {
    static final float SHELL_SIZE = 0.3F;

    private static final Vector3f shellPos = new Vector3f();

    static Vector3f shellPos() {
        return new Vector3f(shellPos);
    }

    @SubscribeEvent
    public static void onRenderHand(RenderHandEvent event) {
        LocalPlayer player = Minecraft.getInstance().player;
        boolean mainHand = event.getHand() == InteractionHand.MAIN_HAND;
        boolean switchingFromShell = mainHand && DormantTreasure.is(event.getItemStack());
        if (player == null || !TreasureClient.isActive(player) && !switchingFromShell) return;
        event.setCanceled(true);
        float side = (player.getMainArm() == HumanoidArm.RIGHT) == mainHand ? 1F : -1F;
        if (mainHand) renderMainHand(event, player, side);
        else renderOffHand(event, player, side);
    }

    private static void renderMainHand(RenderHandEvent event, LocalPlayer player, float side) {
        float partialTick = event.getPartialTick();
        float raised = raisedAmount(partialTick);
        float lowered = TreasureClient.state == State.IDLE ? event.getEquipProgress() * 0.6F : loweredAmount(partialTick);

        Vector3f hand = handPos(0.36F, -0.4F, side, raised).sub(0F, lowered, 0F);
        renderArm(event, player, hand, side);

        float bob = Mth.sin((player.tickCount + partialTick) * 0.09F) * 0.008F;
        shellPos.set(side * 0.36F, -0.22F + bob, -0.8F)
                .lerp(new Vector3f(0F, -0.1F, -0.78F), raised)
                .sub(0F, lowered, 0F);
        if (TreasureClient.state == State.SHOWING_TREASURE) renderTreasure(event, player);
        else renderShell(event, player);
        HandParticles.render(event.getPoseStack(), event.getMultiBufferSource(), partialTick);
        RequiredItemsRenderer.render(event.getPoseStack(), event.getMultiBufferSource(), shellPos, side, partialTick);
    }

    private static void renderOffHand(RenderHandEvent event, LocalPlayer player, float side) {
        float partialTick = event.getPartialTick();
        float raised = raisedAmount(partialTick);
        float progress = TreasureClient.stateProgress(partialTick);
        float hidden = 1F - TreasureClient.offhandHeight(partialTick);

        Vector3f hand = handPos(0.4F, -0.42F, side, raised).sub(0F, hidden * 0.45F + loweredAmount(partialTick), 0F);
        Vector3f nearShell = shellPos().add(side * 0.24F, -0.11F, 0.02F);
        ItemStack stack = event.getItemStack();
        float size = 0.15F * (1F - raised);
        float inserted = 0F;
        if (TreasureClient.state == State.FEEDING) {
            hand.lerp(nearShell, smoothstep(progress, 0F, 0.4F) - smoothstep(progress, 0.75F, 1F));
            if (progress < 0.7F) {
                stack = TreasureClient.offeredItem;
                inserted = smoothstep(progress, 0.4F, 0.7F);
                size *= 1F - inserted;
            }
        } else if (TreasureClient.state == State.REFUSING && !TreasureClient.offeredItem.isEmpty()) {
            hand.lerp(nearShell, smoothstep(progress, 0F, 0.33F) - smoothstep(progress, 0.33F, 0.55F));
            hand.add(side * 0.09F * Mth.sin(Mth.clampedMap(progress, 0.33F, 1F, 0F, Mth.PI)), 0F, 0F);
        }
        renderArm(event, player, hand, side);

        Vector3f offeredItemPos = new Vector3f(hand).add(0F, 0.09F, 0F).lerp(shellPos, inserted);
        if (size > 0F && !stack.isEmpty()) {
            float closer = 1F - 0.2F * inserted;
            PoseStack poseStack = event.getPoseStack();
            poseStack.pushPose();
            poseStack.scale(closer, closer, closer);
            applyItemTransform(poseStack, offeredItemPos, size);
            renderItem(event, player, stack, event.getPackedLight());
            poseStack.popPose();
        }
    }

    private static void renderShell(RenderHandEvent event, LocalPlayer player) {
        float partialTick = event.getPartialTick();
        float time = player.tickCount + partialTick;
        float openProgress = TreasureClient.openProgress(partialTick);
        float shake = Mth.square(TreasureClient.shakeAmount(partialTick)) * Mth.sin(time * 2.8F);
        float flash = TreasureClient.flashAmount(partialTick);
        float size = SHELL_SIZE * (1F + 0.1F * openProgress);
        if (TreasureClient.state == State.MINIGAME) flash = Math.max(flash, TreasureMinigame.pulse(partialTick));
        else if (TreasureClient.state == State.OPENING) size *= 1F - 0.2F * TreasureClient.stateProgress(partialTick);
        size *= 1F + 0.18F * flash;

        Vector3f pos = shellPos().add(shake * 0.045F, 0F, 0F);
        if (openProgress > 0F) renderRays(event, pos, time, openProgress, 0.6F * openProgress + 0.3F * flash);

        ItemStack stack = DormantTreasure.is(event.getItemStack()) ? event.getItemStack() : player.getMainHandItem();
        if (TreasureClient.state == State.OPENING) stack = TreasureClient.openedShell;
        int blockLight = Math.max(LightTexture.block(event.getPackedLight()), (int) (15F * Math.max(openProgress, flash)));

        PoseStack poseStack = event.getPoseStack();
        poseStack.pushPose();
        applyItemTransform(poseStack, pos, size);
        poseStack.mulPose(Axis.ZP.rotationDegrees(shake * 14F));
        int broken = openProgress > 0F ? Mth.ceil(TreasureMinigame.progress() * 5F) : 0;
        MultiBufferSource buffers = event.getMultiBufferSource();
        DormantTreasureRenderer.renderOpen(stack, broken, poseStack, buffers, type -> new LitFromAbove(buffers.getBuffer(type)),
                LightTexture.pack(blockLight, LightTexture.sky(event.getPackedLight())), OverlayTexture.NO_OVERLAY);
        poseStack.popPose();
    }

    private static void renderTreasure(RenderHandEvent event, LocalPlayer player) {
        float partialTick = event.getPartialTick();
        float progress = TreasureClient.stateProgress(partialTick);
        float grow = Math.min(1F, progress * 4F);
        float size = Mth.lerp(grow, 0.15F, 0.42F) + 0.15F * Mth.sin(grow * Mth.PI);
        float spin = Mth.square(Math.max(0F, 1F - progress * 1.6F)) * 720F;
        renderRays(event, shellPos, player.tickCount + partialTick, 1F + progress, Math.max(0F, 1F - progress * 1.4F));

        PoseStack poseStack = event.getPoseStack();
        poseStack.pushPose();
        applyItemTransform(poseStack, shellPos, size);
        poseStack.mulPose(Axis.YP.rotationDegrees(spin));
        renderItem(event, player, player.getMainHandItem(), LightTexture.FULL_BRIGHT);
        poseStack.popPose();
    }

    private static void renderRays(RenderHandEvent event, Vector3f center, float time, float scale, float alpha) {
        TreasureTier style = TreasureClient.style;
        int color = FastColor.ARGB32.color((int) (alpha * 200F), style.color());
        int transparent = FastColor.ARGB32.color(0, style.color());
        int rays = style.hits() * 4;
        RandomSource random = RandomSource.create(432L);

        PoseStack poseStack = event.getPoseStack();
        poseStack.pushPose();
        poseStack.translate(center.x(), center.y(), center.z() - 0.03F);
        poseStack.mulPose(Axis.ZP.rotation(time * 0.01F));
        VertexConsumer buffer = event.getMultiBufferSource().getBuffer(RenderType.dragonRays());
        for (int i = 0; i < rays; i++) {
            float length = Mth.nextFloat(random, 0.22F, 0.42F) * (0.5F + scale);
            float halfWidth = length * Mth.nextFloat(random, 0.05F, 0.1F);
            Matrix4f pose = new Matrix4f(poseStack.last().pose()).rotateZ(Mth.TWO_PI * i / rays + random.nextFloat() * 0.5F);
            buffer.addVertex(pose, 0F, 0F, 0F).setColor(color);
            buffer.addVertex(pose, length, -halfWidth, 0F).setColor(transparent);
            buffer.addVertex(pose, length, halfWidth, 0F).setColor(transparent);
        }
        poseStack.popPose();
    }

    private static void renderArm(RenderHandEvent event, LocalPlayer player, Vector3f hand, float side) {
        if (player.isInvisible() || !(Minecraft.getInstance().getEntityRenderDispatcher().getRenderer(player) instanceof PlayerRenderer renderer)) return;
        PoseStack poseStack = event.getPoseStack();
        poseStack.pushPose();
        poseStack.translate(hand.x(), hand.y(), hand.z());
        poseStack.mulPose(Axis.YP.rotationDegrees(side * -90F));
        poseStack.mulPose(Axis.ZP.rotationDegrees(side * 40F));
        poseStack.mulPose(Axis.XP.rotationDegrees(19F));
        poseStack.scale(0.62F, 0.62F, 0.62F);
        poseStack.translate(side * 4F / 16F, -10F / 16F, 0F);
        if (side > 0F) renderer.renderRightHand(poseStack, event.getMultiBufferSource(), event.getPackedLight(), player);
        else renderer.renderLeftHand(poseStack, event.getMultiBufferSource(), event.getPackedLight(), player);
        poseStack.popPose();
    }

    private static void applyItemTransform(PoseStack poseStack, Vector3f pos, float size) {
        poseStack.translate(pos.x(), pos.y(), pos.z());
        poseStack.mulPose(Axis.YP.rotation((float) Mth.atan2(-pos.x(), -pos.z())));
        poseStack.scale(size, size, size);
    }

    private static void renderItem(RenderHandEvent event, LocalPlayer player, ItemStack stack, int light) {
        Minecraft.getInstance().getItemRenderer().renderStatic(player, stack, ItemDisplayContext.GUI, false,
                event.getPoseStack(), event.getMultiBufferSource(), player.level(), light, OverlayTexture.NO_OVERLAY, 0);
    }

    private static Vector3f handPos(float x, float y, float side, float raised) {
        return new Vector3f(x, y, -0.8F).lerp(new Vector3f(0.13F, -0.32F, -0.76F), raised).mul(side, 1F, 1F);
    }

    private static float raisedAmount(float partialTick) {
        return switch (TreasureClient.state) {
            case IDLE, FEEDING, REFUSING -> 0F;
            case RAISING -> smoothstep(TreasureClient.stateProgress(partialTick), 0F, 1F);
            case MINIGAME, OPENING, SHOWING_TREASURE -> 1F;
        };
    }

    private static float loweredAmount(float partialTick) {
        if (TreasureClient.state != State.SHOWING_TREASURE) return 0F;
        return 0.9F * Mth.square(Mth.clampedMap(TreasureClient.stateProgress(partialTick), 0.8F, 1F, 0F, 1F));
    }

    private static float smoothstep(float value, float from, float to) {
        return (float) Mth.smoothstep(Mth.clampedMap(value, from, to, 0F, 1F));
    }

    private static final class LitFromAbove extends VertexConsumerWrapper {
        private LitFromAbove(VertexConsumer parent) {
            super(parent);
        }

        @Override
        public VertexConsumer setNormal(float x, float y, float z) {
            return super.setNormal(0F, 1F, 0F);
        }
    }
}
