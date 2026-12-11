package dev.clientify.mixin.client;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import dev.clientify.client.modules.FullbrightModule;
import dev.clientify.client.util.LightmapRefresh;
import net.minecraft.client.renderer.LightmapRenderStateExtractor;
import net.minecraft.client.renderer.state.LightmapRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Slice;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Fullbright: substitutes the gamma the lightmap is built from. Values far above 1 wash it out to
 * full brightness (OptiFine's "gamma 15"); 26.x only floors the result at zero, so that still holds.
 *
 * <p>On 1.21.11 this sat on LightTexture.updateLightTexture and picked the gamma read by position -
 * the third option read in the method. 26.x moved the work to LightmapRenderStateExtractor and
 * REORDERED those reads: gamma is second and darkness effect scale third. Keeping the old ordinal
 * would have compiled cleanly and turned the darkness pulse up fifteenfold instead. So the read is
 * found by what precedes it - the first get() after the gamma() call - which no reordering moves.
 */
@Mixin(LightmapRenderStateExtractor.class)
public abstract class LightmapExtractorMixin {
	@Shadow
	private boolean needsUpdate;

	/** The lightmap texture currently holds Disable Lighting's all-white one. */
	@Unique
	private boolean clientify$white;

	/**
	 * Disable Lighting draws one all-white lightmap and then leaves it alone; otherwise makes sure
	 * a redraw our modules need is not skipped (see {@link LightmapRefresh}).
	 *
	 * <p>White comes out of full ambient light with nothing taken away from it, so the vanilla
	 * shader does the drawing and this stays clear of the graphics backend.
	 */
	@Inject(method = "extract", at = @At("HEAD"), cancellable = true)
	private void clientify$ownLightmap(LightmapRenderState state, float partialTicks, CallbackInfo ci) {
		if (FullbrightModule.lightingOff()) {
			state.needsUpdate = !clientify$white;
			if (!clientify$white) {
				state.ambientColor = LightmapRenderStateExtractor.WHITE;
				state.nightVisionEffectIntensity = 0f;
				state.darknessEffectScale = 0f;
				state.bossOverlayWorldDarkening = 0f;
				state.brightness = 0f;
				clientify$white = true;
			}
			ci.cancel();
		} else if (LightmapRefresh.take() || clientify$white) {
			clientify$white = false;
			this.needsUpdate = true;
		}
	}

	@ModifyExpressionValue(
			method = "extract",
			slice = @Slice(from = @At(value = "INVOKE",
					target = "Lnet/minecraft/client/Options;gamma()Lnet/minecraft/client/OptionInstance;")),
			at = @At(value = "INVOKE", target = "Lnet/minecraft/client/OptionInstance;get()Ljava/lang/Object;",
					ordinal = 0)
	)
	private Object clientify$fullbrightGamma(Object original) {
		Double override = FullbrightModule.gammaOverride();
		return override != null ? override : original;
	}
}
