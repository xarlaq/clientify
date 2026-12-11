package dev.clientify.client.util;

import dev.clientify.client.modules.FullbrightModule;
import it.unimi.dsi.fastutil.longs.LongIterator;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import net.minecraft.client.Minecraft;
import net.minecraft.core.SectionPos;
import net.minecraft.world.level.Level;

/**
 * Chunk rebuilds put off while Fullbright's Disable Lighting is on.
 *
 * <p>Light is baked into chunk meshes, so a change of light rebuilds every section it reaches even
 * though no block there changed. With the lightmap all white none of that can be seen. The light
 * data itself is still kept up to date; only the rebuild is skipped, and each section skipped is
 * remembered so it can be rebuilt once lighting is back.
 *
 * <p>Synchronized because light mods may report changes from their own threads.
 */
public final class LightRebuilds {
	private static final LongOpenHashSet skipped = new LongOpenHashSet();
	private static Level level;

	private LightRebuilds() {
	}

	/** True when this rebuild, asked for only because of light, is not needed now. */
	public static synchronized boolean skip(Level in, int x, int y, int z) {
		if (!FullbrightModule.lightingOff()) {
			return false;
		}
		if (level != in) {
			skipped.clear();
			level = in;
		}
		skipped.add(SectionPos.asLong(x, y, z));
		return true;
	}

	/** As {@link #skip}, for a section and everything touching it. */
	public static synchronized boolean skipWithNeighbors(Level in, int x, int y, int z) {
		if (!FullbrightModule.lightingOff()) {
			return false;
		}
		for (int dx = -1; dx <= 1; dx++) {
			for (int dy = -1; dy <= 1; dy++) {
				for (int dz = -1; dz <= 1; dz++) {
					skip(in, x + dx, y + dy, z + dz);
				}
			}
		}
		return true;
	}

	public static synchronized void tick(Minecraft mc) {
		if (level == null) {
			return;
		}
		boolean sameLevel = level == mc.level;
		if (sameLevel && FullbrightModule.lightingOff()) {
			return;
		}
		if (sameLevel) {
			for (LongIterator it = skipped.iterator(); it.hasNext();) {
				long section = it.nextLong();
				mc.levelExtractor.setSectionDirty(SectionPos.x(section), SectionPos.y(section), SectionPos.z(section));
			}
		}
		skipped.clear();
		level = null; // never keep a world we have left alive
	}
}
