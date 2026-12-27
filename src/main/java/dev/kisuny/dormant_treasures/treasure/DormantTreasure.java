package dev.kisuny.dormant_treasures.treasure;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.kisuny.dormant_treasures.DormantTreasures;
import dev.kisuny.dormant_treasures.TreasuresRegistry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

public record DormantTreasure(ResourceLocation id, ResourceLocation tier, int progress) {
    public static final Codec<DormantTreasure> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            ResourceLocation.CODEC.fieldOf("item").forGetter(DormantTreasure::id),
            ResourceLocation.CODEC.fieldOf("tier").forGetter(DormantTreasure::tier),
            Codec.INT.optionalFieldOf("progress", 0).forGetter(DormantTreasure::progress)
    ).apply(instance, DormantTreasure::new));

    private static final DormantTreasure EMPTY = new DormantTreasure(ResourceLocation.withDefaultNamespace("air"), DormantTreasures.locate("common"), 0);

    public static boolean is(ItemStack stack) {
        return stack.is(TreasuresRegistry.DORMANT_TREASURE);
    }

    public static DormantTreasure of(ItemStack stack) {
        return stack.getOrDefault(TreasuresRegistry.TREASURE, EMPTY);
    }

    public static ItemStack wrap(Item item, ResourceLocation tier) {
        ItemStack stack = TreasuresRegistry.DORMANT_TREASURE.toStack();
        stack.set(TreasuresRegistry.TREASURE, new DormantTreasure(BuiltInRegistries.ITEM.getKey(item), tier, 0));
        return stack;
    }

    public ItemStack item() {
        return new ItemStack(BuiltInRegistries.ITEM.get(id));
    }

    public DormantTreasure fed() {
        return new DormantTreasure(id, tier, progress + 1);
    }
}
