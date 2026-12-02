package com.oneportal.client;

import com.oneportal.net.CheckResponsePayload;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;

public class OnePortalModClient implements ClientModInitializer {
	@Override
	public void onInitializeClient() {
		ToolSettings.load();
		SelectionHandler.register();
		SelectionRenderer.register();
		OnePortalCommand.register();

		ClientPlayNetworking.registerGlobalReceiver(CheckResponsePayload.TYPE, (payload, context) ->
			CheckResultDisplay.handle(context.client(), payload)
		);
		ClientPlayConnectionEvents.JOIN.register((handler, sender, client) -> Selection.clear());
		ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> Selection.clear());
	}
}
