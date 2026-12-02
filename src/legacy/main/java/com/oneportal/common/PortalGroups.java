package com.oneportal.common;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Deque;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Function;
import net.minecraft.core.BlockPos;

/**
 * Groups individual nether-portal blocks into whole portals using 6-neighbour connectivity,
 * restricted to the same horizontal axis. Two perpendicular portals that only touch at a corner
 * must not be merged into one "portal".
 */
public final class PortalGroups {
	private static final int[][] OFFSETS = {
		{1, 0, 0}, {-1, 0, 0}, {0, 1, 0}, {0, -1, 0}, {0, 0, 1}, {0, 0, -1}
	};

	private PortalGroups() {
	}

	public static List<PortalBox> group(Collection<BlockPos> blocks) {
		return group(blocks, ignored -> PortalAxis.UNKNOWN);
	}

	public static List<PortalBox> group(Collection<BlockPos> blocks, Function<BlockPos, PortalAxis> axisOf) {
		Set<BlockPos> remaining = new HashSet<>(blocks);
		List<PortalBox> result = new ArrayList<>();

		while (!remaining.isEmpty()) {
			BlockPos start = remaining.iterator().next();
			remaining.remove(start);
			PortalAxis startAxis = axisOf.apply(start);
			if (startAxis == null) {
				startAxis = PortalAxis.UNKNOWN;
			}
			int startPlane = plane(startAxis, start);
			Deque<BlockPos> queue = new ArrayDeque<>();
			queue.add(start);

			int minX = start.getX();
			int minY = start.getY();
			int minZ = start.getZ();
			int maxX = minX;
			int maxY = minY;
			int maxZ = minZ;

			while (!queue.isEmpty()) {
				BlockPos current = queue.removeFirst();
				minX = Math.min(minX, current.getX());
				minY = Math.min(minY, current.getY());
				minZ = Math.min(minZ, current.getZ());
				maxX = Math.max(maxX, current.getX());
				maxY = Math.max(maxY, current.getY());
				maxZ = Math.max(maxZ, current.getZ());

				for (int[] offset : OFFSETS) {
					BlockPos neighbour = new BlockPos(
						current.getX() + offset[0],
						current.getY() + offset[1],
						current.getZ() + offset[2]
					);
					if (!remaining.contains(neighbour)) {
						continue;
					}
					PortalAxis neighbourAxis = axisOf.apply(neighbour);
					if (neighbourAxis == null) {
						neighbourAxis = PortalAxis.UNKNOWN;
					}
					if (neighbourAxis != startAxis) {
						continue;
					}
					if (!samePlane(startAxis, startPlane, neighbour)) {
						continue;
					}
					remaining.remove(neighbour);
					queue.addLast(neighbour);
				}
			}

			result.add(new PortalBox(minX, minY, minZ, maxX, maxY, maxZ, startAxis));
		}

		return result;
	}

	/**
	 * The coordinate that is constant inside a portal plane: Z for an X-axis portal, X for a
	 * Z-axis portal. This is what keeps two same-axis portals that touch front-to-back separate.
	 */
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
