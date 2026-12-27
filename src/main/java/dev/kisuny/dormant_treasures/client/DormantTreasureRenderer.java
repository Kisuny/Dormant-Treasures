package dev.kisuny.dormant_treasures.client;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.kisuny.dormant_treasures.DormantTreasures;
import dev.kisuny.dormant_treasures.TreasuresRegistry;
import dev.kisuny.dormant_treasures.treasure.DormantTreasure;
import dev.kisuny.dormant_treasures.treasure.TreasureTier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.util.FastColor;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ModelEvent;
import net.neoforged.neoforge.client.event.RegisterColorHandlersEvent;
import net.neoforged.neoforge.client.event.RenderFrameEvent;
import net.neoforged.neoforge.client.event.RenderTooltipEvent;
import net.neoforged.neoforge.client.extensions.common.IClientItemExtensions;
import net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent;

import java.util.List;
import java.util.stream.IntStream;

@EventBusSubscriber(modid = DormantTreasures.MOD_ID, value = Dist.CLIENT)
public final class DormantTreasureRenderer extends BlockEntityWithoutLevelRenderer {
    private static final ModelResourceLocation CLOSED = model("closed");
    private static final List<ModelResourceLocation> OPEN = IntStream.rangeClosed(0, 5).mapToObj(i -> model("open_" + i)).toList();
    private static final List<ModelResourceLocation> INSIDE = IntStream.rangeClosed(0, 5).mapToObj(i -> model("inside_" + i)).toList();

    private static ItemStack hovered = ItemStack.EMPTY;
    private static ItemStack lastHovered = ItemStack.EMPTY;

    private DormantTreasureRenderer(Minecraft minecraft) {
        super(minecraft.getBlockEntityRenderDispatcher(), minecraft.getEntityModels());
    }

    private static ModelResourceLocation model(String name) {
        return ModelResourceLocation.standalone(DormantTreasures.locate("item/dormant_treasure_" + name));
    }

    @SubscribeEvent
    public static void onRegisterModels(ModelEvent.RegisterAdditional event) {
        event.register(CLOSED);
        OPEN.forEach(event::register);
        INSIDE.forEach(event::register);
    }

    @SubscribeEvent
    public static void onRegisterColors(RegisterColorHandlersEvent.Item event) {
        event.register((stack, layer) -> layer == 1
                ? FastColor.ARGB32.opaque(TreasureTier.of(Minecraft.getInstance().level.registryAccess(), stack).windowColor())
                : -1, TreasuresRegistry.DORMANT_TREASURE);
    }

    @SubscribeEvent
    public static void onRegisterExtensions(RegisterClientExtensionsEvent event) {
        event.registerItem(new IClientItemExtensions() {
            private DormantTreasureRenderer renderer;

            @Override
            public BlockEntityWithoutLevelRenderer getCustomRenderer() {
                if (renderer == null) renderer = new DormantTreasureRenderer(Minecraft.getInstance());
                return renderer;
            }
        }, TreasuresRegistry.DORMANT_TREASURE);
    }

    @SubscribeEvent
    public static void onRenderFrame(RenderFrameEvent.Pre event) {
        lastHovered = hovered;
        hovered = ItemStack.EMPTY;
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onGatherTooltip(RenderTooltipEvent.GatherComponents event) {
        hovered = event.getItemStack();
    }

    @Override
    public void renderByItem(ItemStack stack, ItemDisplayContext context, PoseStack poseStack, MultiBufferSource buffers, int light, int overlay) {
        poseStack.pushPose();
        poseStack.translate(0.5F, 0.5F, 0.5F);
        if (isOpen(stack, context)) renderOpen(stack, 0, poseStack, buffers, buffers, light, overlay);
        else renderShell(CLOSED, stack, poseStack, buffers, light, overlay);
        poseStack.popPose();
    }

    private static boolean isOpen(ItemStack stack, ItemDisplayContext context) {
        return switch (context) {
            case GUI -> isHovered(stack);
            case GROUND, FIXED, HEAD, NONE -> false;
            default -> true;
        };
    }

    private static boolean isHovered(ItemStack stack) {
        if (stack == hovered || stack == lastHovered) return true;
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.screen instanceof AbstractContainerScreen<?> screen) return stack == screen.getMenu().getCarried();
        return minecraft.player != null && stack == minecraft.player.getMainHandItem();
    }

    static void renderOpen(ItemStack stack, int broken, PoseStack poseStack, MultiBufferSource buffers, MultiBufferSource flatBuffers, int light, int overlay) {
        Minecraft minecraft = Minecraft.getInstance();
        ItemStack item = DormantTreasure.of(stack).item();
        if (item.isEmpty()) {
            renderShell(CLOSED, stack, poseStack, flatBuffers, light, overlay);
            return;
        }
        renderShell(INSIDE.get(broken), stack, poseStack, flatBuffers, light, overlay);

        BakedModel itemModel = minecraft.getItemRenderer().getModel(item, minecraft.level, null, 0);
        poseStack.pushPose();
        poseStack.last().pose().scale(0.55F, 0.55F, itemModel.isGui3d() ? 0.03F : 0.4F);
        minecraft.getItemRenderer().render(item, ItemDisplayContext.GUI, false, poseStack, itemModel.usesBlockLight() ? buffers : flatBuffers, LightTexture.FULL_BRIGHT, overlay, itemModel);
        poseStack.popPose();
        renderShell(OPEN.get(broken), stack, poseStack, flatBuffers, light, overlay);
    }

    private static void renderShell(ModelResourceLocation model, ItemStack stack, PoseStack poseStack, MultiBufferSource buffers, int light, int overlay) {
        Minecraft minecraft = Minecraft.getInstance();
        minecraft.getItemRenderer().render(stack, ItemDisplayContext.NONE, false, poseStack, buffers, light, overlay, minecraft.getModelManager().getModel(model));
    }
}
