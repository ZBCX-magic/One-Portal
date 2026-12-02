package com.oneportal.common;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.SectionPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;

/**
 * Finds nether portals inside a selection using only chunks that are already loaded. Unloaded
 * chunks are counted and reported instead of being requested.
 */
public final class PortalScanner {
	private static final int MAX_PORTAL_BLOCKS = 100_000;

	private PortalScanner() {
	}

	public record Result(List<PortalBox> portals, int portalBlocks, int skippedChunks, boolean truncated) {
	}

	public static Result scan(Level level, PortalBox box) {
		Set<BlockPos> seeds = new HashSet<>();
		Map<BlockPos, PortalAxis> axes = new HashMap<>();
		int skippedChunks = 0;

		int minChunkX = SectionPos.blockToSectionCoord(box.minX());
		int maxChunkX = SectionPos.blockToSectionCoord(box.maxX());
		int minChunkZ = SectionPos.blockToSectionCoord(box.minZ());
		int maxChunkZ = SectionPos.blockToSectionCoord(box.maxZ());

		for (int chunkX = minChunkX; chunkX <= maxChunkX; chunkX++) {
			for (int chunkZ = minChunkZ; chunkZ <= maxChunkZ; chunkZ++) {
				if (!level.getChunkSource().hasChunk(chunkX, chunkZ)) {
					skippedChunks++;
					continue;
				}

				LevelChunk chunk = level.getChunk(chunkX, chunkZ);
				int minSectionY = Math.max(WorldHeightCompat.minSection(chunk), SectionPos.blockToSectionCoord(box.minY()));
				int maxSectionY = Math.min(WorldHeightCompat.maxSection(chunk) - 1, SectionPos.blockToSectionCoord(box.maxY()));
				int minX = Math.max(box.minX(), chunkX << 4);
				int maxX = Math.min(box.maxX(), (chunkX << 4) + 15);
				int minZ = Math.max(box.minZ(), chunkZ << 4);
				int maxZ = Math.min(box.maxZ(), (chunkZ << 4) + 15);

				for (int sectionY = minSectionY; sectionY <= maxSectionY; sectionY++) {
					LevelChunkSection section = chunk.getSection(chunk.getSectionIndexFromSectionY(sectionY));
					if (!section.maybeHas(state -> state.is(Blocks.NETHER_PORTAL))) {
						continue;
					}

					int minY = Math.max(box.minY(), sectionY << 4);
					int maxY = Math.min(box.maxY(), (sectionY << 4) + 15);

					for (int y = minY; y <= maxY; y++) {
						for (int x = minX; x <= maxX; x++) {
							for (int z = minZ; z <= maxZ; z++) {
								BlockState state = section.getBlockState(x & 15, y & 15, z & 15);
								if (state.is(Blocks.NETHER_PORTAL)) {
									BlockPos pos = new BlockPos(x, y, z);
									seeds.add(pos);
									axes.put(pos, axisOf(state));
								}
							}
						}
					}
				}
			}
		}

		if (seeds.isEmpty()) {
			return new Result(List.of(), 0, skippedChunks, false);
		}

		// A selection can cut a portal. Walk the connected portal blocks so the reported box (and
		// therefore its centre) always describes the whole portal.
		Set<BlockPos> allBlocks = new HashSet<>(seeds);
		Deque<BlockPos> queue = new ArrayDeque<>(seeds);
		boolean truncated = false;

		while (!queue.isEmpty()) {
			BlockPos current = queue.removeFirst();
			PortalAxis currentAxis = axes.getOrDefault(current, PortalAxis.UNKNOWN);
			int currentPlane = plane(currentAxis, current);
			for (Direction direction : Direction.values()) {
				BlockPos neighbour = current.relative(direction);
				if (allBlocks.contains(neighbour)) {
					continue;
				}
				if (!level.isLoaded(neighbour)) {
					truncated = true;
					continue;
				}
				BlockState neighbourState = level.getBlockState(neighbour);
				if (neighbourState.is(Blocks.NETHER_PORTAL)) {
					PortalAxis neighbourAxis = axisOf(neighbourState);
					if (neighbourAxis != currentAxis) {
						continue;
					}
					if (!samePlane(currentAxis, currentPlane, neighbour)) {
						continue;
					}
					if (allBlocks.size() >= MAX_PORTAL_BLOCKS) {
						truncated = true;
						continue;
					}
					allBlocks.add(neighbour);
					axes.put(neighbour, neighbourAxis);
					queue.addLast(neighbour);
				}
			}
		}

		List<PortalBox> portals = new ArrayList<>(PortalGroups.group(allBlocks, axes::get));
		portals.sort(Comparator.comparingInt(PortalBox::minX).thenComparingInt(PortalBox::minY).thenComparingInt(PortalBox::minZ));
		return new Result(List.copyOf(portals), allBlocks.size(), skippedChunks, truncated);
	}

	private static PortalAxis axisOf(BlockState state) {
		return switch (state.getValue(BlockStateProperties.HORIZONTAL_AXIS)) {
			case X -> PortalAxis.X;
			case Z -> PortalAxis.Z;
			default -> PortalAxis.UNKNOWN;
		};
	}

	private static int plane(PortalAxis axis, BlockPos pos) {
		return switch (axis) {
			case X -> pos.getZ();
			case Z -> pos.getX();
			case UNKNOWN -> 0;
		};
	}

	private static boolean samePlane(PortalAxis axis, int plane, BlockPos pos) {
		return switch (axis) {
			case X -> pos.getZ() == plane;
			case Z -> pos.getX() == plane;
			case UNKNOWN -> true;
		};
	}
}
