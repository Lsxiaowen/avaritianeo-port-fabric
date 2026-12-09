package net.byAqua3.avaritia.inventory;

import java.util.Optional;

import net.byAqua3.avaritia.inventory.slot.SlotInfinity;
import net.byAqua3.avaritia.loader.AvaritiaBlocks;
import net.byAqua3.avaritia.loader.AvaritiaConfigs;
import net.byAqua3.avaritia.loader.AvaritiaMenus;
import net.byAqua3.avaritia.tile.TileInfinityChest;
import net.minecraft.core.BlockPos;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ClickAction;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

public class MenuInfinityChest extends AbstractContainerMenu {

	private final TileInfinityChest tile;

	public MenuInfinityChest(int id, Inventory inventory, BlockPos pos) {
		this(id, inventory, (TileInfinityChest) inventory.player.level().getBlockEntity(pos));
	}

	public MenuInfinityChest(int id, Inventory inventory, TileInfinityChest tile) {
		super(AvaritiaMenus.INFINITY_CHEST, id);
		this.tile = tile;
		this.tile.chest.startOpen(inventory.player);

		for (int y = 0; y < 12; y++) {
			for (int i = 0; i < 25; i++) {
				this.addSlot(new SlotInfinity(tile.chest, i + y * 25, 8 + i * 18, 18 + y * 18));
			}
		}

		for (int y = 0; y < 3; y++) {
			for (int i = 0; i < 9; i++) {
				this.addSlot(new Slot(inventory, i + y * 9 + 9, 152 + i * 18, 248 + y * 18));
			}
		}
		for (int x = 0; x < 9; x++) {
			this.addSlot(new Slot(inventory, x, 152 + x * 18, 306));
		}
	}

	public TileInfinityChest getTile() {
		return this.tile;
	}

	public static boolean canItemQuickReplace(Container inventory, Slot slot, ItemStack stack, boolean stackSizeMatters, int maxStackSize) {
		boolean empty = slot == null || !slot.hasItem();
		if (empty) {
			return true;
		}
		long projected = (long) slot.getItem().getCount() + (stackSizeMatters ? 0L : stack.getCount());
		int limit = slot instanceof SlotInfinity ? maxStackSize : stack.getMaxStackSize();
		return ItemStack.isSameItemSameComponents(stack, slot.getItem()) && projected < limit;
	}

	public int getSlotMaxStack(Slot slot, ItemStack stack) {
		int maxStackSize = Math.max(stack.getCount(), AvaritiaConfigs.maxStackSize);
		return slot instanceof SlotInfinity ? Math.min(slot.getMaxStackSize(), maxStackSize) : slot.getMaxStackSize(stack);
	}

	public int getSlotMaxStack(Slot slot) {
		return this.getSlotMaxStack(slot, slot.getItem());
	}

	public ItemStack safeInsert(Slot slot, ItemStack stack, int increment) {
		if (stack.isEmpty() || !slot.mayPlace(stack)) {
			return stack;
		}
		ItemStack existing = slot.getItem();
		int maxSpace = Math.max(0, this.getSlotMaxStack(slot, stack) - existing.getCount());
		int toInsert = Math.min(Math.min(increment, stack.getCount()), maxSpace);
		if (toInsert <= 0) {
			return stack;
		}

		if (existing.isEmpty()) {
			slot.setByPlayer(stack.split(toInsert));
		} else if (ItemStack.isSameItemSameComponents(existing, stack)) {
			stack.shrink(toInsert);
			existing.grow(toInsert);
			slot.setByPlayer(existing);
		}
		return stack;
	}

