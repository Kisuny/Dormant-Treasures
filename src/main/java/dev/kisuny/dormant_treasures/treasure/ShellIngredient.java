package dev.kisuny.dormant_treasures.treasure;

import dev.kisuny.dormant_treasures.DormantTreasures;
import net.minecraft.core.HolderSet;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.crafting.ICustomIngredient;
import net.neoforged.neoforge.common.crafting.IngredientType;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

import java.util.stream.Stream;

public record ShellIngredient(ResourceLocation tier) implements ICustomIngredient {
    private static final DeferredRegister<IngredientType<?>> TYPES = DeferredRegister.create(NeoForgeRegistries.Keys.INGREDIENT_TYPES, DormantTreasures.MOD_ID);
    private static final DeferredHolder<IngredientType<?>, IngredientType<ShellIngredient>> TYPE = TYPES.register("shell",
            () -> new IngredientType<>(ResourceLocation.CODEC.fieldOf("tier").xmap(ShellIngredient::new, ShellIngredient::tier)));

    public static void register(IEventBus modEventBus) {
        TYPES.register(modEventBus);
    }

    @Override
    public boolean test(ItemStack stack) {
        return DormantTreasure.is(stack) && DormantTreasure.of(stack).tier().equals(tier);
    }

    @Override
    public Stream<ItemStack> getItems() {
        return BuiltInRegistries.ITEM.getTag(TreasureTier.treasures(tier)).stream().flatMap(HolderSet::stream).map(item -> DormantTreasure.wrap(item.value(), tier));
    }

    @Override
    public boolean isSimple() {
        return false;
    }

    @Override
    public IngredientType<?> getType() {
        return TYPE.get();
    }
}
