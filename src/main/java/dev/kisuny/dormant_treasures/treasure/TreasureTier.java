package dev.kisuny.dormant_treasures.treasure;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.kisuny.dormant_treasures.DormantTreasures;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.TextColor;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.util.stream.Stream;

public record TreasureTier(int color, int windowColor, int hits) {
    public static final ResourceKey<Registry<TreasureTier>> REGISTRY = ResourceKey.createRegistryKey(DormantTreasures.locate("tier"));
    public static final TreasureTier DEFAULT = new TreasureTier(0xFFE08A, 0xCDCDD7, 3);

    private static final Codec<Integer> COLOR = TextColor.CODEC.xmap(TextColor::getValue, TextColor::fromRgb);
    public static final Codec<TreasureTier> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            COLOR.fieldOf("color").forGetter(TreasureTier::color),
            COLOR.fieldOf("window_color").forGetter(TreasureTier::windowColor),
            ExtraCodecs.intRange(1, 10).fieldOf("hits").forGetter(TreasureTier::hits)
    ).apply(instance, TreasureTier::new));

    public static TreasureTier of(HolderLookup.Provider registries, ItemStack stack) {
        ResourceKey<TreasureTier> key = ResourceKey.create(REGISTRY, DormantTreasure.of(stack).tier());
        return registries.lookup(REGISTRY).flatMap(tiers -> tiers.get(key)).map(tier -> tier.value()).orElse(DEFAULT);
    }

    public static TagKey<Item> treasures(ResourceLocation tier) {
        return TagKey.create(Registries.ITEM, tier);
    }

    public static Stream<ItemStack> allTreasures(HolderLookup.Provider registries) {
        HolderLookup<Item> items = registries.lookupOrThrow(Registries.ITEM);
        return registries.lookupOrThrow(REGISTRY).listElementIds().map(ResourceKey::location)
                .flatMap(tier -> items.get(treasures(tier)).stream().flatMap(tag -> tag.stream()).map(item -> DormantTreasure.wrap(item.value(), tier)));
    }
}
