package net.byAqua3.avaritia.loader;

import java.nio.ByteBuffer;
import java.util.Arrays;
import java.util.Map;
import java.util.WeakHashMap;
import com.mojang.blaze3d.ProjectionType;
import com.mojang.blaze3d.buffers.GpuBufferSlice;
import com.mojang.blaze3d.systems.RenderSystem;
import net.byAqua3.avaritia.Avaritia;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.DynamicUniformStorage;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.data.AtlasIds;
import net.minecraft.resources.Identifier;

public final class AvaritiaShaders {
	private static final Identifier[] COSMIC_SPRITES = new Identifier[10];
	private static final Map<RenderType, Parameters> PARAMETERS = new WeakHashMap<>();
	private static DynamicUniformStorage<Uniform> uniforms;

	static {
		for (int index = 0; index < COSMIC_SPRITES.length; index++) {
			COSMIC_SPRITES[index] = Avaritia.id("shader/cosmic_" + index);
		}
	}

	private AvaritiaShaders() {
	}

	public record Parameters(float time, float yaw, float pitch, float scale, float opacity) {
	}

	private static final class Uniform implements DynamicUniformStorage.DynamicUniform {
		private final Parameters parameters;
		private final boolean inventory;
		private final float[] uvs;
		private final int hashCode;

		private Uniform(Parameters parameters, boolean inventory, float[] uvs) {
			this.parameters = parameters;
			this.inventory = inventory;
			this.uvs = uvs;
			int hash = parameters.hashCode();
			hash = 31 * hash + Boolean.hashCode(inventory);
			hash = 31 * hash + Arrays.hashCode(uvs);
			this.hashCode = hash;
		}

		@Override
		public void write(ByteBuffer buffer) {
			float scale = inventory ? 100.0F : parameters.scale();
			buffer.putFloat(parameters.time()).putFloat(inventory ? 0 : parameters.yaw())
					.putFloat(inventory ? 0 : parameters.pitch()).putFloat(scale);
			buffer.putFloat(parameters.opacity()).putFloat(0.0F).putFloat(0.0F).putFloat(0.0F);
			for (float value : uvs) {
				buffer.putFloat(value);
			}
		}

		@Override
		public boolean equals(Object other) {
			if (this == other) {
				return true;
			}
			return other instanceof Uniform that
					&& this.inventory == that.inventory
					&& this.parameters.equals(that.parameters)
					&& Arrays.equals(this.uvs, that.uvs);
		}

		@Override
		public int hashCode() {
			return this.hashCode;
		}
	}

	public static float time() {
		Minecraft minecraft = Minecraft.getInstance();
		return minecraft.level == null ? 0.0F : (float) (minecraft.level.getGameTime() % 1_000_000L);
	}

	static void register(RenderType type, Parameters parameters) {
		PARAMETERS.put(type, parameters);
	}

	public static Parameters parameters(RenderType type) {
		return PARAMETERS.get(type);
	}

	public static GpuBufferSlice upload(Parameters parameters) {
		if (parameters == null) return null;
		if (uniforms == null) {
			uniforms = new DynamicUniformStorage<>("Avaritia cosmic parameters", 192, 256);
		}
		TextureAtlas atlas = Minecraft.getInstance().getAtlasManager().getAtlasOrThrow(AtlasIds.BLOCKS);
		float[] uvs = new float[40];
		for (int index = 0; index < COSMIC_SPRITES.length; index++) {
			TextureAtlasSprite sprite = atlas.getSprite(COSMIC_SPRITES[index]);
			uvs[index * 4] = sprite.getU0();
			uvs[index * 4 + 1] = sprite.getV0();
			uvs[index * 4 + 2] = sprite.getU1();
			uvs[index * 4 + 3] = sprite.getV1();
		}
		boolean inventory = RenderSystem.getProjectionType() == ProjectionType.ORTHOGRAPHIC;
		return uniforms.writeUniform(new Uniform(parameters, inventory, uvs));
	}

	public static void endFrame() {
		AvaritiaRenderTypes.endFrame();
		if (uniforms != null) {
			uniforms.endFrame();
		}
	}

	public static void close() {
		if (uniforms != null) {
			uniforms.close();
			uniforms = null;
		}
		PARAMETERS.clear();
		AvaritiaRenderTypes.close();
	}
}
