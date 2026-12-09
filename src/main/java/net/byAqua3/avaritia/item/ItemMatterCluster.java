package net.byAqua3.avaritia.item;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

import it.unimi.dsi.fastutil.objects.Object2IntMap;
import it.unimi.dsi.fastutil.objects.Object2IntOpenHashMap;
import net.byAqua3.avaritia.component.ClusterContainerContents;
import net.byAqua3.avaritia.event.AvaritiaClientEvent;
import net.byAqua3.avaritia.loader.AvaritiaDataComponents;
import net.byAqua3.avaritia.loader.AvaritiaItems;
import net.byAqua3.avaritia.loader.AvaritiaTabs;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.Level;

public class ItemMatterCluster extends Item {

	public static final int INTERNAL_INV_SIZE = 512;

	public static final int CAPACITY = 4096;

	public ItemMatterCluster(Properties properties) {
		super(properties.stacksTo(1));
		AvaritiaTabs.BLACK_ITEMS.add(this);
	}

	public static ItemStack makeCluster(List<ItemStack> itemStacks) {
		SimpleContainer clusterInventory = new SimpleContainer(INTERNAL_INV_SIZE);
		int count = 0;
		for (ItemStack itemStack : itemStacks) {
			if (itemStack.isEmpty()) {
				continue;
			}
			if (count < CAPACITY) {
				int allowed = Math.min(itemStack.getCount(), CAPACITY - count);
				ItemStack toAdd = itemStack.copyWithCount(allowed);
				ItemStack leftover = clusterInventory.addItem(toAdd);
				int added = allowed - leftover.getCount();
				if (added > 0) {
					count += added;
					itemStack.shrink(added);
				}
			}
		}
		if (count > 0) {
			ItemStack cluster = new ItemStack(AvaritiaItems.MATTER_CLUSTER);
			cluster.update(AvaritiaDataComponents.CLUSTER_CONTAINER, ClusterContainerContents.EMPTY,
					clusterContainer -> ClusterContainerContents.fromItems(clusterInventory.getItems()));
			return cluster;
		}
		return ItemStack.EMPTY;
	}

	/**
	 * Merges as many items as possible from {@code incoming} into existing non-full
	 * matter clusters in {@code player}'s inventory. Mutates {@code incoming} to
	 * contain only the unmerged remainder (or empties it if fully absorbed).
	 *
	 * @return {@code true} if {@code incoming} was completely absorbed into existing clusters
	 */
	public static boolean mergeIntoInventory(Player player, ItemStack incoming) {
		if (incoming.isEmpty() || !(incoming.getItem() instanceof ItemMatterCluster)) {
			return false;
		}
		List<ItemStack> remaining = new ArrayList<>();
		for (ItemStack stack : getClusterItems(incoming)) {
			if (!stack.isEmpty()) {
				remaining.add(stack.copy());
			}
		}
		if (remaining.isEmpty()) {
			return false;
		}

		boolean changed = false;
		var invItems = player.getInventory().getNonEquipmentItems();
		for (int i = 0; i < invItems.size() && getClusterCount(remaining) > 0; i++) {
			ItemStack existingCluster = invItems.get(i);
			if (existingCluster.isEmpty() || !(existingCluster.getItem() instanceof ItemMatterCluster)) {
				continue;
			}
			List<ItemStack> existingItems = new ArrayList<>();
			for (ItemStack stack : getClusterItems(existingCluster)) {
				if (!stack.isEmpty()) {
					existingItems.add(stack.copy());
				}
			}
			int existingCount = getClusterCount(existingItems);
			if (existingCount >= CAPACITY) {
				continue;
			}
			int beforeRemaining = getClusterCount(remaining);
			List<ItemStack> combined = new ArrayList<>(existingItems.size() + remaining.size());
			combined.addAll(existingItems);
			combined.addAll(remaining);
			ItemStack merged = makeCluster(combined);
			int afterRemaining = getClusterCount(remaining);
			if (afterRemaining < beforeRemaining && !merged.isEmpty()) {
				invItems.set(i, merged);
				changed = true;
			}
		}

		if (!changed) {
			return false;
		}
		if (getClusterCount(remaining) <= 0) {
			incoming.setCount(0);
			return true;
		}
		ItemStack rebuilt = makeCluster(remaining);
		if (rebuilt.isEmpty()) {
			incoming.setCount(0);
			return true;
		}
		incoming.set(AvaritiaDataComponents.CLUSTER_CONTAINER,
				rebuilt.getOrDefault(AvaritiaDataComponents.CLUSTER_CONTAINER, ClusterContainerContents.EMPTY));
		return false;
	}

	public static List<ItemStack> getClusterItems(ItemStack cluster) {
		ClusterContainerContents clusterContainer = cluster.getOrDefault(AvaritiaDataComponents.CLUSTER_CONTAINER, ClusterContainerContents.EMPTY);
		return clusterContainer.getItems();
	}

	public static int getClusterCount(List<ItemStack> itemStacks) {
		int itemCount = 0;

		for (ItemStack itemStack : itemStacks) {
			if (!itemStack.isEmpty()) {
				itemCount += itemStack.getCount();
			}
		}
		return itemCount;
	}

	@Override
	public void appendHoverText(ItemStack stack, Item.TooltipContext context, TooltipDisplay display, Consumer<Component> output, TooltipFlag flag) {
		if (!stack.has(AvaritiaDataComponents.CLUSTER_CONTAINER)) {
			return;
		}

		List<ItemStack> itemStacks = getClusterItems(stack);

		if (getClusterCount(itemStacks) > 0) {
			output.accept(Component.translatable("tooltip.matter_cluster.counter", getClusterCount(itemStacks), CAPACITY));
			output.accept(Component.literal(""));
		}

		if (AvaritiaClientEvent.isShiftDown.getAsBoolean()) {
			Object2IntMap<Item> object2IntMap = new Object2IntOpenHashMap<>();
			for (ItemStack itemStack : itemStacks) {
				if (!itemStack.isEmpty()) {
					object2IntMap.put(itemStack.getItem(), itemStack.getCount() + object2IntMap.getOrDefault(itemStack.getItem(), 0));
				}
			}
			object2IntMap.forEach((item, count) -> {
				output.accept(Component.literal(new ItemStack(item).getHoverName().getString() + ChatFormatting.GRAY.toString() + " × " + count));
			});
		} else {
			output.accept(Component.translatable("tooltip.matter_cluster.desc").withStyle(ChatFormatting.DARK_GRAY));
			output.accept(Component.translatable("tooltip.matter_cluster.desc2").withStyle(ChatFormatting.ITALIC).withStyle(ChatFormatting.DARK_GRAY));
		}
	}

	@Override
	public InteractionResult use(Level level, Player player, InteractionHand hand) {
		ItemStack stack = player.getItemInHand(hand);
		if (!stack.has(AvaritiaDataComponents.CLUSTER_CONTAINER)) {
			return InteractionResult.PASS;
		}
		List<ItemStack> itemStacks = getClusterItems(stack);
		if (getClusterCount(itemStacks) <= 0) {
			return InteractionResult.PASS;
		}

		if (!level.isClientSide()) {
			for (ItemStack itemStack : itemStacks) {
				if (!itemStack.isEmpty()) {
					ItemEntity itemEntity = new ItemEntity(level, player.getX(), player.getY(), player.getZ(), itemStack.copy());
					itemEntity.setDefaultPickUpDelay();
					level.addFreshEntity(itemEntity);
				}
			}
		}
		player.setItemInHand(hand, ItemStack.EMPTY);
		return InteractionResult.SUCCESS;
	}
}
