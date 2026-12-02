package com.oneportal.net;

import com.oneportal.OnePortalMod;
import com.oneportal.common.PortalBox;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/** Server -> client: which destination portal every selected portal currently links to. */
public record CheckResponsePayload(
	int status,
	int sourcePortalCount,
	int sourceBlockCount,
	int distinctTargets,
	boolean truncated,
	List<Entry> entries,
	List<Box> removeSources,
	List<Box> extraTargets,
	Box keepTarget
) implements CustomPacketPayload {
	public static final int STATUS_OK = 0;
	public static final int STATUS_NO_PORTALS = 1;
	public static final int STATUS_TOO_LARGE = 2;
	public static final int STATUS_WRONG_DIMENSION = 3;
	public static final int STATUS_NO_TARGET_LEVEL = 4;
	public static final int STATUS_INTERNAL_ERROR = 5;

	public static final CustomPacketPayload.Type<CheckResponsePayload> TYPE =
		new CustomPacketPayload.Type<>(ResourceLocation.fromNamespaceAndPath(OnePortalMod.MOD_ID, "check_response"));

	public static final StreamCodec<RegistryFriendlyByteBuf, CheckResponsePayload> CODEC = CustomPacketPayload.codec(
		(payload, buffer) -> {
			buffer.writeVarInt(payload.status);
			buffer.writeVarInt(payload.sourcePortalCount);
			buffer.writeVarInt(payload.sourceBlockCount);
			buffer.writeVarInt(payload.distinctTargets);
			buffer.writeBoolean(payload.truncated);
			buffer.writeVarInt(payload.entries.size());
			for (Entry entry : payload.entries) {
				buffer.writeVarInt(entry.srcX());
				buffer.writeVarInt(entry.srcY());
				buffer.writeVarInt(entry.srcZ());
				buffer.writeBoolean(entry.hasTarget());
				buffer.writeVarInt(entry.dstX());
				buffer.writeVarInt(entry.dstY());
				buffer.writeVarInt(entry.dstZ());
				buffer.writeBoolean(entry.ambiguous());
			}
			writeBoxes(buffer, payload.removeSources);
			writeBoxes(buffer, payload.extraTargets);
			buffer.writeBoolean(payload.keepTarget != null);
			if (payload.keepTarget != null) {
				writeBox(buffer, payload.keepTarget);
			}
		},
		buffer -> {
			int status = buffer.readVarInt();
			int count = buffer.readVarInt();
			int blocks = buffer.readVarInt();
			int distinct = buffer.readVarInt();
			boolean truncated = buffer.readBoolean();
			int size = buffer.readVarInt();
			int max = Math.min(size, 256);
			List<Entry> entries = new ArrayList<>(max);
			for (int i = 0; i < size; i++) {
				int srcX = buffer.readVarInt();
				int srcY = buffer.readVarInt();
				int srcZ = buffer.readVarInt();
				boolean hasTarget = buffer.readBoolean();
				int dstX = buffer.readVarInt();
				int dstY = buffer.readVarInt();
				int dstZ = buffer.readVarInt();
				boolean ambiguous = buffer.readBoolean();
				if (i < max) {
					entries.add(new Entry(srcX, srcY, srcZ, hasTarget, dstX, dstY, dstZ, ambiguous));
				}
			}
			List<Box> removeSources = readBoxes(buffer);
			List<Box> extraTargets = readBoxes(buffer);
			Box keepTarget = buffer.readBoolean() ? readBox(buffer) : null;
			return new CheckResponsePayload(
				status, count, blocks, distinct, truncated,
				List.copyOf(entries), removeSources, extraTargets, keepTarget
			);
		}
	);

	public static CheckResponsePayload status(int status) {
		return new CheckResponsePayload(status, 0, 0, 0, false, List.of(), List.of(), List.of(), null);
	}

	@Override
	public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}

	private static void writeBoxes(RegistryFriendlyByteBuf buffer, List<Box> boxes) {
		buffer.writeVarInt(boxes.size());
		for (Box box : boxes) {
			writeBox(buffer, box);
		}
	}

	private static List<Box> readBoxes(RegistryFriendlyByteBuf buffer) {
		int size = buffer.readVarInt();
		int max = Math.min(size, 256);
		List<Box> boxes = new ArrayList<>(max);
		for (int i = 0; i < size; i++) {
			Box box = readBox(buffer);
			if (i < max) {
				boxes.add(box);
			}
		}
		return List.copyOf(boxes);
	}

	private static void writeBox(RegistryFriendlyByteBuf buffer, Box box) {
		buffer.writeVarInt(box.minX());
		buffer.writeVarInt(box.minY());
		buffer.writeVarInt(box.minZ());
		buffer.writeVarInt(box.maxX());
		buffer.writeVarInt(box.maxY());
		buffer.writeVarInt(box.maxZ());
	}

	private static Box readBox(RegistryFriendlyByteBuf buffer) {
		return new Box(
			buffer.readVarInt(), buffer.readVarInt(), buffer.readVarInt(),
			buffer.readVarInt(), buffer.readVarInt(), buffer.readVarInt()
		);
	}

	/**
	 * @param hasTarget whether an existing destination portal was found
	 * @param ambiguous true when different positions inside the source portal already resolve to
	 *                  different destination portals
	 */
	public record Entry(
		int srcX, int srcY, int srcZ,
		boolean hasTarget,
		int dstX, int dstY, int dstZ,
		boolean ambiguous
	) {
	}

	/** An inclusive box used for the "remove these doors" recommendation. */
	public record Box(int minX, int minY, int minZ, int maxX, int maxY, int maxZ) {
		public static Box of(PortalBox box) {
			return new Box(box.minX(), box.minY(), box.minZ(), box.maxX(), box.maxY(), box.maxZ());
		}

		public String format() {
			if (this.minX == this.maxX && this.minY == this.maxY && this.minZ == this.maxZ) {
				return "(" + this.minX + "," + this.minY + "," + this.minZ + ")";
			}
			return "(" + this.minX + "," + this.minY + "," + this.minZ + ")..("
				+ this.maxX + "," + this.maxY + "," + this.maxZ + ")";
		}
	}
}
