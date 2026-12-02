package com.oneportal.common;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Deque;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.core.BlockPos;

/** Groups individual nether-portal blocks into whole portals using 6-neighbour connectivity. */
public final class PortalGroups {
	private static final int[][] OFFSETS = {
		{1, 0, 0}, {-1, 0, 0}, {0, 1, 0}, {0, -1, 0}, {0, 0, 1}, {0, 0, -1}
	};

	private PortalGroups() {
	}

	public static List<PortalBox> group(Collection<BlockPos> blocks) {
		Set<BlockPos> remaining = new HashSet<>(blocks);
		List<PortalBox> result = new ArrayList<>();

		while (!remaining.isEmpty()) {
			BlockPos start = remaining.iterator().next();
			remaining.remove(start);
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
					if (remaining.remove(neighbour)) {
						queue.addLast(neighbour);
					}
				}
			}

			result.add(new PortalBox(minX, minY, minZ, maxX, maxY, maxZ));
		}

		return result;
	}
}
