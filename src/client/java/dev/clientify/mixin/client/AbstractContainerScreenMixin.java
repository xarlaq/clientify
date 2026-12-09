package dev.clientify.mixin.client;

import dev.clientify.client.modules.ShulkerTooltipModule;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.inventory.SlotWidget;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Lets the shulker module hold a tooltip open. Vanilla draws the tooltip of whatever the pointer
 * is on, so moving onto the preview to inspect an item is what dismisses it; while the lock key is
 * down the module draws the pinned one instead and the slots stand aside.
 *
 * <p>26.4 dropped the screen's single tooltip call: each slot is a widget that sets its own
 * tooltip while the slots render ({@link SlotWidgetMixin} silences them under a lock). So the
 * lock is decided before the slots, and the pinned tooltip drawn after the carried item — where
 * 26.3's tooltip call sat. Both hooks are methods the recipe-book screens share too, since those
 * replace {@code extractRenderState} without calling the base one.
 */
@Mixin(AbstractContainerScreen.class)
public abstract class AbstractContainerScreenMixin {
	@Shadow
	protected abstract @Nullable SlotWidget getHoveredSlot();

	@Inject(method = "extractContents", at = @At("HEAD"))
	private void clientify$decideLock(GuiGraphicsExtractor g, CallbackInfo ci) {
		ShulkerTooltipModule.updateLock(clientify$hovered(), g.mouseX(), g.mouseY());
	}

	@Inject(method = "extractCarriedItem", at = @At("TAIL"))
	private void clientify$drawLock(GuiGraphicsExtractor g, CallbackInfo ci) {
		ShulkerTooltipModule.renderLocked(g, Minecraft.getInstance().font, clientify$hovered(), g.mouseX(), g.mouseY());
	}

	@Unique
	private ItemStack clientify$hovered() {
		SlotWidget slot = getHoveredSlot();
		return slot != null ? slot.slot().getItem() : ItemStack.EMPTY;
	}
}
