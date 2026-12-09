package net.byAqua3.avaritia.test;

import java.util.ArrayList;
import java.util.List;

import com.mojang.serialization.JsonOps;
import net.byAqua3.avaritia.Avaritia;
import net.byAqua3.avaritia.component.ClusterContainerContents;
import net.byAqua3.avaritia.item.ItemInfinityBow;
import net.byAqua3.avaritia.item.ItemInfinitySword;
import net.byAqua3.avaritia.item.ItemMatterCluster;
import net.byAqua3.avaritia.loader.AvaritiaBlocks;
import net.byAqua3.avaritia.loader.AvaritiaItems;
import net.byAqua3.avaritia.loader.AvaritiaRecipes;
import net.byAqua3.avaritia.loader.AvaritiaSingularities;
import net.byAqua3.avaritia.tile.TileExtremeCraftingTable;
import net.byAqua3.avaritia.tile.TileInfinityChest;
import net.byAqua3.avaritia.tile.TileNeutronCollector;
import net.byAqua3.avaritia.tile.TileNeutroniumCompressor;
import net.byAqua3.avaritia.util.RecipeUtils;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.transfer.v1.item.ItemStorage;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.phys.AABB;

public class PortGameplayTest implements FabricClientGameTest {

	@Override
	public void runTest(ClientGameTestContext context) {
		try (var server = context.worldBuilder().createServer(); var connection = server.connect()) {
			context.waitFor(client -> client.level != null && client.gui.screen() == null
					&& RecipeUtils.getExtremeCraftingRecipes(client.level).stream().anyMatch(recipe -> recipe.resultStack().is(AvaritiaItems.INFINITY_SWORD))
					&& RecipeUtils.getExtremeCraftingRecipes(client.level).stream().anyMatch(recipe -> recipe.resultStack().is(AvaritiaItems.ULTIMATE_STEW))
					&& RecipeUtils.getCompressorRecipes(client.level).stream().anyMatch(recipe -> recipe.resultStack().is(AvaritiaItems.IRON_SINGULARITY)), 200);
			context.waitTicks(5);
			context.runOnClient(client -> {
				if (client.getSingleplayerServer() != null) {
					throw new AssertionError("Recipe sync must be tested without an integrated server");
				}
			});
			server.runOnServer(instance -> {
				ServerPlayer player = instance.getPlayerList().getPlayers().getFirst();
				ServerLevel level = instance.overworld();

				assertFoodEffect(player, AvaritiaItems.ULTIMATE_STEW, MobEffects.REGENERATION);
				assertFoodEffect(player, AvaritiaItems.COSMIC_MEATBALLS, MobEffects.STRENGTH);
				assertCompressorNotInExtremeCrafting(instance, level);
				assertTilePersistence(level);
				assertMachineDropsOnBreak(level);
				assertInfinityChestTransferApi(level);
				assertToolsArmorAndTags(instance, level, player);
				assertMatterClusterMerge(player);
				assertSingularitiesAndAdvancement(instance);
			});
		}
	}

	private static void assertFoodEffect(ServerPlayer player, Item item, Holder<MobEffect> expectedEffect) {
		player.getFoodData().setFoodLevel(1);
		ItemStack result = new ItemStack(item).finishUsingItem(player.level(), player);
		var effect = player.getEffect(expectedEffect);
		if (!result.isEmpty() || player.getFoodData().getFoodLevel() != 20
				|| effect == null || effect.getAmplifier() != 1 || effect.getDuration() != 5 * 60 * 20) {
			throw new AssertionError("Unexpected food or effect after consuming " + item);
		}
	}

	@SuppressWarnings({ "unchecked", "rawtypes" })
	private static void assertCompressorNotInExtremeCrafting(MinecraftServer server, ServerLevel level) {
		CraftingInput singleIronBlock = CraftingInput.of(1, 1, List.of(new ItemStack(Items.IRON_BLOCK)));
		var extremeMatch = server.getRecipeManager().getRecipeFor(
				(RecipeType) AvaritiaRecipes.EXTREME_CRAFTING, singleIronBlock, level);
		if (extremeMatch.isPresent()) {
			throw new AssertionError("Compressor recipe leaked into EXTREME_CRAFTING: " + extremeMatch.get());
		}
		var compressorMatch = server.getRecipeManager().getRecipeFor(
				(RecipeType) AvaritiaRecipes.COMPRESSOR, singleIronBlock, level);
		if (compressorMatch.isEmpty()) {
			throw new AssertionError("Compressor recipe missing from COMPRESSOR recipe type");
		}
	}

