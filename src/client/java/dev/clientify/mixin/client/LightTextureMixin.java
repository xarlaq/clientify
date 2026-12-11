package dev.clientify.mixin.client;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import dev.clientify.client.modules.FullbrightModule;
import dev.clientify.client.util.LightmapRefresh;
import net.minecraft.client.renderer.LightTexture;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LightTexture.class)
public abstract class LightTextureMixin {
	@Shadow
	private boolean updateLightTexture;

	/** The lightmap texture currently holds Disable Lighting's all-white one. */
	@Unique
	private boolean clientify$white;

	/**
	 * Disable Lighting draws one all-white lightmap and then leaves it alone; otherwise makes sure
	 * a redraw our modules need is not skipped (see {@link LightmapRefresh}).
	 */
	@Inject(method = "updateLightTexture", at = @At("HEAD"), cancellable = true)
	private void clientify$ownLightmap(float partialTicks, CallbackInfo ci) {
		if (FullbrightModule.lightingOff()) {
			if (clientify$white) {
				ci.cancel();
				return;
			}
			clientify$white = true;
			this.updateLightTexture = true;
		} else if (LightmapRefresh.take() || clientify$white) {
			clientify$white = false;
			this.updateLightTexture = true;
		}
	}

	/**
	 * Disable Lighting's white: with full ambient light the vanilla shader starts every light level
	 * at the top and skips its darkening steps, so it does the drawing and this stays clear of the
	 * graphics backend.
	 */
	@ModifyExpressionValue(
			method = "updateLightTexture",
			at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/dimension/DimensionType;ambientLight()F")
	)
	private float clientify$fullAmbient(float original) {
		return FullbrightModule.lightingOff() ? 1f : original;
	}

	/**
	 * updateLightTexture reads three OptionInstance values in bytecode order:
	 * hideLightningFlash (0), darknessEffectScale (1), gamma (2). We substitute the gamma
	 * read — values far above 1 wash the lightmap to fullbright (OptiFine "gamma 15").
	 */
	@ModifyExpressionValue(
			method = "updateLightTexture",
			at = @At(value = "INVOKE", target = "Lnet/minecraft/client/OptionInstance;get()Ljava/lang/Object;", ordinal = 2)
	)
	private Object clientify$fullbrightGamma(Object original) {
		Double override = FullbrightModule.gammaOverride();
		return override != null ? override : original;
	}
}
