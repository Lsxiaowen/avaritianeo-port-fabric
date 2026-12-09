package net.byAqua3.avaritia.item;

import java.awt.Color;
import java.util.function.Consumer;

import net.byAqua3.avaritia.event.AvaritiaClientEvent;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;

public class ItemInfinitySingularity extends ItemSingularity {

	public ItemInfinitySingularity(Properties properties) {
		super(properties, 0, 0);
	}

	private static float currentHue() {
		return (System.currentTimeMillis() - AvaritiaClientEvent.lastTime) / 2000.0F;
	}

	private static Color hsbColor(float hue) {
		int rgb = Color.HSBtoRGB(hue, 1.0F, 1.0F);
		float r = ((rgb >> 16) & 0xFF) / 255.0F;
		float g = ((rgb >> 8) & 0xFF) / 255.0F;
		float b = ((rgb >> 0) & 0xFF) / 255.0F;
		float a = ((rgb >> 24) & 0xFF) / 255.0F;
		return new Color(r, g, b, a);
	}

	@Override
	public Color getColor(ItemStack stack) {
		return hsbColor(currentHue());
	}

	@Override
	public Color getLayerColor(ItemStack stack) {
		return hsbColor(currentHue() + 0.01F);
	}

	@Override
	public void appendHoverText(ItemStack stack, Item.TooltipContext context, TooltipDisplay display, Consumer<Component> output, TooltipFlag flag) {
		output.accept(Component.translatable("tooltip.avaritia.infinity_singularity.desc").withStyle(ChatFormatting.ITALIC).withStyle(ChatFormatting.DARK_GRAY));
	}
}
