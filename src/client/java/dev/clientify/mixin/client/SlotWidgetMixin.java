package dev.clientify.mixin.client;

import dev.clientify.client.modules.ShulkerTooltipModule;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.inventory.SlotWidget;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Keeps slot tooltips out of the way while the shulker module holds one open. A frame keeps the
 * first deferred tooltip it is given, so a slot under the pinned preview would otherwise claim it
 * before the item inside the preview could. The lock is decided before the slots render — see
 * {@link AbstractContainerScreenMixin}.
 */
@Mixin(SlotWidget.class)
public abstract class SlotWidgetMixin {
	@Inject(method = "extractTooltipForNextRenderPass", at = @At("HEAD"), cancellable = true)
	private void clientify$quietUnderLock(GuiGraphicsExtractor g, CallbackInfo ci) {
		if (ShulkerTooltipModule.isLocked()) {
			ci.cancel();
		}
	}
}