	@Override
	public void clicked(int slotId, int button, ContainerInput input, Player player) {
		Inventory inventory = player.getInventory();

		if (input == ContainerInput.QUICK_CRAFT) {
			int prevStatus = this.quickcraftStatus;
			this.quickcraftStatus = getQuickcraftHeader(button);
			if ((prevStatus != 1 || this.quickcraftStatus != 2) && prevStatus != this.quickcraftStatus) {
				this.resetQuickCraft();
			} else if (this.getCarried().isEmpty()) {
				this.resetQuickCraft();
			} else if (this.quickcraftStatus == 0) {
				this.quickcraftType = getQuickcraftType(button);
				if (isValidQuickcraftType(this.quickcraftType, player)) {
					this.quickcraftStatus = 1;
					this.quickcraftSlots.clear();
				} else {
					this.resetQuickCraft();
				}
			} else if (this.quickcraftStatus == 1) {
				if (slotId >= 0 && slotId < this.slots.size()) {
					Slot slot = this.slots.get(slotId);
					ItemStack carried = this.getCarried();
					if (canItemQuickReplace(this.tile.chest, slot, carried, true, this.getSlotMaxStack(slot))
							&& slot.mayPlace(carried)
							&& (this.quickcraftType == 2 || carried.getCount() > this.quickcraftSlots.size())
							&& this.canDragTo(slot)) {
						this.quickcraftSlots.add(slot);
					}
				}
			} else if (this.quickcraftStatus == 2) {
				if (!this.quickcraftSlots.isEmpty()) {
					if (this.quickcraftSlots.size() == 1) {
						int singleSlot = this.quickcraftSlots.iterator().next().index;
						this.resetQuickCraft();
						this.clicked(singleSlot, this.quickcraftType, ContainerInput.PICKUP, player);
						return;
					}

					ItemStack carriedCopy = this.getCarried().copy();
					if (carriedCopy.isEmpty()) {
						this.resetQuickCraft();
						return;
					}

					int remainingCount = this.getCarried().getCount();

					for (Slot targetSlot : this.quickcraftSlots) {
						ItemStack carried = this.getCarried();
						if (targetSlot != null
								&& canItemQuickReplace(this.tile.chest, targetSlot, carried, true, this.getSlotMaxStack(targetSlot))
								&& targetSlot.mayPlace(carried)
								&& (this.quickcraftType == 2 || carried.getCount() >= this.quickcraftSlots.size())
								&& this.canDragTo(targetSlot)) {
							int existingCount = targetSlot.hasItem() ? targetSlot.getItem().getCount() : 0;
							int limit = Math.min(this.tile.chest.getMaxStackSize(carriedCopy), this.getSlotMaxStack(targetSlot, carriedCopy));
							int placeCount = getQuickCraftPlaceCount(this.quickcraftSlots.size(), this.quickcraftType, carriedCopy);
							int nextCount = (int) Math.min((long) existingCount + placeCount, limit);
							remainingCount -= nextCount - existingCount;
							targetSlot.setByPlayer(carriedCopy.copyWithCount(nextCount));
						}
					}

					carriedCopy.setCount(remainingCount);
					this.setCarried(carriedCopy);
				}

				this.resetQuickCraft();
			} else {
				this.resetQuickCraft();
			}
		} else if (this.quickcraftStatus != 0) {
			this.resetQuickCraft();
		} else if ((input == ContainerInput.PICKUP || input == ContainerInput.QUICK_MOVE) && (button == 0 || button == 1)) {
			ClickAction clickAction = button == 0 ? ClickAction.PRIMARY : ClickAction.SECONDARY;
			if (slotId == SLOT_CLICKED_OUTSIDE) {
				if (!this.getCarried().isEmpty()) {
					if (clickAction == ClickAction.PRIMARY) {
						player.drop(this.getCarried(), true);
						this.setCarried(ItemStack.EMPTY);
					} else {
						player.drop(this.getCarried().split(1), true);
					}
				}
			} else if (input == ContainerInput.QUICK_MOVE) {
				if (slotId < 0 || slotId >= this.slots.size()) {
					return;
				}
				Slot slot = this.slots.get(slotId);
				if (!slot.mayPickup(player)) {
					return;
				}
				ItemStack moved = this.quickMoveStack(player, slotId);
				while (!moved.isEmpty() && ItemStack.isSameItem(slot.getItem(), moved)) {
					moved = this.quickMoveStack(player, slotId);
				}
			} else {
				if (slotId < 0 || slotId >= this.slots.size()) {
					return;
				}
				Slot slot = this.slots.get(slotId);
				ItemStack slotStack = slot.getItem();
				ItemStack carried = this.getCarried();
				player.updateTutorialInventoryAction(carried, slot.getItem(), clickAction);
				if (!this.tryItemClickBehaviourOverride(player, clickAction, slot, slotStack, carried)) {
					if (slotStack.isEmpty()) {
						if (!carried.isEmpty()) {
							int toPlace = clickAction == ClickAction.PRIMARY ? carried.getCount() : 1;
							this.setCarried(this.safeInsert(slot, carried, toPlace));
						}
					} else if (slot.mayPickup(player)) {
						if (carried.isEmpty()) {
							int cap = Math.min(64, slotStack.getMaxStackSize());
							int available = Math.min(cap, slotStack.getCount());
							int toTake = clickAction == ClickAction.PRIMARY ? available : (available + 1) / 2;
							Optional<ItemStack> taken = slot.tryRemove(toTake, cap, player);
							taken.ifPresent(stack -> {
								this.setCarried(stack);
								slot.onTake(player, stack);
							});
						} else if (slot.mayPlace(carried)) {
							if (ItemStack.isSameItemSameComponents(slotStack, carried)) {
								int toPlace = clickAction == ClickAction.PRIMARY ? carried.getCount() : 1;
								this.setCarried(this.safeInsert(slot, carried, toPlace));
							} else if (carried.getCount() <= this.getSlotMaxStack(slot, carried)
									&& slotStack.getCount() <= Math.min(64, slotStack.getMaxStackSize())) {
								this.setCarried(slotStack);
								slot.setByPlayer(carried);
							}
						} else if (ItemStack.isSameItemSameComponents(slotStack, carried)) {
							Optional<ItemStack> taken = slot.tryRemove(slotStack.getCount(),
									carried.getMaxStackSize() - carried.getCount(), player);
							taken.ifPresent(stack -> {
								carried.grow(stack.getCount());
								slot.onTake(player, stack);
							});
						}
					}
				}
				slot.setChanged();
			}
		} else if (input == ContainerInput.SWAP && ((button >= 0 && button < 9) || button == 40)) {
			if (slotId < 0 || slotId >= this.slots.size()) {
				return;
			}
			ItemStack hotbarStack = inventory.getItem(button);
			Slot slot = this.slots.get(slotId);
			ItemStack slotStack = slot.getItem();
			if (!hotbarStack.isEmpty() || !slotStack.isEmpty()) {
				if (hotbarStack.isEmpty()) {
					if (slot.mayPickup(player)) {
						int limit = Math.min(slotStack.getCount(), Math.min(64, slotStack.getMaxStackSize()));
						ItemStack extracted = slotStack.split(limit);
						inventory.setItem(button, extracted);
						slot.setChanged();
						slot.onTake(player, extracted);
					}
				} else if (slotStack.isEmpty()) {
					if (slot.mayPlace(hotbarStack)) {
						int limit = this.getSlotMaxStack(slot, hotbarStack);
						if (hotbarStack.getCount() > limit) {
							slot.setByPlayer(hotbarStack.split(limit));
						} else {
							inventory.setItem(button, ItemStack.EMPTY);
							slot.setByPlayer(hotbarStack);
						}
					}
				} else if (slot.mayPickup(player) && slot.mayPlace(hotbarStack)
						&& slotStack.getCount() <= Math.min(slotStack.getMaxStackSize(), Math.min(64, slot.getMaxStackSize()))) {
					inventory.setItem(button, slotStack);
					slot.setByPlayer(hotbarStack);
					slot.onTake(player, slotStack);
				}
			}
		} else if (input == ContainerInput.CLONE && player.hasInfiniteMaterials() && this.getCarried().isEmpty() && slotId >= 0 && slotId < this.slots.size()) {
			Slot slot = this.slots.get(slotId);
			if (slot.hasItem()) {
				ItemStack slotStack = slot.getItem();
				this.setCarried(slotStack.copyWithCount(Math.min(64, slotStack.getMaxStackSize())));
			}
		} else if (input == ContainerInput.THROW && this.getCarried().isEmpty() && slotId >= 0 && slotId < this.slots.size()) {
			Slot slot = this.slots.get(slotId);
			int cap = Math.min(64, slot.getItem().getMaxStackSize());
			int amount = button == 0 ? 1 : Math.min(cap, slot.getItem().getCount());
			ItemStack dropped = slot.safeTake(amount, cap, player);
			player.drop(dropped, true);
		} else if (input == ContainerInput.PICKUP_ALL && slotId >= 0 && slotId < this.slots.size()) {
			Slot targetSlot = this.slots.get(slotId);
			ItemStack carried = this.getCarried();
			if (!carried.isEmpty() && (!targetSlot.hasItem() || !targetSlot.mayPickup(player))) {
				int start = button == 0 ? 0 : this.slots.size() - 1;
				int step = button == 0 ? 1 : -1;

				for (int pass = 0; pass < 2; pass++) {
					for (int idx = start; idx >= 0 && idx < this.slots.size() && carried.getCount() < carried.getMaxStackSize(); idx += step) {
						Slot candidate = this.slots.get(idx);
						if (candidate.hasItem()
								&& canItemQuickReplace(this.tile.chest, candidate, carried, true, this.getSlotMaxStack(candidate))
								&& candidate.mayPickup(player)
								&& this.canTakeItemForPickAll(carried, candidate)) {
							ItemStack candidateStack = candidate.getItem();
							if (pass != 0 || candidateStack.getCount() != candidateStack.getMaxStackSize()) {
								ItemStack taken = candidate.safeTake(candidateStack.getCount(),
										carried.getMaxStackSize() - carried.getCount(), player);
								carried.grow(taken.getCount());
							}
						}
					}
				}
			}
		} else {
			super.clicked(slotId, button, input, player);
		}
	}

