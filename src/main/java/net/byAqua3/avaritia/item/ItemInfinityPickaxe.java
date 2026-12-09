package net.byAqua3.avaritia.item;

import java.util.ArrayList;
import java.util.List;

import net.byAqua3.avaritia.loader.AvaritiaDataComponents;
import net.byAqua3.avaritia.util.ItemUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseFireBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.GameEvent;

public class ItemInfinityPickaxe extends Item {

	public ItemInfinityPickaxe(Item.Properties properties) {
		super(properties.component(AvaritiaDataComponents.HAMMER, false));
	}

	private static void ensureFortune(ItemStack stack, Level level) {
		if (level.isClientSide()) {
			return;
		}
		var fortune = level.registryAccess().getOrThrow(Enchantments.FORTUNE);
		if (EnchantmentHelper.getItemEnchantmentLevel(fortune, stack) < 10) {
			stack.enchant(fortune, 10);
		}
	}

	@Override
	public void onCraftedBy(ItemStack stack, Player player) {
		super.onCraftedBy(stack, player);
		ensureFortune(stack, player.level());
	}

	@Override
	public void inventoryTick(ItemStack stack, ServerLevel level, Entity entity, EquipmentSlot slot) {
		super.inventoryTick(stack, level, entity, slot);
		ensureFortune(stack, level);
	}

	@Override
	public boolean isFoil(ItemStack stack) {
		return false;
	}

	@Override
	public float getDestroySpeed(ItemStack stack, BlockState state) {
		return Float.MAX_VALUE;
	}

	@Override
	public InteractionResult useOn(UseOnContext context) {
		Player player = context.getPlayer();
		return player != null && player.isShiftKeyDown()
				? use(context.getLevel(), player, context.getHand()) : super.useOn(context);
	}

	@Override
	public boolean mineBlock(ItemStack stack, Level level, BlockState state, BlockPos pos, LivingEntity livingEntity) {
		if (!level.isClientSide() && livingEntity instanceof Player player && stack.getOrDefault(AvaritiaDataComponents.HAMMER, false)) {
			List<ItemStack> drops = new ArrayList<>();

			for (int x = -7; x <= 8; x++) {
				for (int y = -7; y <= 8; y++) {
					for (int z = -7; z <= 8; z++) {
						BlockPos rangePos = new BlockPos(Mth.floor(pos.getX() + x), Mth.floor(pos.getY() + y), Mth.floor(pos.getZ() + z));
						BlockState rangeState = level.getBlockState(rangePos);
						if (rangeState.isAir()) {
							continue;
						}
						if (!player.isCreative()) {
							List<ItemStack> blockDrops = Block.getDrops(rangeState, (ServerLevel) level, rangePos, null, player, stack);
							if (!blockDrops.isEmpty()) {
								drops.addAll(blockDrops);
							} else {
								ItemStack fallback = new ItemStack(rangeState.getBlock());
								if (!fallback.isEmpty()) {
									drops.add(fallback);
								}
							}
						}
						if (!(rangeState.getBlock() instanceof BaseFireBlock)) {
							level.levelEvent(2001, rangePos, Block.getId(rangeState));
						}
						level.setBlockAndUpdate(rangePos, Blocks.AIR.defaultBlockState());
						level.gameEvent(GameEvent.BLOCK_DESTROY, rangePos, GameEvent.Context.of(player, rangeState));
					}
				}
			}
			if (!drops.isEmpty()) {
				ItemStack cluster = ItemMatterCluster.makeCluster(drops);
				if (!cluster.isEmpty()) {
					ItemEntity itemEntity = new ItemEntity(level, pos.getX(), pos.getY(), pos.getZ(), cluster);
					itemEntity.setDefaultPickUpDelay();
					level.addFreshEntity(itemEntity);
				}
			}
		}
		return true;
	}

	@Override
	public void hurtEnemy(ItemStack stack, LivingEntity entity, LivingEntity attacker) {
		if (entity != null && stack.getOrDefault(AvaritiaDataComponents.HAMMER, false)) {
			ItemUtils.launchTarget(entity, attacker);
		}
		super.hurtEnemy(stack, entity, attacker);
	}

	@Override
	public InteractionResult use(Level level, Player player, InteractionHand hand) {
		ItemStack stack = player.getItemInHand(hand);
		if (player.isShiftKeyDown()) {
			if (!level.isClientSide()) {
				stack.update(AvaritiaDataComponents.HAMMER, false, hammer -> !hammer);
			}
			return InteractionResult.SUCCESS;
		}
		return InteractionResult.PASS;
	}
}
