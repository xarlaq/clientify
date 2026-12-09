package dev.clientify.client.util;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.textures.FilterMode;
import com.mojang.renderpearl.api.textures.GpuSampler;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.ExternalTextureProvider;
import net.minecraft.client.renderer.texture.TextureResources;
import net.minecraft.resources.Identifier;

/**
 * A texture Clientify paints itself, registered under an id so the GUI can blit it by name.
 *
 * <p>26.4 replaced {@code DynamicTexture} with texture providers that hand the manager a handle.
 * The owner now keeps the pixels and the GPU texture, and frees them: the manager no longer does,
 * not even when an id is registered again, so this closes whatever it replaces — otherwise every
 * rebuilt atlas and every resized drawing would leak the one before it.
 */
public final class RuntimeTexture {
	private static final Map<Identifier, RuntimeTexture> LIVE = new HashMap<>();

	private final NativeImage pixels;
	private final TextureResources resources;

	private RuntimeTexture(NativeImage pixels, TextureResources resources) {
		this.pixels = pixels;
		this.resources = resources;
	}

	/** Repeating, nearest-neighbour sampling — what {@code DynamicTexture} used. */
	public static RuntimeTexture register(Identifier id, String label, NativeImage pixels) {
		return register(id, label, pixels, false);
	}

	/**
	 * Uploads {@code pixels} and registers them under {@code id}, taking ownership of the image.
	 * {@code linear} gives clamp-to-edge LINEAR sampling, for masks and glyphs drawn scaled.
	 */
	public static RuntimeTexture register(Identifier id, String label, NativeImage pixels, boolean linear) {
		var samplers = RenderSystem.getSamplerCache();
		GpuSampler sampler = linear ? samplers.getClampToEdge(FilterMode.LINEAR) : samplers.getRepeat(FilterMode.NEAREST);
		TextureResources resources = TextureResources.from2dImage(() -> label, pixels, sampler);
		RuntimeTexture texture = new RuntimeTexture(pixels, resources);
		Minecraft.getInstance().getTextureManager().registerProvider(id, new ExternalTextureProvider(resources));
		// Only now, with nothing left pointing at it, can the one it replaced go.
		RuntimeTexture replaced = LIVE.put(id, texture);
		if (replaced != null) {
			replaced.free();
		}
		return texture;
	}

	/** The CPU copy; edit it, then {@link #upload()}. */
	public NativeImage pixels() {
		return pixels;
	}

	/** Sends the CPU copy to the GPU texture. */
	public void upload() {
		pixels.writeToGpuTexture(RenderSystem.getDevice().createCommandEncoder(), resources.texture());
	}

	private void free() {
		resources.close();
		pixels.close();
	}
}
