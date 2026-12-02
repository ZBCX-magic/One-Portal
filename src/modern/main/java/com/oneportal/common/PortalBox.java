package com.oneportal.common;

/**
 * An inclusive, axis-aligned block box plus the portal plane's horizontal axis. Pure Java on
 * purpose: the whole "where can one portal serve this selection" calculation can be unit-tested
 * without a Minecraft runtime.
 */
public record PortalBox(int minX, int minY, int minZ, int maxX, int maxY, int maxZ, PortalAxis axis) {
	public PortalBox {
		if (minX > maxX || minY > maxY || minZ > maxZ) {
			throw new IllegalArgumentException("Invalid box: " + minX + ".." + maxX + ", " + minY + ".." + maxY + ", " + minZ + ".." + maxZ);
		}
		if (axis == null) {
			axis = PortalAxis.UNKNOWN;
		}
	}

	/** Selection boxes and other non-portal boxes have an unknown axis. */
	public PortalBox(int minX, int minY, int minZ, int maxX, int maxY, int maxZ) {
		this(minX, minY, minZ, maxX, maxY, maxZ, PortalAxis.UNKNOWN);
	}

	public static PortalBox of(int x1, int y1, int z1, int x2, int y2, int z2) {
		return new PortalBox(
			Math.min(x1, x2), Math.min(y1, y2), Math.min(z1, z2),
			Math.max(x1, x2), Math.max(y1, y2), Math.max(z1, z2)
		);
	}

	public int sizeX() {
		return this.maxX - this.minX + 1;
	}

	public int sizeY() {
		return this.maxY - this.minY + 1;
	}

	public int sizeZ() {
		return this.maxZ - this.minZ + 1;
	}

	public long volume() {
		return (long) this.sizeX() * this.sizeY() * this.sizeZ();
	}

	/** X coordinate of the centre of the opening (block coordinates + 0.5 convention). */
	public double centerX() {
		return (this.minX + this.maxX + 1) / 2.0;
	}

	public double centerZ() {
		return (this.minZ + this.maxZ + 1) / 2.0;
	}

	public int bottomY() {
		return this.minY;
	}

	public boolean contains(int x, int y, int z) {
		return x >= this.minX && x <= this.maxX
			&& y >= this.minY && y <= this.maxY
			&& z >= this.minZ && z <= this.maxZ;
	}

	public boolean intersects(PortalBox other) {
		return this.minX <= other.maxX && this.maxX >= other.minX
			&& this.minY <= other.maxY && this.maxY >= other.minY
			&& this.minZ <= other.maxZ && this.maxZ >= other.minZ;
	}

	public PortalBox expand(int amount) {
		return new PortalBox(
			this.minX - amount, this.minY - amount, this.minZ - amount,
			this.maxX + amount, this.maxY + amount, this.maxZ + amount,
			this.axis
		);
	}

	/** Clamp only the vertical extent (the world height limits are the interesting ones). */
	public PortalBox clampY(int low, int high) {
		int newMin = Math.max(this.minY, low);
		int newMax = Math.min(this.maxY, high);
		if (newMin > newMax) {
			throw new IllegalArgumentException("Box is outside of the world height");
		}
		return new PortalBox(this.minX, newMin, this.minZ, this.maxX, newMax, this.maxZ, this.axis);
	}

	@Override
	public String toString() {
		return "(" + this.minX + "," + this.minY + "," + this.minZ + ") ~ (" + this.maxX + "," + this.maxY + "," + this.maxZ + ") axis=" + this.axis;
	}
}
