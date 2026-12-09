package net.byAqua3.avaritia.inventory.slot;

import net.byAqua3.avaritia.loader.AvaritiaConfigs;
import net.minecraft.world.Container;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

public class SlotInfinity extends Slot {

	public SlotInfinity(Container container, int slotId, int pX, int pY) {
		super(container, slotId, pX, pY);
	}

	@Override
	public int getMaxStackSize() {
		return this.container.getMaxStackSize();
	}

	@Override
	public int getMaxStackSize(ItemStack stack) {
		int maxStackSize = Math.max(stack.getCount(), AvaritiaConfigs.maxStackSize);
		return Math.min(this.getMaxStackSize(), maxStackSize);
	}
}
