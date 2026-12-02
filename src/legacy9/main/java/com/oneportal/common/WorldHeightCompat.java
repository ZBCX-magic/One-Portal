package com.oneportal.common;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.chunk.LevelChunk;

/** 1.21.8+ height/section names. Direct calls so Loom remaps them at build time. */
public final class WorldHeightCompat {
	private WorldHeightCompat() {
	}

	public static int minSection(LevelChunk chunk) {
		return chunk.getMinSectionY();
	}

	public static int maxSection(LevelChunk chunk) {
		return chunk.getMaxSectionY();
	}

	public static int minY(ServerLevel level) {
		return level.getMinY();
	}

	public static int maxYExclusive(ServerLevel level) {
		return level.getMaxY();
	}
}
