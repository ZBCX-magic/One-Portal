package com.oneportal.client;

import com.oneportal.common.PortalBox;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

/** The two blaze-rod clicks, kept client-side only. */
public final class Selection {
	@Nullable
	private static ResourceKey<Level> dimension;
	@Nullable
	private static BlockPos first;
	@Nullable
	private static BlockPos second;

	private Selection() {
	}

	public static void start(ResourceKey<Level> levelKey, BlockPos pos) {
		dimension = levelKey;
		first = pos.immutable();
		second = null;
	}

	public static void finish(BlockPos pos) {
		second = pos.immutable();
	}

	public static void clear() {
		dimension = null;
		first = null;
		second = null;
	}

	public static boolean hasFirst() {
		return first != null;
	}

	public static boolean isComplete() {
		return first != null && second != null;
	}

	@Nullable
	public static ResourceKey<Level> dimension() {
		return dimension;
	}

	@Nullable
	public static BlockPos first() {
		return first;
	}

	@Nullable
	public static BlockPos second() {
		return second;
	}

	@Nullable
	public static PortalBox box() {
		if (first == null || second == null) {
			return null;
		}
		return PortalBox.of(
			first.getX(), first.getY(), first.getZ(),
			second.getX(), second.getY(), second.getZ()
		);
	}

	/**
	 * What the renderer should outline: the full box once both corners exist, otherwise a
	 * single-block box at corner 1 so the new corner is visible immediately after right click
	 * (or the {@code [} key).
	 */
	@Nullable
	public static PortalBox displayBox() {
		if (first == null) {
			return null;
		}
		if (second == null) {
			return new PortalBox(
				first.getX(), first.getY(), first.getZ(),
				first.getX(), first.getY(), first.getZ()
			);
		}
		return box();
	}

	public static boolean matches(ResourceKey<Level> levelKey) {
		return dimension != null && dimension.equals(levelKey);
	}
}
