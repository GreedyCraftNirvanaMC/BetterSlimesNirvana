package com.gctn.betterslimesnirvana.data;

import com.gctn.betterslimesnirvana.BetterSlimesNirvana;
import com.gctn.betterslimesnirvana.SlimeContent;
import java.util.concurrent.CompletableFuture;
import net.minecraft.core.HolderLookup;
import net.minecraft.data.PackOutput;
import net.minecraft.data.recipes.RecipeCategory;
import net.minecraft.data.recipes.RecipeOutput;
import net.minecraft.data.recipes.RecipeProvider;
import net.minecraft.data.recipes.ShapedRecipeBuilder;
import net.minecraft.data.recipes.ShapelessRecipeBuilder;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.neoforged.neoforge.common.Tags;

final class SlimeRecipes extends RecipeProvider {
    SlimeRecipes(PackOutput output, CompletableFuture<HolderLookup.Provider> registries) {
        super(output, registries);
    }

    @Override
    protected void buildRecipes(RecipeOutput output) {
        // 原版 1.21.1 的配方直接指定黏液球物品。用独立命名空间补足配方，避免改写原版或其他数据包。
        var balls = SlimeContent.COLORED_BALLS;
        ShapedRecipeBuilder.shaped(RecipeCategory.REDSTONE, Items.STICKY_PISTON)
                .pattern("S").pattern("P").define('S', balls).define('P', Items.PISTON)
                .unlockedBy("has_colored_ball", has(balls)).save(output, BetterSlimesNirvana.id("sticky_piston"));
        ShapedRecipeBuilder.shaped(RecipeCategory.TOOLS, Items.LEAD, 2)
                .pattern("~~ ").pattern("~S ").pattern("  ~").define('S', balls).define('~', Items.STRING)
                .unlockedBy("has_colored_ball", has(balls)).save(output, BetterSlimesNirvana.id("lead"));
        ShapelessRecipeBuilder.shapeless(RecipeCategory.BREWING, Items.MAGMA_CREAM)
                .requires(balls).requires(Items.BLAZE_POWDER)
                .unlockedBy("has_colored_ball", has(balls)).save(output, BetterSlimesNirvana.id("magma_cream"));
        // 任意一格使用彩色球，其余八格允许混用原版和通用标签中的黏液球。
        ShapelessRecipeBuilder.shapeless(RecipeCategory.REDSTONE, Items.SLIME_BLOCK)
                .requires(balls).requires(Ingredient.of(Tags.Items.SLIME_BALLS), 8)
                .unlockedBy("has_colored_ball", has(balls)).save(output, BetterSlimesNirvana.id("slime_block"));
        ShapelessRecipeBuilder.shapeless(RecipeCategory.MISC, Items.SLIME_BALL)
                .requires(balls).unlockedBy("has_colored_ball", has(balls))
                .save(output, BetterSlimesNirvana.id("slime_ball"));
    }
}