	protected boolean moveItemStackTo(ItemStack stack, int startIndex, int endIndex, boolean reverseDirection, boolean toPlayerInventory) {
		boolean moved = false;
		int i = reverseDirection ? endIndex - 1 : startIndex;

		if (!stack.isEmpty()) {
			while (reverseDirection ? i >= startIndex : i < endIndex) {
				Slot slot = this.slots.get(i);
				ItemStack existing = slot.getItem();
				if (!existing.isEmpty() && ItemStack.isSameItemSameComponents(stack, existing)) {
					int maxSize = toPlayerInventory
							? Math.min(Math.min(64, slot.getMaxStackSize()), stack.getMaxStackSize())
							: this.getSlotMaxStack(slot, stack);
					long sum = (long) existing.getCount() + stack.getCount();
					if (sum <= maxSize) {
						stack.setCount(0);
						existing.setCount((int) sum);
						slot.setChanged();
						moved = true;
					} else if (existing.getCount() < maxSize) {
						int delta = maxSize - existing.getCount();
						stack.shrink(delta);
						existing.setCount(maxSize);
						slot.setChanged();
						moved = true;
					}
				}

				i += reverseDirection ? -1 : 1;
			}
		}

		if (!stack.isEmpty()) {
			i = reverseDirection ? endIndex - 1 : startIndex;
			while (reverseDirection ? i >= startIndex : i < endIndex) {
				Slot slot = this.slots.get(i);
				if (slot.getItem().isEmpty() && slot.mayPlace(stack)) {
					int limit = toPlayerInventory
							? Math.min(Math.min(64, slot.getMaxStackSize()), stack.getMaxStackSize())
							: this.getSlotMaxStack(slot, stack);
					int toMove = Math.min(stack.getCount(), limit);
					if (toMove > 0) {
						slot.setByPlayer(stack.split(toMove));
						slot.setChanged();
						moved = true;
						break;
					}
				}

				i += reverseDirection ? -1 : 1;
			}
		}
		return moved;
	}

