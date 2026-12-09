package net.byAqua3.avaritia.mixin;

import java.util.UUID;

import net.byAqua3.avaritia.item.ItemMatterCluster;
import net.minecraft.stats.Stats;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ItemEntity.class)
public abstract class MixinItemEntity {

	@Shadow
	private int pickupDelay;

	@Shadow
	private UUID target;

	@Shadow
	public abstract ItemStack getItem();

	@Inject(method = "playerTouch", at = @At("HEAD"), cancellable = true)
	private void avaritia$mergeMatterCluster(Player player, CallbackInfo callback) {
		ItemEntity self = (ItemEntity) (Object) this;
		if (self.level().isClientSide() || this.pickupDelay != 0) {
			return;
		}
		if (this.target != null && !this.target.equals(player.getUUID())) {
			return;
		}
		ItemStack stack = this.getItem();
		if (stack.isEmpty() || !(stack.getItem() instanceof ItemMatterCluster)) {
			return;
		}
		Item item = stack.getItem();
		int count = stack.getCount();
		if (ItemMatterCluster.mergeIntoInventory(player, stack)) {
			player.take(self, count);
			self.discard();
			player.awardStat(Stats.ITEM_PICKED_UP.get(item), count);
			player.onItemPickup(self);
			callback.cancel();
		}
	}
}
