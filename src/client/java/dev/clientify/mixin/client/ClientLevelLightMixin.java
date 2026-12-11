package dev.clientify.mixin.client;

import dev.clientify.client.util.LightRebuilds;
import net.minecraft.client.multiplayer.ClientLevel;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Disable Lighting: the rebuild asked for when the server sends new light. Light packets are this
 * method's only caller - block changes go through setBlocksDirty and setSectionRangeDirty.
 */
@Mixin(ClientLevel.class)
public abstract class ClientLevelLightMixin {
	@Inject(method = "setSectionDirtyWithNeighbors", at = @At("HEAD"), cancellable = true)
	private void clientify$skipLightRebuild(int x, int y, int z, CallbackInfo ci) {
		if (LightRebuilds.skipWithNeighbors((ClientLevel) (Object) this, x, y, z)) {
			ci.cancel();
		}
	}
}