	@Override
	public ItemStack quickMoveStack(Player player, int index) {
		Slot slot = this.slots.get(index);
		if (slot == null || !slot.hasItem()) {
			return ItemStack.EMPTY;
		}
		ItemStack slotStack = slot.getItem();
		int beforeCount = slotStack.getCount();

		if (index < TileInfinityChest.SLOT_COUNT) {
			if (!this.moveItemStackTo(slotStack, TileInfinityChest.SLOT_COUNT, TileInfinityChest.SLOT_COUNT + 36, true, true)) {
				return ItemStack.EMPTY;
			}
		} else if (!this.moveItemStackTo(slotStack, 0, TileInfinityChest.SLOT_COUNT, false, false)) {
			return ItemStack.EMPTY;
		}

		if (slotStack.isEmpty()) {
			slot.setByPlayer(ItemStack.EMPTY);
		} else {
			slot.setChanged();
		}
		if (slotStack.getCount() == beforeCount) {
			return ItemStack.EMPTY;
		}
		slot.onTake(player, slotStack);
		return ItemStack.EMPTY;
	}

	@Override
	public void removed(Player player) {
		super.removed(player);
		this.tile.chest.stopOpen(player);
	}

	@Override
	public boolean stillValid(Player player) {
		BlockPos pos = this.tile.getBlockPos();
		return this.tile.getLevel().getBlockState(pos).is(AvaritiaBlocks.INFINITY_CHEST)
				&& player.distanceToSqr(pos.getX() + 0.5D, pos.getY() + 0.5D, pos.getZ() + 0.5D) <= 64.0D;
	}
}
