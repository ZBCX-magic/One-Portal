package com.oneportal.common;

/** Horizontal orientation of a nether-portal plane. Pure Java so the geometry tests stay game-free. */
public enum PortalAxis {
	X,
	Z,
	UNKNOWN;

	public int id() {
		return switch (this) {
			case X -> 1;
			case Z -> 2;
			case UNKNOWN -> 0;
		};
	}

	public static PortalAxis byId(int id) {
		return switch (id) {
			case 1 -> X;
			case 2 -> Z;
			default -> UNKNOWN;
		};
	}
}
