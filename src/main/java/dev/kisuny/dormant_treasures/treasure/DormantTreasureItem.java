package dev.kisuny.dormant_treasures.treasure;

import dev.kisuny.dormant_treasures.TreasuresRegistry;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

import java.util.List;

public class DormantTreasureItem extends Item {
    public DormantTreasureItem(Properties properties) {
        super(properties);
    }

    @Override
    public Component getName(ItemStack stack) {
        return stack.has(TreasuresRegistry.TREASURE)
                ? Component.translatable(getDescriptionId() + "." + DormantTreasure.of(stack).tier().getPath())
                : super.getName(stack);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        ItemStack item = DormantTreasure.of(stack).item();
        if (item.isEmpty() || context.registries() == null) return;
        tooltip.add(item.getHoverName().copy().withColor(TreasureTier.of(context.registries(), stack).color()));
        tooltip.add(Component.translatable(getDescriptionId() + ".tooltip", Component.keybind("key.attack")).withStyle(ChatFormatting.GRAY));
    }

    @Override
    public boolean shouldCauseReequipAnimation(ItemStack oldStack, ItemStack newStack, boolean slotChanged) {
        return slotChanged || !newStack.is(this);
    }
}
