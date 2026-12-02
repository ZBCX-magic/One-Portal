package com.oneportal.common;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.chunk.LevelChunk;

/** 1.21–1.21.7 height/section names. Direct calls so Loom remaps them at build time. */
public final class WorldHeightCompat {
	private WorldHeightCompat() {
	}

	public static int minSection(LevelChunk chunk) {
		return chunk.getMinSection();
	}

	public static int maxSection(LevelChunk chunk) {
		return chunk.getMaxSection();
	}

	public static int minY(ServerLevel level) {
		return level.getMinBuildHeight();
	}

	public static int maxYExclusive(ServerLevel level) {
		return level.getMaxBuildHeight();
	}
}
