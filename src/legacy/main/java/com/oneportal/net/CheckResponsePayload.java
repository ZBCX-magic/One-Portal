package com.oneportal.net;

import com.oneportal.OnePortalMod;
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
	List<Entry> entries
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
				buffer.writeVarInt(entry.srcAxis());
				buffer.writeVarInt(entry.dstAxis());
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
				int srcAxis = buffer.readVarInt();
				int dstAxis = buffer.readVarInt();
				if (i < max) {
					entries.add(new Entry(srcX, srcY, srcZ, hasTarget, dstX, dstY, dstZ, ambiguous, srcAxis, dstAxis));
				}
			}
			return new CheckResponsePayload(status, count, blocks, distinct, truncated, List.copyOf(entries));
		}
	);

	public static CheckResponsePayload status(int status) {
		return new CheckResponsePayload(status, 0, 0, 0, false, List.of());
	}

	@Override
	public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}

	/**
	 * @param hasTarget whether an existing destination portal was found
	 * @param ambiguous true when different positions inside the source portal already resolve to
	 *                  different destination portals
	 * @param srcAxis 0 = unknown, 1 = X, 2 = Z
	 * @param dstAxis 0 = unknown, 1 = X, 2 = Z
	 */
	public record Entry(
		int srcX, int srcY, int srcZ,
		boolean hasTarget,
		int dstX, int dstY, int dstZ,
		boolean ambiguous,
		int srcAxis,
		int dstAxis
	) {
		public boolean orientationMismatch() {
			return this.hasTarget
				&& this.srcAxis != 0
				&& this.dstAxis != 0
				&& this.srcAxis != this.dstAxis;
		}
	}
}
