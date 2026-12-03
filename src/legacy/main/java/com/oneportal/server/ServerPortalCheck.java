package com.oneportal.server;

import com.oneportal.common.PortalAxis;
import com.oneportal.common.PortalBox;
import com.oneportal.common.WorldHeightCompat;
import com.oneportal.common.PortalGroups;
import com.oneportal.common.PortalMath;
import com.oneportal.net.CheckResponsePayload;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.border.WorldBorder;
import net.minecraft.world.level.dimension.DimensionType;

/** Server-side implementation of the "do all of these portals share one destination?" check. */
public final class ServerPortalCheck {
	/** Selections larger than this are rejected instead of turning into a long stall. */
	private static final int MAX_HORIZONTAL_SPAN = 512;
	private static final int MAX_VERTICAL_SPAN = 384;
	private static final int MAX_COORDINATE = 30_000_000;
	/** Payload safety limit; the client is told when the list was cut. */
	private static final int MAX_ENTRIES = 4096;
	/**
	 * The mod supports portals much larger than vanilla's 21-block limit. Grouping must include the
	 * whole portal, otherwise a 33x33 (or 257x257) target is cut into a smaller box and different
	 * samples appear to resolve to different destinations.
	 */
	private static final int PORTAL_MARGIN = MAX_HORIZONTAL_SPAN;

	private ServerPortalCheck() {
	}

	public static CheckResponsePayload check(ServerLevel source, PortalBox requested) {
		ResourceKey<Level> sourceKey = source.dimension();
		if (!sourceKey.equals(Level.OVERWORLD) && !sourceKey.equals(Level.NETHER)) {
			return CheckResponsePayload.status(CheckResponsePayload.STATUS_WRONG_DIMENSION);
		}
		if (requested.minX() < -MAX_COORDINATE || requested.maxX() > MAX_COORDINATE
			|| requested.minZ() < -MAX_COORDINATE || requested.maxZ() > MAX_COORDINATE
			|| requested.minY() < -10_000 || requested.maxY() > 10_000) {
			return CheckResponsePayload.status(CheckResponsePayload.STATUS_TOO_LARGE);
		}
		long spanX = (long) requested.maxX() - requested.minX() + 1L;
		long spanY = (long) requested.maxY() - requested.minY() + 1L;
		long spanZ = (long) requested.maxZ() - requested.minZ() + 1L;
		if (spanX > MAX_HORIZONTAL_SPAN || spanZ > MAX_HORIZONTAL_SPAN || spanY > MAX_VERTICAL_SPAN) {
			return CheckResponsePayload.status(CheckResponsePayload.STATUS_TOO_LARGE);
		}

		int minBuildY = WorldHeightCompat.minY(source);
		int maxBuildY = WorldHeightCompat.maxYExclusive(source) - 1;
		PortalBox box;
		try {
			box = requested.clampY(minBuildY, maxBuildY);
		} catch (IllegalArgumentException exception) {
			return CheckResponsePayload.status(CheckResponsePayload.STATUS_NO_PORTALS);
		}

		ResourceKey<Level> destinationKey = sourceKey.equals(Level.NETHER) ? Level.OVERWORLD : Level.NETHER;
		ServerLevel destination = source.getServer().getLevel(destinationKey);
		if (destination == null) {
			return CheckResponsePayload.status(CheckResponsePayload.STATUS_NO_TARGET_LEVEL);
		}

		PortalPoiIndex sourceIndex = new PortalPoiIndex(source);
		PortalBox scanBox;
		try {
			scanBox = box.expand(PORTAL_MARGIN).clampY(minBuildY, maxBuildY);
		} catch (IllegalArgumentException exception) {
			scanBox = box;
		}

		List<BlockPos> sourcePositions = sourceIndex.inBox(scanBox);
		Map<BlockPos, PortalAxis> sourceAxes = axes(source, sourcePositions);
		List<PortalBox> sourcePortals = PortalGroups.group(sourcePositions, sourceAxes::get).stream()
			.filter(portal -> portal.intersects(box))
			.sorted(Comparator.comparingInt(PortalBox::minX).thenComparingInt(PortalBox::minY).thenComparingInt(PortalBox::minZ))
			.toList();

		if (sourcePortals.isEmpty()) {
			return CheckResponsePayload.status(CheckResponsePayload.STATUS_NO_PORTALS);
		}

		DimensionType destinationType = destination.dimensionType();
		boolean destinationIsNether = destinationKey.equals(Level.NETHER);
		int radius = destinationIsNether ? 16 : 128;
		double scale = source.dimensionType().coordinateScale() / destinationType.coordinateScale();
		WorldBorder border = destination.getWorldBorder();
		PortalPoiIndex destinationIndex = new PortalPoiIndex(destination);
		Map<Long, PortalBox> groupCache = new HashMap<>();

		Set<PortalBox> allTargets = new LinkedHashSet<>();
		List<CheckResponsePayload.Entry> entries = new ArrayList<>();
		boolean truncated = sourcePortals.size() > MAX_ENTRIES;
		int limit = Math.min(sourcePortals.size(), MAX_ENTRIES);

		for (int i = 0; i < limit; i++) {
			PortalBox portal = sourcePortals.get(i);
			Set<PortalBox> targets = new LinkedHashSet<>();
			boolean missing = false;

			for (BlockPos sample : samples(portal, scale)) {
				BlockPos nearest = nearest(destinationIndex, sample, radius, border);
				if (nearest == null) {
					missing = true;
				} else {
					targets.add(groupAt(destination, destinationIndex, nearest, groupCache));
				}
			}

			boolean ambiguous = targets.size() > 1 || (missing && !targets.isEmpty());
			allTargets.addAll(targets);
			PortalBox shown = targets.isEmpty() ? null : targets.iterator().next();
			entries.add(new CheckResponsePayload.Entry(
				portal.minX(), portal.minY(), portal.minZ(),
				shown != null,
				shown != null ? shown.minX() : 0,
				shown != null ? shown.minY() : 0,
				shown != null ? shown.minZ() : 0,
				ambiguous
			));
		}

		PortalBox keep = null;
		if (!truncated) {
			int destinationMinY = destinationType.minY();
			int destinationMaxY = destinationType.minY() + destinationType.height() - 1;
			keep = findKeepTarget(
				sourcePortals, allTargets, scale, radius,
				destinationIsNether, destinationMinY, destinationMaxY
			);
		}

		List<CheckResponsePayload.Box> extraTargets = new ArrayList<>();
		for (PortalBox target : allTargets) {
			// With no valid keep target, the keep line is hidden but every target portal is still
			// listed as needing removal. Do not hide the actionable removal line.
			if (keep == null || !target.equals(keep)) {
				extraTargets.add(CheckResponsePayload.Box.of(target));
			}
		}

		int sourceBlockCount = sourceIndex.inBox(box).size();

		return new CheckResponsePayload(
			CheckResponsePayload.STATUS_OK,
			sourcePortals.size(),
			sourceBlockCount,
			allTargets.size(),
			truncated,
			List.copyOf(entries),
			List.copyOf(extraTargets),
			keep == null ? null : CheckResponsePayload.Box.of(keep)
		);
	}

