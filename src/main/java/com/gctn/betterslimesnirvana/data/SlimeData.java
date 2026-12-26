package com.gctn.betterslimesnirvana.data;

import com.gctn.betterslimesnirvana.BetterSlimesNirvana;
import com.gctn.betterslimesnirvana.SlimeContent;
import com.gctn.betterslimesnirvana.SlimeKind;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import net.minecraft.core.HolderLookup;
import net.minecraft.data.loot.LootTableProvider;
import net.minecraft.data.structures.SnbtToNbt;
import net.minecraft.data.tags.EntityTypeTagsProvider;
import net.minecraft.data.tags.ItemTagsProvider;
import net.minecraft.data.tags.TagsProvider;
import net.minecraft.tags.EntityTypeTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.neoforged.neoforge.client.model.generators.ItemModelProvider;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.data.event.GatherDataEvent;

public final class SlimeData {
    private SlimeData() {}

    public static void gather(GatherDataEvent event) {
        var generator = event.getGenerator();
        var output = generator.getPackOutput();
        var lookup = event.getLookupProvider();
        var files = event.getExistingFileHelper();
        String modId = BetterSlimesNirvana.MOD_ID;
        generator.addProvider(event.includeDev(), new SnbtToNbt(output, event.getInputs()));

        generator.addProvider(event.includeClient(), new SlimeLanguage(output, false));
        generator.addProvider(event.includeClient(), new SlimeLanguage(output, true));
        generator.addProvider(event.includeClient(), new ItemModelProvider(output, modId, files) {
            @Override
            protected void registerModels() {
                for (SlimeKind kind : SlimeKind.values()) {
                    spawnEggItem(SlimeContent.egg(kind));
                    if (kind.hasColoredBall()) {
                        basicItem(SlimeContent.ball(kind));
                    }
                }
            }
        });

        generator.addProvider(event.includeServer(), new LootTableProvider(output, Set.of(), List.of(
                new LootTableProvider.SubProviderEntry(SlimeLoot::new, LootContextParamSets.ENTITY)), lookup));
        generator.addProvider(event.includeServer(), new SlimeRecipes(output, lookup));
        generator.addProvider(event.includeServer(), new ItemTagsProvider(output, lookup,
                CompletableFuture.completedFuture(TagsProvider.TagLookup.empty()), modId, files) {
            @Override
            protected void addTags(HolderLookup.Provider provider) {
                for (SlimeKind kind : SlimeKind.values()) {
                    if (kind.hasColoredBall()) {
                        tag(SlimeContent.COLORED_BALLS).add(SlimeContent.ball(kind));
                    }
                }
                tag(Tags.Items.SLIME_BALLS).addTag(SlimeContent.COLORED_BALLS);
                tag(ItemTags.FROG_FOOD).addTag(SlimeContent.COLORED_BALLS);
            }
        });
        generator.addProvider(event.includeServer(), new EntityTypeTagsProvider(output, lookup, modId, files) {
            @Override
            protected void addTags(HolderLookup.Provider provider) {
                // 青蛙本身还会检查史莱姆大小，标签只需排除固定为大型的王。
                for (SlimeKind kind : SlimeKind.values()) {
                    if (kind != SlimeKind.KING) {
                        tag(EntityTypeTags.FROG_FOOD).add(SlimeContent.type(kind));
                    }
                }
            }
        });
    }
}
