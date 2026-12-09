package net.byAqua3.avaritia.util;

import java.util.ArrayList;
import java.util.List;

import net.byAqua3.avaritia.loader.AvaritiaConfigs;
import net.byAqua3.avaritia.tile.TileInfinityChest;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.item.base.SingleStackStorage;
import net.fabricmc.fabric.api.transfer.v1.storage.base.CombinedSlottedStorage;
import net.fabricmc.fabric.api.transfer.v1.storage.base.SingleSlotStorage;
import net.minecraft.world.item.ItemStack;

/**
 * Fabric Transfer API storage wrapper for {@link TileInfinityChest} supporting
 * stack sizes up to {@link AvaritiaConfigs#maxStackSize} per slot across all 300 slots.
 */
public class WrapperInfinityChest extends CombinedSlottedStorage<ItemVariant, SingleSlotStorage<ItemVariant>> {

	public WrapperInfinityChest(TileInfinityChest tile) {
		super(createSlots(tile));
	}

	private static List<SingleSlotStorage<ItemVariant>> createSlots(TileInfinityChest tile) {
		int size = tile.chest.getContainerSize();
		List<SingleSlotStorage<ItemVariant>> slots = new ArrayList<>(size);
		for (int i = 0; i < size; i++) {
			slots.add(new InfinitySlotStorage(tile, i));
		}
		return slots;
	}

	private static final class InfinitySlotStorage extends SingleStackStorage {
		private final TileInfinityChest tile;
		private final int slot;

		private InfinitySlotStorage(TileInfinityChest tile, int slot) {
			this.tile = tile;
			this.slot = slot;
		}

		@Override
		protected ItemStack getStack() {
			return this.tile.chest.getItem(this.slot);
		}

		@Override
		protected void setStack(ItemStack stack) {
			this.tile.chest.getItems().set(this.slot, stack);
		}

		@Override
		protected int getCapacity(ItemVariant itemVariant) {
			return Math.max(this.getStack().getCount(), AvaritiaConfigs.maxStackSize);
		}

		@Override
		protected void onFinalCommit() {
			this.tile.setChanged();
		}
	}
}