	/**
	 * Sample a grid over the whole opening of the source portal. Every block of the portal is a
	 * possible entry point, so using only the four corners is not enough for large portals: the
	 * grid adapts to the scaled footprint (up to 17 x 17 points) and uses the bottom, bottom + 1
	 * and top Y levels. The samples are already the integer search centres vanilla would get from
	 * the entity position.
	 */
	private static List<BlockPos> samples(PortalBox portal, double scale) {
		int entryMinX = floor((portal.minX() + 0.5) * scale);
		int entryMaxX = floor((portal.maxX() + 0.5) * scale);
		int entryMinZ = floor((portal.minZ() + 0.5) * scale);
		int entryMaxZ = floor((portal.maxZ() + 0.5) * scale);

		int stepsX = Math.min(16, Math.max(1, entryMaxX - entryMinX));
		int stepsZ = Math.min(16, Math.max(1, entryMaxZ - entryMinZ));
		int[] ys = {portal.minY(), portal.minY() + 1, portal.maxY()};
		Set<BlockPos> samples = new LinkedHashSet<>();

		for (int ix = 0; ix <= stepsX; ix++) {
			int x = entryMinX + (int) Math.round((entryMaxX - entryMinX) * (double) ix / stepsX);
			for (int iz = 0; iz <= stepsZ; iz++) {
				int z = entryMinZ + (int) Math.round((entryMaxZ - entryMinZ) * (double) iz / stepsZ);
				for (int y : ys) {
					samples.add(new BlockPos(x, y, z));
				}
			}
		}

		return List.copyOf(samples);
	}

	private static int floor(double value) {
		return (int) Math.floor(value);
	}

	/** Mirror of {@code PortalForcer.findClosestPortalPosition}, without loading any chunk. */
	private static BlockPos nearest(PortalPoiIndex index, BlockPos center, int radius, WorldBorder border) {
		BlockPos best = null;
		double bestDistance = Double.MAX_VALUE;

		for (BlockPos candidate : index.inSquare(center.getX(), center.getZ(), radius)) {
			if (!border.isWithinBounds(candidate)) {
				continue;
			}
			double distance = candidate.distSqr(center);
			if (distance < bestDistance || (distance == bestDistance && best != null && candidate.getY() < best.getY())) {
				bestDistance = distance;
				best = candidate;
			}
		}

		return best;
	}

