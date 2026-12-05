package net.byAqua3.avaritia.test;

import net.byAqua3.avaritia.loader.AvaritiaItems;
import net.byAqua3.avaritia.util.RecipeUtils;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.core.Holder;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

public class PortGameplayTest implements FabricClientGameTest {

	@Override
	public void runTest(ClientGameTestContext context) {
		try (var server = context.worldBuilder().createServer(); var connection = server.connect()) {
			context.waitFor(client -> client.level != null
					&& RecipeUtils.getExtremeCraftingRecipes(client.level).stream().anyMatch(recipe -> recipe.resultStack().is(AvaritiaItems.INFINITY_SWORD))
					&& RecipeUtils.getExtremeCraftingRecipes(client.level).stream().anyMatch(recipe -> recipe.resultStack().is(AvaritiaItems.ULTIMATE_STEW))
					&& RecipeUtils.getCompressorRecipes(client.level).stream().anyMatch(recipe -> recipe.resultStack().is(AvaritiaItems.IRON_SINGULARITY)));
			context.runOnClient(client -> {
				if (client.getSingleplayerServer() != null) {
					throw new AssertionError("Recipe sync must be tested without an integrated server");
				}
			});
			server.runOnServer(instance -> {
				ServerPlayer player = instance.getPlayerList().getPlayers().getFirst();
				assertFoodEffect(player, AvaritiaItems.ULTIMATE_STEW, MobEffects.REGENERATION);
				assertFoodEffect(player, AvaritiaItems.COSMIC_MEATBALLS, MobEffects.STRENGTH);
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
}