	private static void assertTilePersistence(ServerLevel level) {
		var lookup = level.registryAccess();

		// Extreme crafting table 81-slot persistence
		TileExtremeCraftingTable table = new TileExtremeCraftingTable(BlockPos.ZERO, AvaritiaBlocks.EXTREME_CRAFTING_TABLE.defaultBlockState());
		table.matrix.setItem(0, new ItemStack(Items.DIAMOND, 3));
		table.matrix.setItem(80, new ItemStack(Items.NETHER_STAR, 2));
		CompoundTag tableTag = table.saveCustomOnly(lookup);
		TileExtremeCraftingTable loadedTable = new TileExtremeCraftingTable(BlockPos.ZERO, AvaritiaBlocks.EXTREME_CRAFTING_TABLE.defaultBlockState());
		loadedTable.loadCustomOnly(TagValueInput.create(ProblemReporter.DISCARDING, lookup, tableTag));
		if (!loadedTable.matrix.getItem(0).is(Items.DIAMOND) || loadedTable.matrix.getItem(0).getCount() != 3
				|| !loadedTable.matrix.getItem(80).is(Items.NETHER_STAR) || loadedTable.matrix.getItem(80).getCount() != 2) {
			throw new AssertionError("Extreme crafting table failed to persist matrix slots");
		}

		// Compressor separate matrix & result persistence
		TileNeutroniumCompressor compressor = new TileNeutroniumCompressor(BlockPos.ZERO, AvaritiaBlocks.COMPRESSOR.defaultBlockState());
		compressor.matrix.setItem(0, new ItemStack(Items.IRON_BLOCK, 12));
		compressor.result.setItem(0, new ItemStack(AvaritiaItems.IRON_SINGULARITY, 1));
		CompoundTag compTag = compressor.saveCustomOnly(lookup);
		TileNeutroniumCompressor loadedComp = new TileNeutroniumCompressor(BlockPos.ZERO, AvaritiaBlocks.COMPRESSOR.defaultBlockState());
		loadedComp.loadCustomOnly(TagValueInput.create(ProblemReporter.DISCARDING, lookup, compTag));
		if (!loadedComp.matrix.getItem(0).is(Items.IRON_BLOCK) || loadedComp.matrix.getItem(0).getCount() != 12
				|| !loadedComp.result.getItem(0).is(AvaritiaItems.IRON_SINGULARITY) || loadedComp.result.getItem(0).getCount() != 1) {
			throw new AssertionError("Compressor failed to persist matrix/result independently");
		}

		// Infinity Chest >99 stack and slot 299 persistence + ClusterContainerContents >99 codec
		TileInfinityChest chest = new TileInfinityChest(BlockPos.ZERO, AvaritiaBlocks.INFINITY_CHEST.defaultBlockState());
		chest.chest.setItem(0, new ItemStack(Items.DIAMOND, 500));
		chest.chest.setItem(299, new ItemStack(Items.EMERALD, 1234));
		CompoundTag chestTag = chest.saveCustomOnly(lookup);
		TileInfinityChest loadedChest = new TileInfinityChest(BlockPos.ZERO, AvaritiaBlocks.INFINITY_CHEST.defaultBlockState());
		loadedChest.loadCustomOnly(TagValueInput.create(ProblemReporter.DISCARDING, lookup, chestTag));
		if (loadedChest.chest.getItem(0).getCount() != 500 || loadedChest.chest.getItem(299).getCount() != 1234) {
			throw new AssertionError("Infinity chest lost >99 stack or slot 299 on save/load");
		}

		ClusterContainerContents contents = ClusterContainerContents.fromItems(List.of(new ItemStack(Items.GOLD_INGOT, 500)));
		var encoded = ClusterContainerContents.CODEC.encodeStart(lookup.createSerializationContext(JsonOps.INSTANCE), contents)
				.getOrThrow();
		ClusterContainerContents decoded = ClusterContainerContents.CODEC.parse(lookup.createSerializationContext(JsonOps.INSTANCE), encoded)
				.getOrThrow();
		if (decoded.getStackInSlot(0).getCount() != 500) {
			throw new AssertionError("ClusterContainerContents failed to round-trip >99 stack");
		}
	}

