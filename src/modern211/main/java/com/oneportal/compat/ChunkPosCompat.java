package com.oneportal.compat;

import net.minecraft.world.level.ChunkPos;

public final class ChunkPosCompat {
	private ChunkPosCompat() {
	}

	public static long asLong(int chunkX, int chunkZ) {
		return ChunkPos.asLong(chunkX, chunkZ);
	}
}
