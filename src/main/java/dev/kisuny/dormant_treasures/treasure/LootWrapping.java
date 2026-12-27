package dev.kisuny.dormant_treasures.treasure;

import dev.kisuny.dormant_treasures.DormantTreasures;
import dev.kisuny.dormant_treasures.TreasuresConfig;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;

public final class LootWrapping {
    private static final TagKey<EntityType<?>> DROPS_TREASURES = TagKey.create(Registries.ENTITY_TYPE, DormantTreasures.locate("drops_treasures"));

    public static void onLivingDrops(LivingDropsEvent event) {
        if (!TreasuresConfig.WRAP_LOOT.get() || !event.getEntity().getType().is(DROPS_TREASURES)) return;
        event.getDrops().forEach(drop -> drop.setItem(wrap(drop.getItem(), (ServerLevel) drop.level())));
    }

    public static void wrapLoot(ObjectArrayList<ItemStack> loot, ServerLevel level) {
        if (TreasuresConfig.WRAP_LOOT.get()) loot.replaceAll(stack -> wrap(stack, level));
    }

    private static ItemStack wrap(ItemStack stack, ServerLevel level) {
        ResourceLocation item = BuiltInRegistries.ITEM.getKey(stack.getItem());
        return level.registryAccess().registryOrThrow(TreasureTier.REGISTRY).keySet().stream()
                .filter(tier -> stack.is(TreasureTier.treasures(tier)) && AwakeningRecipe.find(level.getRecipeManager(), item, tier).isPresent())
                .findFirst()
                .map(tier -> DormantTreasure.wrap(stack.getItem(), tier))
                .orElse(stack);
    }
}
