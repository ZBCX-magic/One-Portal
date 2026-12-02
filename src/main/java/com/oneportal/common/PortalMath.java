package com.oneportal.common;

import java.util.List;

/**
 * Pure geometry for nether-portal linking.
 *
 * <p>Vanilla (1.21, {@code PortalForcer.findClosestPortalPosition}) searches for a nether-portal
 * point of interest in a square of radius 16 blocks when the destination is the Nether and radius
 * 128 blocks when the destination is the Overworld. The square is measured in X/Z only; Y is used
 * solely to order candidates by 3D distance. Because the coordinate scale is 8:1, that gives the
 * well-known "257 blocks in the Overworld / 33 blocks in the Nether" span for portals that can all
 * share one destination portal.
 */
public final class PortalMath {
	/** Radius used by vanilla for a Nether destination. */
	public static final int NETHER_SEARCH_RADIUS = 16;
	/** Radius used by vanilla for an Overworld destination. */
	public static final int OVERWORLD_SEARCH_RADIUS = 128;

	private PortalMath() {
	}

	public static int searchRadius(boolean destinationIsNether) {
		return destinationIsNether ? NETHER_SEARCH_RADIUS : OVERWORLD_SEARCH_RADIUS;
	}

	/**
	 * Compute the intersection of the vanilla search squares of all supplied portals.
	 *
	 * @param portals       the portals (in the source dimension) that should share one destination
	 * @param scale         {@code source.coordinateScale / destination.coordinateScale}
	 * @param destIsNether  whether the destination dimension is the Nether
	 * @param destMinY      minimum build height of the destination
	 * @param destMaxY      maximum build height of the destination
	 */
	public static SolveResult solve(List<PortalBox> portals, double scale, boolean destIsNether, int destMinY, int destMaxY) {
		if (portals.isEmpty()) {
			throw new IllegalArgumentException("No portals");
		}

		int radius = searchRadius(destIsNether);
		int rangeMinX = Integer.MIN_VALUE;
		int rangeMaxX = Integer.MAX_VALUE;
		int rangeMinZ = Integer.MIN_VALUE;
		int rangeMaxZ = Integer.MAX_VALUE;
		int scaledMinX = Integer.MAX_VALUE;
		int scaledMaxX = Integer.MIN_VALUE;
		int scaledMinZ = Integer.MAX_VALUE;
		int scaledMaxZ = Integer.MIN_VALUE;
		long sumY = 0L;

		for (PortalBox portal : portals) {
			// Every block of a portal is a possible entry point. The entity can stand anywhere
			// inside the opening, so the search centres span the whole scaled footprint of the
			// portal, not just its centre. For a large portal this is what makes the allowed
			// target area shrink (and the old "put it anywhere around the centre" answer wrong).
			int entryMinX = floor(portal.minX() * scale);
			int entryMaxX = floor((portal.maxX() + 1) * scale);
			int entryMinZ = floor(portal.minZ() * scale);
			int entryMaxZ = floor((portal.maxZ() + 1) * scale);

			rangeMinX = Math.max(rangeMinX, entryMaxX - radius);
			rangeMaxX = Math.min(rangeMaxX, entryMinX + radius);
			rangeMinZ = Math.max(rangeMinZ, entryMaxZ - radius);
			rangeMaxZ = Math.min(rangeMaxZ, entryMinZ + radius);

			scaledMinX = Math.min(scaledMinX, entryMinX);
			scaledMaxX = Math.max(scaledMaxX, entryMaxX);
			scaledMinZ = Math.min(scaledMinZ, entryMinZ);
			scaledMaxZ = Math.max(scaledMaxZ, entryMaxZ);
			sumY += portal.bottomY();
		}

		boolean feasible = rangeMinX <= rangeMaxX && rangeMinZ <= rangeMaxZ;

		double meanY = (double) sumY / portals.size();

		// The centre of the intersection is guaranteed to be inside it. It is the best single
		// block position if the whole portal footprint has to stay within the search squares.
		int targetX = floor(((double) rangeMinX + rangeMaxX) / 2.0);
		int targetZ = floor(((double) rangeMinZ + rangeMaxZ) / 2.0);
		if (feasible) {
			targetX = clamp(targetX, rangeMinX, rangeMaxX);
			targetZ = clamp(targetZ, rangeMinZ, rangeMaxZ);
		}

		// A portal needs three interior blocks plus a frame above and below; keep the
		// recommendation inside the buildable area. Y does not affect which portal is
		// selected at all, it is only a suggestion for where to build comfortably.
		int yLow = destMinY + 1;
		int yHigh = Math.max(yLow, destMaxY - 3);
		int rawTargetY = round(meanY);
		int targetY = clamp(rawTargetY, yLow, yHigh);
		boolean yClamped = rawTargetY != targetY;

		return new SolveResult(
			feasible, radius,
			rangeMinX, rangeMaxX, rangeMinZ, rangeMaxZ,
			targetX, targetY, targetZ,
			scaledMinX, scaledMaxX, scaledMinZ, scaledMaxZ,
			yClamped
		);
	}

	private static int floor(double value) {
		return (int) Math.floor(value);
	}

	private static int round(double value) {
		return (int) Math.floor(value + 0.5);
	}

	private static int clamp(int value, int min, int max) {
		return Math.max(min, Math.min(max, value));
	}

	public record SolveResult(
		boolean feasible,
		int radius,
		int rangeMinX,
		int rangeMaxX,
		int rangeMinZ,
		int rangeMaxZ,
		int targetX,
		int targetY,
		int targetZ,
		int scaledMinX,
		int scaledMaxX,
		int scaledMinZ,
		int scaledMaxZ,
		boolean yClamped
	) {
		/** Largest difference of scaled target coordinates that still fits in one search square. */
		public int allowedSpan() {
			return this.radius * 2;
		}

		public int scaledSpanX() {
			return this.scaledMaxX - this.scaledMinX;
		}

		public int scaledSpanZ() {
			return this.scaledMaxZ - this.scaledMinZ;
		}
	}
}
