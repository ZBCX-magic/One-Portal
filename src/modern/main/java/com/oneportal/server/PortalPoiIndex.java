package com.oneportal.server;

import com.oneportal.common.PortalBox;
import com.oneportal.compat.ChunkPosCompat;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.ai.village.poi.PoiManager;
import net.minecraft.world.entity.ai.village.poi.PoiTypes;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

/**
 * Read-only view of the portal points of interest of a server level.
 *
 * <p>Deliberately does <strong>not</strong> call {@code PoiManager.ensureLoadedAndValid}. Vanilla's
 * {@code PortalForcer} does that before a real teleport, which asks the chunk source for chunks at
 * {@code ChunkStatus.EMPTY}. This class only reads the POI records that are already in memory or on
 * disk, so using it never loads, generates or ticks a chunk. Block states are only inspected for
 * chunks that are already loaded.
 */
public final class PortalPoiIndex {
	private final ServerLevel level;
	private final PoiManager poiManager;
	private final Map<Long, List<BlockPos>> byChunk = new HashMap<>();

	public PortalPoiIndex(ServerLevel level) {
		this.level = level;
		this.poiManager = level.getPoiManager();
	}

	public List<BlockPos> inBox(PortalBox box) {
		List<BlockPos> result = new ArrayList<>();
		int minChunkX = SectionPos.blockToSectionCoord(box.minX());
		int maxChunkX = SectionPos.blockToSectionCoord(box.maxX());
		int minChunkZ = SectionPos.blockToSectionCoord(box.minZ());
		int maxChunkZ = SectionPos.blockToSectionCoord(box.maxZ());

		for (int chunkX = minChunkX; chunkX <= maxChunkX; chunkX++) {
			for (int chunkZ = minChunkZ; chunkZ <= maxChunkZ; chunkZ++) {
				for (BlockPos pos : this.inChunk(chunkX, chunkZ)) {
					if (box.contains(pos.getX(), pos.getY(), pos.getZ()) && this.isStillPortal(pos)) {
						result.add(pos);
					}
				}
			}
		}

		return result;
	}

	/**
	 * The exact chunk/square walk used by {@code PoiManager.getInSquare} and by
	 * {@code PortalForcer.findClosestPortalPosition}: chunk radius {@code floor(radius / 16) + 1}
	 * and then a square filter in X/Z. Y is intentionally not filtered.
	 */
	public List<BlockPos> inSquare(int x, int z, int radius) {
		List<BlockPos> result = new ArrayList<>();
		int chunkRadius = Math.floorDiv(radius, 16) + 1;
		int centerChunkX = SectionPos.blockToSectionCoord(x);
		int centerChunkZ = SectionPos.blockToSectionCoord(z);

		for (int chunkX = centerChunkX - chunkRadius; chunkX <= centerChunkX + chunkRadius; chunkX++) {
			for (int chunkZ = centerChunkZ - chunkRadius; chunkZ <= centerChunkZ + chunkRadius; chunkZ++) {
				for (BlockPos pos : this.inChunk(chunkX, chunkZ)) {
					if (Math.abs(pos.getX() - x) <= radius
						&& Math.abs(pos.getZ() - z) <= radius
						&& this.isStillPortal(pos)) {
						result.add(pos);
					}
				}
			}
		}

		return result;
	}

	private List<BlockPos> inChunk(int chunkX, int chunkZ) {
		long key = ChunkPosCompat.asLong(chunkX, chunkZ);
		return this.byChunk.computeIfAbsent(key, ignored -> {
			List<BlockPos> positions = new ArrayList<>();
			this.poiManager
				.getInChunk(holder -> holder.is(PoiTypes.NETHER_PORTAL), new ChunkPos(chunkX, chunkZ), PoiManager.Occupancy.ANY)
				.map(record -> record.getPos())
				.forEach(positions::add);
			return positions;
		});
	}

	/**
	 * POI records can in theory be stale. For loaded chunks we can verify the block without
	 * loading anything; for unloaded chunks the stored POI is all we have (and all we want to
	 * touch).
	 */
	private boolean isStillPortal(BlockPos pos) {
		if (!this.level.isLoaded(pos)) {
			return true;
		}
		return this.level.getBlockState(pos).hasProperty(BlockStateProperties.HORIZONTAL_AXIS);
	}
}
