package dev.kisuny.dormant_treasures.treasure;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.kisuny.dormant_treasures.DormantTreasures;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeInput;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.conditions.ConditionalOps;
import net.neoforged.neoforge.common.crafting.SizedIngredient;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.List;
import java.util.Optional;

public record AwakeningRecipe(Optional<ResourceLocation> tier, Optional<ResourceLocation> treasure, List<SizedIngredient> steps) implements Recipe<RecipeInput> {
    private static final Codec<SizedIngredient> AVAILABLE = ConditionalOps.createConditionalCodec(SizedIngredient.NESTED_CODEC).comapFlatMap(
            step -> step.map(DataResult::success).orElseGet(() -> DataResult.error(() -> "Conditions of this step are not met")), Optional::of);
    private static final Codec<SizedIngredient> STEP = Codec.recursive("awakening_step",
            step -> Codec.withAlternative(AVAILABLE, step.fieldOf("fallback").codec()));

    private static final MapCodec<AwakeningRecipe> CODEC = RecordCodecBuilder.<AwakeningRecipe>mapCodec(instance -> instance.group(
            ResourceLocation.CODEC.optionalFieldOf("tier").forGetter(AwakeningRecipe::tier),
            ResourceLocation.CODEC.optionalFieldOf("treasure").forGetter(AwakeningRecipe::treasure),
            STEP.listOf(1, 64).fieldOf("steps").forGetter(AwakeningRecipe::steps)
    ).apply(instance, AwakeningRecipe::new)).validate(recipe -> recipe.tier.isPresent() || recipe.treasure.isPresent()
            ? DataResult.success(recipe)
            : DataResult.error(() -> "Awakening recipe needs a tier or a treasure"));

    private static final StreamCodec<RegistryFriendlyByteBuf, AwakeningRecipe> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.optional(ResourceLocation.STREAM_CODEC), AwakeningRecipe::tier,
            ByteBufCodecs.optional(ResourceLocation.STREAM_CODEC), AwakeningRecipe::treasure,
            SizedIngredient.STREAM_CODEC.apply(ByteBufCodecs.list()), AwakeningRecipe::steps,
            AwakeningRecipe::new
    );

    private static final DeferredRegister<RecipeType<?>> TYPES = DeferredRegister.create(Registries.RECIPE_TYPE, DormantTreasures.MOD_ID);
    private static final DeferredRegister<RecipeSerializer<?>> SERIALIZERS = DeferredRegister.create(Registries.RECIPE_SERIALIZER, DormantTreasures.MOD_ID);

    public static final DeferredHolder<RecipeType<?>, RecipeType<AwakeningRecipe>> TYPE =
            TYPES.register("awakening", () -> RecipeType.simple(DormantTreasures.locate("awakening")));
    public static final DeferredHolder<RecipeSerializer<?>, RecipeSerializer<AwakeningRecipe>> SERIALIZER =
            SERIALIZERS.register("awakening", () -> new RecipeSerializer<AwakeningRecipe>() {
                @Override
                public MapCodec<AwakeningRecipe> codec() {
                    return CODEC;
                }

                @Override
                public StreamCodec<RegistryFriendlyByteBuf, AwakeningRecipe> streamCodec() {
                    return STREAM_CODEC;
                }
            });

    public static void register(IEventBus modEventBus) {
        TYPES.register(modEventBus);
        SERIALIZERS.register(modEventBus);
    }

    public static Optional<AwakeningRecipe> find(RecipeManager recipes, ResourceLocation treasure, ResourceLocation tier) {
        List<AwakeningRecipe> all = recipes.getAllRecipesFor(TYPE.get()).stream().map(RecipeHolder::value).toList();
        return all.stream().filter(recipe -> recipe.treasure.equals(Optional.of(treasure))).findFirst()
                .or(() -> all.stream().filter(recipe -> recipe.treasure.isEmpty() && recipe.tier.equals(Optional.of(tier))).findFirst());
    }

    public AwakeningStep step(int progress) {
        for (int i = 0; i < steps.size(); i++) {
            int count = steps.get(i).count();
            if (progress < count) return new AwakeningStep(Optional.of(steps.get(i)), count - progress, steps.subList(i + 1, Math.min(i + 4, steps.size())));
            progress -= count;
        }
        return new AwakeningStep(Optional.empty(), 0, List.of());
    }

    @Override
    public boolean matches(RecipeInput input, Level level) {
        return false;
    }

    @Override
    public ItemStack assemble(RecipeInput input, HolderLookup.Provider registries) {
        return ItemStack.EMPTY;
    }

    @Override
    public boolean canCraftInDimensions(int width, int height) {
        return true;
    }

    @Override
    public ItemStack getResultItem(HolderLookup.Provider registries) {
        return ItemStack.EMPTY;
    }

    @Override
    public boolean isSpecial() {
        return true;
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return SERIALIZER.get();
    }

    @Override
    public RecipeType<?> getType() {
        return TYPE.get();
    }
}
