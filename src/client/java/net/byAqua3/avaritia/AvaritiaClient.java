package net.byAqua3.avaritia;

import net.byAqua3.avaritia.config.AvaritiaClientConfig;
import net.byAqua3.avaritia.event.AvaritiaClientEvent;
import net.byAqua3.avaritia.loader.AvaritiaConfigs;
import net.byAqua3.avaritia.loader.AvaritiaEntityRenderers;
import net.byAqua3.avaritia.loader.AvaritiaItemModels;
import net.byAqua3.avaritia.loader.AvaritiaItems;
import net.byAqua3.avaritia.loader.AvaritiaModels;
import net.byAqua3.avaritia.loader.AvaritiaRenderTypes;
import net.byAqua3.avaritia.loader.AvaritiaScreens;
import net.byAqua3.avaritia.network.PacketConfigSync;
import net.byAqua3.avaritia.network.PacketSingularitySync;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.item.v1.ItemTooltipCallback;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.phys.Vec3;

public class AvaritiaClient implements ClientModInitializer {

	@Override
	public void onInitializeClient() {
		AvaritiaClientConfig.INSTANCE.load();
		AvaritiaClientEvent.isShiftDown = () -> Minecraft.getInstance().hasShiftDown();

		ItemTooltipCallback.EVENT.register((stack, context, flag, lines) ->
				AvaritiaClientEvent.applyInfinitySwordTooltip(stack, lines));
		ClientTickEvents.END_CLIENT_TICK.register(AvaritiaClient::onClientTick);

		AvaritiaRenderTypes.initialize();
		AvaritiaItemModels.register();
		AvaritiaModels.register();
		ClientPlayNetworking.registerGlobalReceiver(PacketSingularitySync.TYPE,
				(packet, context) -> context.client().execute(() -> PacketSingularitySync.apply(packet)));
		ClientPlayNetworking.registerGlobalReceiver(PacketConfigSync.TYPE,
				(packet, context) -> context.client().execute(() -> PacketConfigSync.apply(packet)));
		ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> AvaritiaConfigs.restoreLocal());

		AvaritiaEntityRenderers.registerEntityRenderers();
		AvaritiaScreens.registerScreens();
	}

	private static void onClientTick(Minecraft client) {
		if (client.isPaused() || client.player == null || !AvaritiaConfigs.speed) {
			return;
		}
		LocalPlayer player = client.player;
		if (!player.getItemBySlot(EquipmentSlot.FEET).is(AvaritiaItems.INFINITY_BOOTS)) {
			return;
		}
		boolean flying = player.getAbilities().flying;
		boolean swimming = player.isInWater();
		if (player.onGround() || flying || swimming) {
			boolean sneaking = player.isCrouching();
			float speed = (float) (0.15F * AvaritiaConfigs.speedValue)
					* (flying ? 1.1F : 1.0F)
					* (swimming ? 1.2F : 1.0F)
					* (sneaking ? 0.1F : 1.0F);
			if (player.zza > 0.0F) {
				player.moveRelative(speed, new Vec3(0.0D, 0.0D, 1.0D));
			} else if (player.zza < 0.0F) {
				player.moveRelative(-speed * 0.25F, new Vec3(0.0D, 0.0D, 1.0D));
			}
			if (player.xxa != 0.0F) {
				player.moveRelative(speed * 0.5F * Math.signum(player.xxa), new Vec3(1.0D, 0.0D, 0.0D));
			}
		}
	}
}