	private static void assertMachineDropsOnBreak(ServerLevel level) {
		BlockPos collectorPos = new BlockPos(10, 100, 10);
		level.setBlockAndUpdate(collectorPos, AvaritiaBlocks.NEUTRON_COLLECTOR.defaultBlockState());
		if (level.getBlockEntity(collectorPos) instanceof TileNeutronCollector collector) {
			collector.result.setItem(0, new ItemStack(AvaritiaItems.NEUTRON_PILE, 5));
		}
		level.destroyBlock(collectorPos, false);
		List<ItemEntity> collectorDrops = level.getEntitiesOfClass(ItemEntity.class, new AABB(collectorPos).inflate(2.0D),
				e -> e.getItem().is(AvaritiaItems.NEUTRON_PILE) && e.getItem().getCount() == 5);
		if (collectorDrops.isEmpty()) {
			throw new AssertionError("Breaking Neutron Collector did not drop stored Neutron Piles");
		}
		collectorDrops.forEach(ItemEntity::discard);

		BlockPos compressorPos = new BlockPos(14, 100, 10);
		level.setBlockAndUpdate(compressorPos, AvaritiaBlocks.COMPRESSOR.defaultBlockState());
		if (level.getBlockEntity(compressorPos) instanceof TileNeutroniumCompressor compressor) {
			compressor.matrix.setItem(0, new ItemStack(Items.IRON_BLOCK, 7));
			compressor.result.setItem(0, new ItemStack(AvaritiaItems.IRON_SINGULARITY, 2));
		}
		level.destroyBlock(compressorPos, false);
		List<ItemEntity> inputDrops = level.getEntitiesOfClass(ItemEntity.class, new AABB(compressorPos).inflate(2.0D),
				e -> e.getItem().is(Items.IRON_BLOCK) && e.getItem().getCount() == 7);
		List<ItemEntity> outputDrops = level.getEntitiesOfClass(ItemEntity.class, new AABB(compressorPos).inflate(2.0D),
				e -> e.getItem().is(AvaritiaItems.IRON_SINGULARITY) && e.getItem().getCount() == 2);
		if (inputDrops.isEmpty() || outputDrops.isEmpty()) {
			throw new AssertionError("Breaking Neutronium Compressor did not drop stored input/output items");
		}
		inputDrops.forEach(ItemEntity::discard);
		outputDrops.forEach(ItemEntity::discard);
	}

	private static void assertInfinityChestTransferApi(ServerLevel level) {
		BlockPos chestPos = new BlockPos(18, 100, 10);
		level.setBlockAndUpdate(chestPos, AvaritiaBlocks.INFINITY_CHEST.defaultBlockState());
		var storage = ItemStorage.SIDED.find(level, chestPos, Direction.UP);
		if (storage == null) {
			throw new AssertionError("Infinity Chest did not expose ItemStorage.SIDED");
		}
		try (Transaction tx = Transaction.openOuter()) {
			long inserted = storage.insert(ItemVariant.of(Items.DIAMOND), 200, tx);
			if (inserted != 200) {
				throw new AssertionError("Expected to insert 200 diamonds into Infinity Chest, inserted " + inserted);
			}
			tx.commit();
		}
		if (!(level.getBlockEntity(chestPos) instanceof TileInfinityChest chest)
				|| chest.chest.getItem(0).getCount() != 200) {
			throw new AssertionError("Infinity Chest did not store 200 diamonds in slot 0 via Transfer API");
		}
		level.removeBlock(chestPos, false);
	}

