package com.oneportal;

import com.oneportal.net.CheckRequestPayload;
import com.oneportal.net.CheckResponsePayload;
import com.oneportal.server.ServerPortalCheck;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class OnePortalMod implements ModInitializer {
	public static final String MOD_ID = "oneportal";
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	@Override
	public void onInitialize() {
		PayloadTypeRegistry.playC2S().register(CheckRequestPayload.TYPE, CheckRequestPayload.CODEC);
		PayloadTypeRegistry.playS2C().register(CheckResponsePayload.TYPE, CheckResponsePayload.CODEC);

		ServerPlayNetworking.registerGlobalReceiver(CheckRequestPayload.TYPE, (payload, context) -> {
			CheckResponsePayload response;
			try {
				ResourceKey<Level> sourceKey = ResourceKey.create(Registries.DIMENSION, payload.dimension());
				ServerLevel source = context.server().getLevel(sourceKey);
				response = source == null
					? CheckResponsePayload.status(CheckResponsePayload.STATUS_NO_TARGET_LEVEL)
					: ServerPortalCheck.check(source, payload.box());
			} catch (Throwable throwable) {
				LOGGER.error("Portal link check failed", throwable);
				response = CheckResponsePayload.status(CheckResponsePayload.STATUS_INTERNAL_ERROR);
			}
			ServerPlayNetworking.send(context.player(), response);
		});
	}

	public static ResourceLocation id(String path) {
		return ResourceLocation.fromNamespaceAndPath(MOD_ID, path);
	}
}
