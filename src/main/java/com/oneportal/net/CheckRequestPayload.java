package com.oneportal.net;

import com.oneportal.OnePortalMod;
import com.oneportal.common.PortalBox;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/**
 * Client -> server: please check the portals inside this selection.
 *
 * <p>The source dimension is sent explicitly so the check still works after the player has
 * travelled to the other dimension (for example: select in the Overworld, build the Nether
 * portal, then run the check while standing in the Nether).
 */
public record CheckRequestPayload(
	ResourceLocation dimension,
	int minX, int minY, int minZ,
	int maxX, int maxY, int maxZ
) implements CustomPacketPayload {
	public static final CustomPacketPayload.Type<CheckRequestPayload> TYPE =
		new CustomPacketPayload.Type<>(ResourceLocation.fromNamespaceAndPath(OnePortalMod.MOD_ID, "check_request"));

	public static final StreamCodec<RegistryFriendlyByteBuf, CheckRequestPayload> CODEC = CustomPacketPayload.codec(
		(payload, buffer) -> {
			buffer.writeResourceLocation(payload.dimension);
			buffer.writeVarInt(payload.minX);
			buffer.writeVarInt(payload.minY);
			buffer.writeVarInt(payload.minZ);
			buffer.writeVarInt(payload.maxX);
			buffer.writeVarInt(payload.maxY);
			buffer.writeVarInt(payload.maxZ);
		},
		buffer -> new CheckRequestPayload(
			buffer.readResourceLocation(),
			buffer.readVarInt(), buffer.readVarInt(), buffer.readVarInt(),
			buffer.readVarInt(), buffer.readVarInt(), buffer.readVarInt()
		)
	);

	public PortalBox box() {
		return PortalBox.of(this.minX, this.minY, this.minZ, this.maxX, this.maxY, this.maxZ);
	}

	@Override
	public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}
}
