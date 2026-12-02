package com.oneportal.common;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.chunk.LevelChunk;

/**
 * Height and section method names moved between 1.21.7 and 1.21.8. The legacy track covers both
 * sides of that change, so resolve the method reflectively once per call. The mod only needs these
 * values a few times per scan, and reflection keeps one source tree for 1.21 through 1.21.8.
 */
public final class WorldHeightCompat {
	private WorldHeightCompat() {
	}

	public static int minSection(LevelChunk chunk) {
		return invoke(chunk, "getMinSectionY", "getMinSection");
	}

	public static int maxSection(LevelChunk chunk) {
		return invoke(chunk, "getMaxSectionY", "getMaxSection");
	}

	public static int minY(ServerLevel level) {
		return invoke(level, "getMinY", "getMinBuildHeight");
	}

	public static int maxYExclusive(ServerLevel level) {
		return invoke(level, "getMaxY", "getMaxBuildHeight");
	}

	private static int invoke(Object target, String... names) {
		for (String name : names) {
			try {
				return ((Number) target.getClass().getMethod(name).invoke(target)).intValue();
			} catch (NoSuchMethodException ignored) {
				// try the next name
			} catch (ReflectiveOperationException e) {
				throw new IllegalStateException("Cannot call " + name + " on " + target.getClass().getName(), e);
			}
		}
		throw new IllegalStateException("No height method found on " + target.getClass().getName());
	}
}