	/**
	 * A destination portal is a valid keep candidate only if, after every other destination is
	 * removed, every selected source portal still resolves to it. This is a portal-level test:
	 * different blocks of the same candidate may serve different entry points.
	 */
	private static PortalBox findKeepTarget(
		List<PortalBox> sources, Set<PortalBox> targets, double scale, int radius,
		boolean destinationIsNether, int destinationMinY, int destinationMaxY
	) {
		if (sources.isEmpty() || targets.isEmpty()) {
			return null;
		}

		PortalMath.SolveResult ideal = PortalMath.solve(
			sources, scale, destinationIsNether, destinationMinY, destinationMaxY
		);
		double idealX;
		double idealY;
		double idealZ;
		if (ideal.feasible()) {
			idealX = ideal.targetX();
			idealY = ideal.targetY();
			idealZ = ideal.targetZ();
		} else {
			double sumX = 0.0;
			double sumY = 0.0;
			double sumZ = 0.0;
			for (PortalBox source : sources) {
				sumX += source.centerX() * scale;
				sumY += (source.minY() + source.maxY()) / 2.0;
				sumZ += source.centerZ() * scale;
			}
			idealX = sumX / sources.size();
			idealZ = sumZ / sources.size();
			int yLow = destinationMinY + 1;
			int yHigh = Math.max(yLow, destinationMaxY - 3);
			idealY = Math.max(yLow, Math.min(yHigh, sumY / sources.size()));
		}

		PortalBox best = null;
		double bestDistance = Double.MAX_VALUE;
		for (PortalBox candidate : targets) {
			boolean valid = true;
			for (PortalBox source : sources) {
				int minX = floor((source.minX() + 0.5) * scale);
				int maxX = floor((source.maxX() + 0.5) * scale);
				int minZ = floor((source.minZ() + 0.5) * scale);
				int maxZ = floor((source.maxZ() + 0.5) * scale);
				if (candidate.maxX() < maxX - radius || candidate.minX() > minX + radius
					|| candidate.maxZ() < maxZ - radius || candidate.minZ() > minZ + radius) {
					valid = false;
					break;
				}
			}
			if (!valid) {
				continue;
			}

			double dx = candidate.centerX() - idealX;
			double dy = (candidate.minY() + candidate.maxY() + 1) / 2.0 - idealY;
			double dz = candidate.centerZ() - idealZ;
			double distance = dx * dx + dy * dy + dz * dz;
			if (distance < bestDistance || (distance == bestDistance && betterBox(candidate, best))) {
				best = candidate;
				bestDistance = distance;
			}
		}
		return best;
	}

	private static boolean betterBox(PortalBox candidate, PortalBox current) {
		if (current == null) {
			return true;
		}
		if (candidate.minX() != current.minX()) return candidate.minX() < current.minX();
		if (candidate.minY() != current.minY()) return candidate.minY() < current.minY();
		if (candidate.minZ() != current.minZ()) return candidate.minZ() < current.minZ();
		if (candidate.maxX() != current.maxX()) return candidate.maxX() < current.maxX();
		if (candidate.maxY() != current.maxY()) return candidate.maxY() < current.maxY();
		return candidate.maxZ() < current.maxZ();
	}

	private static PortalBox groupAt(ServerLevel level, PortalPoiIndex index, BlockPos block, Map<Long, PortalBox> cache) {
		PortalBox cached = cache.get(block.asLong());
		if (cached != null) {
			return cached;
		}

		List<BlockPos> positions = index.inSquare(block.getX(), block.getZ(), PORTAL_MARGIN);
		Map<BlockPos, PortalAxis> axes = axes(level, positions);
		for (PortalBox group : PortalGroups.group(positions, axes::get)) {
			for (BlockPos pos : positions) {
				if (group.contains(pos.getX(), pos.getY(), pos.getZ())) {
					cache.put(pos.asLong(), group);
				}
			}
		}

		PortalBox result = cache.get(block.asLong());
		if (result != null) {
			return result;
		}
		return new PortalBox(
			block.getX(), block.getY(), block.getZ(),
			block.getX(), block.getY(), block.getZ(),
			axisAt(level, block)
		);
	}

	private static Map<BlockPos, PortalAxis> axes(ServerLevel level, List<BlockPos> positions) {
		Map<BlockPos, PortalAxis> result = new HashMap<>();
		for (BlockPos pos : positions) {
			result.put(pos, axisAt(level, pos));
		}
		return result;
	}

	private static PortalAxis axisAt(ServerLevel level, BlockPos pos) {
		if (!level.isLoaded(pos)) {
			return PortalAxis.UNKNOWN;
		}
		BlockState state = level.getBlockState(pos);
		if (!state.is(Blocks.NETHER_PORTAL)) {
			return PortalAxis.UNKNOWN;
		}
		return switch (state.getValue(BlockStateProperties.HORIZONTAL_AXIS)) {
			case X -> PortalAxis.X;
			case Z -> PortalAxis.Z;
			default -> PortalAxis.UNKNOWN;
		};
	}
}
