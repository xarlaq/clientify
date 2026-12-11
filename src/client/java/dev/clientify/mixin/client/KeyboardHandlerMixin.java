package dev.clientify.mixin.client;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import dev.clientify.client.modules.HitboxModule;
import net.minecraft.client.KeyboardHandler;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Slice;

/**
 * Keeps F3+B working for the Hitbox module when the server has turned on reduced debug info.
 *
 * <p>Our boxes stay up there (see {@link HitboxModule}), so the key that puts them away has to as
 * well. With the module off this is vanilla's rule untouched, and vanilla's own boxes stay hidden
 * either way: the game drops them from its list regardless of what the key says.
 */
@Mixin(KeyboardHandler.class)
public abstract class KeyboardHandlerMixin {
	@ModifyExpressionValue(
			method = "handleDebugKeys",
			slice = @Slice(from = @At(value = "FIELD", opcode = Opcodes.GETFIELD,
					target = "Lnet/minecraft/client/Options;keyDebugShowHitboxes:Lnet/minecraft/client/KeyMapping;")),
			at = @At(value = "INVOKE", target = "Lnet/minecraft/client/player/LocalPlayer;isReducedDebugInfo()Z", ordinal = 0)
	)
	private boolean clientify$hitboxKeyUnderReducedInfo(boolean reduced) {
		return reduced && !HitboxModule.replacesVanilla();
	}
}
