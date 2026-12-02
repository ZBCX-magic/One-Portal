package com.oneportal.compat;

import com.oneportal.net.CheckRequestPayload;
import com.oneportal.net.CheckResponsePayload;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;

public final class NetworkingCompat {
	private NetworkingCompat() {
	}

	public static void registerPayloadTypes() {
		PayloadTypeRegistry.playC2S().register(CheckRequestPayload.TYPE, CheckRequestPayload.CODEC);
		PayloadTypeRegistry.playS2C().register(CheckResponsePayload.TYPE, CheckResponsePayload.CODEC);
	}
}
