package net.fettlol.coloredslime;

import net.fabricmc.fabric.api.client.datagen.v1.provider.FabricModelProvider;
import net.fabricmc.fabric.api.datagen.v1.DataGeneratorEntrypoint;
import net.fabricmc.fabric.api.datagen.v1.FabricDataGenerator;
import net.fabricmc.fabric.api.datagen.v1.FabricPackOutput;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricBlockLootSubProvider;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricRecipeProvider;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricTagsProvider;
import net.fettlol.coloredslime.util.Helpers;
import net.minecraft.advancements.Advancement;
import net.minecraft.client.data.models.BlockModelGenerators;
import net.minecraft.client.data.models.ItemModelGenerators;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.data.recipes.RecipeCategory;
import net.minecraft.data.recipes.ShapedRecipeBuilder;
import net.minecraft.data.worldgen.BootstrapContext;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.function.Function;

public class ColoredSlimeDataGenerator implements DataGeneratorEntrypoint {
	@Override
	public void onInitializeDataGenerator(FabricDataGenerator generator) {
		FabricDataGenerator.Pack pack = generator.createPack();
		BlockTagsProvider blockTagsProvider = pack.addProvider(BlockTagsProvider::new);
		pack.addProvider((output, registriesFuture) -> new ItemTagsProvider(output, registriesFuture, blockTagsProvider));
		pack.addProvider(RecipeProvider::new);
		pack.addProvider(BlockLootSubProvider::new);
		pack.addProvider(ModelProvider::new);
	}

	private static class BlockTagsProvider extends FabricTagsProvider.BlockTagsProvider {
		public BlockTagsProvider(FabricPackOutput output, CompletableFuture<HolderLookup.Provider> completableFuture) {
			super(output, completableFuture);
		}

		private void addColoredBlocksToBlockTags(Function<DyeColor, Identifier> dyeToBlockId, List<TagKey<Block>> blockTags) {
			var builders = blockTags.stream().map(this::getOrCreateRawBuilder).toList();

			for (var color : DyeColor.values()) {
				var blockId = dyeToBlockId.apply(color);

				for (var builder : builders) {
					builder.addElement(blockId);
				}
			}
		}

		@Override
		protected void addTags(HolderLookup.Provider arg) {
			var slimeBuilder = getOrCreateRawBuilder(ColoredSlime.SLIMES_BLOCK_TAG);
			slimeBuilder.addElement(BuiltInRegistries.BLOCK.getKey(Blocks.SLIME_BLOCK));

			addColoredBlocksToBlockTags(Helpers::getColoredSlimeId, List.of(
				ColoredSlime.SLIMES_BLOCK_TAG,
				BlockTags.BLOCKS_MOTION_NO_LEAVES
			));

			var honeyBuilder = getOrCreateRawBuilder(ColoredSlime.HONEYS_BLOCK_TAG);
			honeyBuilder.addElement(BuiltInRegistries.BLOCK.getKey(Blocks.HONEY_BLOCK));

			addColoredBlocksToBlockTags(Helpers::getColoredHoneyId, List.of(
				ColoredSlime.HONEYS_BLOCK_TAG,
				BlockTags.PATHFINDING_STICKY,
				BlockTags.SUPPRESSES_BOUNCE,
				BlockTags.WALL_SIDE_SHAPE_OVERRIDE,
				BlockTags.SUPPORT_OVERRIDE_SNOW_LAYER,
				BlockTags.BLOCKS_MOTION_NO_LEAVES
			));
		}
	}

	private static class ItemTagsProvider extends FabricTagsProvider.ItemTagsProvider {
		public ItemTagsProvider(FabricPackOutput output, CompletableFuture<HolderLookup.Provider> completableFuture, @Nullable FabricTagsProvider.BlockTagsProvider blockTagsProvider) {
			super(output, completableFuture, blockTagsProvider);
		}

		@Override
		protected void addTags(HolderLookup.Provider arg) {
			copy(ColoredSlime.SLIMES_BLOCK_TAG, ColoredSlime.SLIMES_ITEM_TAG);
			copy(ColoredSlime.HONEYS_BLOCK_TAG, ColoredSlime.HONEYS_ITEM_TAG);
		}
	}

	private static class RecipeProvider extends FabricRecipeProvider {
		public RecipeProvider(FabricPackOutput output, CompletableFuture<HolderLookup.Provider> registriesFuture) {
			super(output, registriesFuture);
		}

		@Override
		protected net.minecraft.data.recipes.RecipeProvider createRecipeProvider(HolderLookup.Provider wrapperLookup, BootstrapContext<Recipe<?>> recipeOutput, BootstrapContext<Advancement> advancementOutput) {
			return new net.minecraft.data.recipes.RecipeProvider(recipeOutput, advancementOutput) {
				@Override
				public void buildRecipes() {
					for (DyeColor color : DyeColor.values()) {
						ShapedRecipeBuilder.shaped(BuiltInRegistries.ITEM, RecipeCategory.REDSTONE, ColoredSlime.SLIME_BLOCKS.get(color), 8)
							.group("slimes")
							.pattern("SSS")
							.pattern("SDS")
							.pattern("SSS")
							.define('S', tag(ColoredSlime.SLIMES_ITEM_TAG))
							.define('D', BuiltInRegistries.ITEM.getValue(Helpers.getDyeId(color)))
							.unlockedBy("has_slime", has(ColoredSlime.SLIMES_ITEM_TAG))
							.save(output);

						ShapedRecipeBuilder.shaped(BuiltInRegistries.ITEM, RecipeCategory.REDSTONE, ColoredSlime.HONEY_BLOCKS.get(color), 8)
							.group("honeys")
							.pattern("HHH")
							.pattern("HDH")
							.pattern("HHH")
							.define('H', tag(ColoredSlime.HONEYS_ITEM_TAG))
							.define('D', BuiltInRegistries.ITEM.getValue(Helpers.getDyeId(color)))
							.unlockedBy("has_honey", has(ColoredSlime.HONEYS_ITEM_TAG))
							.save(output);
					}
				}
			};
		}

		@Override
		public String getName() {
			return "Colored Slime Recipes";
		}
	}

	private static class BlockLootSubProvider extends FabricBlockLootSubProvider {
		protected BlockLootSubProvider(FabricPackOutput dataOutput, CompletableFuture<HolderLookup.Provider> registryLookup) {
			super(dataOutput, registryLookup);
		}

		@Override
		public void generate() {
			for (DyeColor color : DyeColor.values()) {
				dropOther(ColoredSlime.SLIME_BLOCKS.get(color), ColoredSlime.SLIME_BLOCK_ITEMS.get(color));
				dropOther(ColoredSlime.HONEY_BLOCKS.get(color), ColoredSlime.HONEY_BLOCK_ITEMS.get(color));
			}
		}
	}

	private static class ModelProvider extends FabricModelProvider {
		public ModelProvider(FabricPackOutput output) {
			super(output);
		}

		@Override
		public void generateBlockStateModels(BlockModelGenerators generators) {

		}

		@Override
		public void generateItemModels(ItemModelGenerators generators) {
			for (DyeColor color : DyeColor.values()) {
				generators.declareCustomModelItem(ColoredSlime.SLIME_BLOCK_ITEMS.get(color));
				generators.declareCustomModelItem(ColoredSlime.HONEY_BLOCK_ITEMS.get(color));
			}
		}
	}
}
