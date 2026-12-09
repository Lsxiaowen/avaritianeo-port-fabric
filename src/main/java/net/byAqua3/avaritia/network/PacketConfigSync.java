package net.byAqua3.avaritia.network;

import net.byAqua3.avaritia.Avaritia;
import net.byAqua3.avaritia.loader.AvaritiaConfigs;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

public record PacketConfigSync(boolean highJump, boolean speed, double speedValue,
		int productionTicks, int maxStackSize) implements CustomPacketPayload {

	public static final Type<PacketConfigSync> TYPE = new Type<>(Avaritia.id("config_sync"));

	public static final StreamCodec<RegistryFriendlyByteBuf, PacketConfigSync> STREAM_CODEC =
			StreamCodec.of(PacketConfigSync::toNetwork, PacketConfigSync::fromNetwork);

	public static PacketConfigSync fromCurrent() {
		return new PacketConfigSync(AvaritiaConfigs.highJump, AvaritiaConfigs.speed, AvaritiaConfigs.speedValue,
				AvaritiaConfigs.productionTicks, AvaritiaConfigs.maxStackSize);
	}

	@Override
	public Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}

	private static PacketConfigSync fromNetwork(RegistryFriendlyByteBuf buf) {
		return new PacketConfigSync(buf.readBoolean(), buf.readBoolean(), buf.readDouble(),
				buf.readVarInt(), buf.readVarInt());
	}

	private static void toNetwork(RegistryFriendlyByteBuf buf, PacketConfigSync packet) {
		buf.writeBoolean(packet.highJump);
		buf.writeBoolean(packet.speed);
		buf.writeDouble(packet.speedValue);
		buf.writeVarInt(packet.productionTicks);
		buf.writeVarInt(packet.maxStackSize);
	}

	public static void apply(PacketConfigSync packet) {
		AvaritiaConfigs.applySynced(packet.highJump, packet.speed, packet.speedValue,
				packet.productionTicks, packet.maxStackSize);
	}
}
