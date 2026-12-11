package dev.clientify.mixin.client;

import dev.clientify.client.util.LightRebuilds;
import net.minecraft.client.multiplayer.ClientChunkCache;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.SectionPos;
import net.minecraft.world.level.LightLayer;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Disable Lighting: the light engine reporting a change, whose only effect here is a rebuild. */
@Mixin(ClientChunkCache.class)
public abstract class ClientChunkCacheMixin {
	@Shadow
	@Final
	private ClientLevel level;

	@Inject(method = "onLightUpdate", at = @At("HEAD"), cancellable = true)
	private void clientify$skipLightRebuild(LightLayer layer, SectionPos pos, CallbackInfo ci) {
		if (LightRebuilds.skip(this.level, pos.x(), pos.y(), pos.z())) {
			ci.cancel();
		}
	}
}
