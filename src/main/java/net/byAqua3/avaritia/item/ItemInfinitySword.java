package net.byAqua3.avaritia.item;

import net.byAqua3.avaritia.damage.DamageSourceInfinity;
import net.byAqua3.avaritia.util.ItemUtils;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Entity.RemovalReason;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.boss.enderdragon.EnderDragonPart;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

public class ItemInfinitySword extends Item {

	public ItemInfinitySword(Item.Properties properties) {
		super(properties);
	}

	@Override
	public boolean isFoil(ItemStack stack) {
		return false;
	}

	public static InteractionResult onLeftClickEntity(ItemStack stack, Player player, Entity entity) {
		if (entity.level().isClientSide()) {
			return InteractionResult.PASS;
		}
		ServerLevel level = (ServerLevel) entity.level();
		DamageSourceInfinity damageSource = new DamageSourceInfinity(player);

		if (entity instanceof LivingEntity livingEntity) {
			if (livingEntity.getHealth() <= 0.0F) {
				livingEntity.remove(RemovalReason.KILLED);
			} else if (livingEntity instanceof Player targetPlayer && ItemUtils.isInfinityArmor(targetPlayer)) {
				livingEntity.hurtServer(level, damageSource, 4.0F);
			} else {
				livingEntity.hurtServer(level, damageSource, Float.MAX_VALUE);
				livingEntity.setHealth(0.0F);
				livingEntity.die(damageSource);
			}
			return InteractionResult.SUCCESS;
		}

		if (entity instanceof EnderDragonPart part) {
			EnderDragon dragon = part.parentMob;
			dragon.hurtServer(level, damageSource, Float.MAX_VALUE);
			var maxHealth = dragon.getAttribute(Attributes.MAX_HEALTH);
			if (maxHealth != null) {
				maxHealth.setBaseValue(0.0D);
			}
			dragon.setHealth(0.0F);
			dragon.die(damageSource);
			return InteractionResult.SUCCESS;
		}

		entity.hurtServer(level, damageSource, Float.MAX_VALUE);
		return InteractionResult.SUCCESS;
	}

	@Override
	public void hurtEnemy(ItemStack stack, LivingEntity entity, LivingEntity attacker) {
		if (entity != null && !entity.level().isClientSide()) {
			ServerLevel level = (ServerLevel) entity.level();
			DamageSourceInfinity damageSource = new DamageSourceInfinity(attacker);
			if (entity instanceof Player player && ItemUtils.isInfinityArmor(player)) {
				entity.hurtServer(level, damageSource, 4.0F);
				return;
			}
			entity.hurtServer(level, damageSource, Float.MAX_VALUE);
			entity.setHealth(0.0F);
			entity.die(damageSource);
		}
	}
}
