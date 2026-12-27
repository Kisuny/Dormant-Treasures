package dev.kisuny.dormant_treasures.treasure;

import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.common.crafting.SizedIngredient;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Optional;

public record AwakeningStep(Optional<SizedIngredient> ingredient, int remaining, List<SizedIngredient> upcoming) {
    @Nullable
    public static AwakeningStep of(Level level, ItemStack shell) {
        DormantTreasure treasure = DormantTreasure.of(shell);
        return AwakeningRecipe.find(level.getRecipeManager(), treasure.id(), treasure.tier()).map(recipe -> recipe.step(treasure.progress())).orElse(null);
    }

    public boolean done() {
        return ingredient.isEmpty();
    }

    public boolean last() {
        return remaining == 1 && upcoming.isEmpty();
    }

    public boolean accepts(ItemStack stack) {
        return ingredient.isPresent() && ingredient.get().ingredient().test(stack);
    }

    public ItemStack findIn(Player player) {
        if (accepts(player.getOffhandItem())) return player.getOffhandItem();
        for (ItemStack stack : player.getInventory().items) if (accepts(stack)) return stack;
        return ItemStack.EMPTY;
    }
}