	private static void assertToolsArmorAndTags(MinecraftServer server, ServerLevel level, ServerPlayer player) {
		// Infinity Pickaxe Fortune X
		ItemStack pickaxe = new ItemStack(AvaritiaItems.INFINITY_PICKAXE);
		pickaxe.getItem().onCraftedBy(pickaxe, player);
		int fortune = EnchantmentHelper.getItemEnchantmentLevel(level.registryAccess().getOrThrow(Enchantments.FORTUNE), pickaxe);
		if (fortune != 10) {
			throw new AssertionError("Expected Fortune 10 on Infinity Pickaxe, got " + fortune);
		}

		// Infinity Bow releaseUsing must not consume arrows
		player.getInventory().clearContent();
		player.getInventory().setItem(0, new ItemStack(Items.ARROW, 10));
		ItemStack bow = new ItemStack(AvaritiaItems.INFINITY_BOW);
		((ItemInfinityBow) AvaritiaItems.INFINITY_BOW).releaseUsing(bow, level, player, 5);
		if (player.getInventory().getItem(0).getCount() != 10) {
			throw new AssertionError("Infinity Bow releaseUsing consumed arrows");
		}

		// Infinity Armor blocks normal damage, while Infinity Sword pierces it (4 damage) and kills mobs
		player.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
		player.removeAllEffects();
		player.setItemSlot(EquipmentSlot.HEAD, new ItemStack(AvaritiaItems.INFINITY_HELMET));
		player.setItemSlot(EquipmentSlot.CHEST, new ItemStack(AvaritiaItems.INFINITY_CHESTPLATE));
		player.setItemSlot(EquipmentSlot.LEGS, new ItemStack(AvaritiaItems.INFINITY_LEGGINGS));
		player.setItemSlot(EquipmentSlot.FEET, new ItemStack(AvaritiaItems.INFINITY_BOOTS));
		player.setHealth(player.getMaxHealth());
		float beforeHealth = player.getHealth();

		var zombie = new net.minecraft.world.entity.monster.zombie.Zombie(level);
		zombie.setPos(0.5, 101.0, 2.5);
		level.addFreshEntity(zombie);

		player.hurtServer(level, level.damageSources().mobAttack(zombie), 10.0F);
		if (player.getHealth() != beforeHealth) {
			throw new AssertionError("Infinity Armor failed to block normal mob attack damage");
		}
		ItemStack sword = new ItemStack(AvaritiaItems.INFINITY_SWORD);
		sword.getItem().hurtEnemy(sword, player, zombie);
		if (player.getHealth() >= beforeHealth) {
			throw new AssertionError("Infinity Sword did not pierce Infinity Armor: health=" + player.getHealth());
		}

		ItemInfinitySword.onLeftClickEntity(sword, player, zombie);
		if (zombie.isAlive() && zombie.getHealth() > 0.0F) {
			throw new AssertionError("Infinity Sword onLeftClickEntity did not kill zombie");
		}
		zombie.discard();

		player.setHealth(player.getMaxHealth());
		player.setItemSlot(EquipmentSlot.HEAD, ItemStack.EMPTY);
		player.setItemSlot(EquipmentSlot.CHEST, ItemStack.EMPTY);
		player.setItemSlot(EquipmentSlot.LEGS, ItemStack.EMPTY);
		player.setItemSlot(EquipmentSlot.FEET, ItemStack.EMPTY);

		// #avaritia:immortal ItemEntity is invulnerable on load
		ItemEntity immortal = new ItemEntity(level, 0.5, 101.0, 0.5, new ItemStack(AvaritiaItems.INFINITY_INGOT));
		level.addFreshEntity(immortal);
		if (!immortal.isInvulnerable()) {
			throw new AssertionError("Immortal ItemEntity was not marked invulnerable on load");
		}
		immortal.discard();
	}

	private static void assertMatterClusterMerge(ServerPlayer player) {
		player.getInventory().clearContent();
		List<ItemStack> first = new ArrayList<>();
		first.add(new ItemStack(Items.COBBLESTONE, 64));
		first.add(new ItemStack(Items.COBBLESTONE, 36));
		player.getInventory().setItem(0, ItemMatterCluster.makeCluster(first));

		List<ItemStack> second = new ArrayList<>();
		second.add(new ItemStack(Items.STONE, 50));
		ItemStack incoming = ItemMatterCluster.makeCluster(second);
		boolean absorbed = ItemMatterCluster.mergeIntoInventory(player, incoming);
		int mergedCount = ItemMatterCluster.getClusterCount(ItemMatterCluster.getClusterItems(player.getInventory().getItem(0)));
		if (!absorbed || !incoming.isEmpty() || mergedCount != 150) {
			throw new AssertionError("Matter Cluster merge failed: absorbed=" + absorbed + ", count=" + mergedCount);
		}
	}

	private static void assertSingularitiesAndAdvancement(MinecraftServer server) {
		if (!AvaritiaSingularities.getInstance().getSingularities().isEmpty()) {
			throw new AssertionError("ProjectE singularities should not load without ProjectE");
		}
		if (server.getAdvancements().get(Avaritia.id("root")) == null) {
			throw new AssertionError("Missing root advancement");
		}
	}
}
