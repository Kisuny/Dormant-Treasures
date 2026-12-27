package dev.kisuny.dormant_treasures.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import dev.kisuny.dormant_treasures.treasure.LootWrapping;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.LootContext;
import net.neoforged.neoforge.common.CommonHooks;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(value = CommonHooks.class, priority = 2000, remap = false)
public abstract class CommonHooksMixin {
    @ModifyReturnValue(method = "modifyLoot(Lnet/minecraft/resources/ResourceLocation;Lit/unimi/dsi/fastutil/objects/ObjectArrayList;Lnet/minecraft/world/level/storage/loot/LootContext;)Lit/unimi/dsi/fastutil/objects/ObjectArrayList;", at = @At("RETURN"))
    private static ObjectArrayList<ItemStack> dormant_treasures$wrapLoot(ObjectArrayList<ItemStack> loot, ResourceLocation table, ObjectArrayList<ItemStack> generated, LootContext context) {
        if (table != null && !table.getPath().startsWith("blocks/")) LootWrapping.wrapLoot(loot, context.getLevel());
        return loot;
    }
}
