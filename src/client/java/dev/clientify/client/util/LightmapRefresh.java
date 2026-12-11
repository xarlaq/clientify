package dev.clientify.client.util;

import dev.clientify.client.modules.FullbrightModule;
import dev.clientify.client.modules.TimeModule;

/**
 * Keeps the lightmap up to date while Fullbright or Time Changer decides what is in it.
 *
 * <p>Vanilla redraws it every tick. Optimisation mods skip that until something they watch has
 * changed - BadOptimizations compares the sky, the brightness OPTION and a few effects - and
 * neither module shows up there: Fullbright substitutes the value after the option is read, and a
 * sky held still by Time Changer gives no other reason to redraw, so a toggle could wait forever.
 * While either module is on, and for a moment after, vanilla's once a tick is put back.
 */
public final class LightmapRefresh {
	/** Long enough after switching off for the real time of day to reach the light again. */
	private static final int HOLD_TICKS = 5;

	private static int hold;
	private static boolean due;

	private LightmapRefresh() {
	}

	public static void tick() {
		if (FullbrightModule.gammaOverride() != null || TimeModule.timeOverride() != null) {
			hold = HOLD_TICKS;
		} else if (hold > 0) {
			hold--;
		}
		due = hold > 0;
	}

	/** True once per tick while a redraw is owed, so the frames between ticks stay free. */
	public static boolean take() {
		boolean owed = due;
		due = false;
		return owed;
	}
}
