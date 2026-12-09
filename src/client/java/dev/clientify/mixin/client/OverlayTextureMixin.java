package dev.clientify.mixin.client;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.textures.GpuTexture;
import dev.clientify.client.util.HurtColorAccess;
import net.minecraft.client.renderer.texture.OverlayTexture;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Lets HitColorModule recolor the hurt-flash rows of the entity overlay texture.
 *
 * <p>26.4 writes the overlay once and immediately closes its own handle on the texture, leaving
 * only the view to keep it alive — and a closed texture refuses writes. So that handle is kept
 * open, closed after the view instead, and the top eight rows (the hurt tint) are rewritten in
 * place; the white-flash rows below are never touched.
 */
@Mixin(OverlayTexture.class)
public abstract class OverlayTextureMixin implements HurtColorAccess {
	@Unique
	private GpuTexture clientify$texture;

	@WrapOperation(method = "<init>",
			at = @At(value = "INVOKE", target = "Lcom/mojang/renderpearl/api/textures/GpuTexture;close()V"))
	private void clientify$keepTexture(GpuTexture texture, Operation<Void> original) {
		clientify$texture = texture;
	}

	@Inject(method = "close", at = @At("TAIL"))
	private void clientify$closeTexture(CallbackInfo ci) {
		if (clientify$texture != null) {
			clientify$texture.close();
			clientify$texture = null;
		}
	}

	@Override
	public void clientify$setHurtColor(int argb) {
		if (clientify$texture == null || clientify$texture.isClosed()) {
			return;
		}
		try (NativeImage rows = new NativeImage(16, 8, false)) {
			for (int y = 0; y < 8; y++) {
				for (int x = 0; x < 16; x++) {
					rows.setPixel(x, y, argb);
				}
			}
			rows.writeToGpuTexture(RenderSystem.getDevice().createCommandEncoder(), clientify$texture, 0, 0, 0, 0);
		}
	}
}
