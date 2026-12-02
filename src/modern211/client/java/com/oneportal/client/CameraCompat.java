package com.oneportal.client;

import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;

public final class CameraCompat {
	private CameraCompat() {
	}

	public static Camera mainCamera(Minecraft client) {
		return client.gameRenderer.getMainCamera();
	}
}
