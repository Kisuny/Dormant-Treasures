package dev.kisuny.dormant_treasures;

import dev.kisuny.dormant_treasures.treasure.AwakeningRecipe;
import dev.kisuny.dormant_treasures.treasure.DormantTreasure;
import dev.kisuny.dormant_treasures.treasure.DormantTreasureItem;
import dev.kisuny.dormant_treasures.treasure.ShellIngredient;
import dev.kisuny.dormant_treasures.treasure.TreasureTier;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class TreasuresRegistry {
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(DormantTreasures.MOD_ID);
    private static final DeferredRegister.DataComponents COMPONENTS = DeferredRegister.createDataComponents(Registries.DATA_COMPONENT_TYPE, DormantTreasures.MOD_ID);
    private static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, DormantTreasures.MOD_ID);

    public static final DeferredItem<DormantTreasureItem> DORMANT_TREASURE =
            ITEMS.register("dormant_treasure", () -> new DormantTreasureItem(new Item.Properties().stacksTo(1).rarity(Rarity.UNCOMMON)));
    public static final DeferredItem<Item> TREASURE_DUST = ITEMS.registerSimpleItem("treasure_dust");

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<DormantTreasure>> TREASURE =
            COMPONENTS.registerComponentType("treasure", builder -> builder.persistent(DormantTreasure.CODEC));

    static {
        TABS.register("main", () -> CreativeModeTab.builder()
                .title(Component.translatable("itemGroup.dormant_treasures"))
                .icon(DORMANT_TREASURE::toStack)
                .displayItems((parameters, output) -> {
                    output.accept(TREASURE_DUST);
                    TreasureTier.allTreasures(parameters.holders()).forEach(output::accept);
                })
                .build());
    }

    static void register(IEventBus modEventBus) {
        ITEMS.register(modEventBus);
        COMPONENTS.register(modEventBus);
        TABS.register(modEventBus);
        AwakeningRecipe.register(modEventBus);
        ShellIngredient.register(modEventBus);
    }
}
