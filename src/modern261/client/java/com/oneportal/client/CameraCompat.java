package com.oneportal.client;

import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;

/** 26.1.x uses getMainCamera(); 26.2 renamed it to mainCamera(). */
public final class CameraCompat {
	private CameraCompat() {
	}

	public static Camera mainCamera(Minecraft client) {
		try {
			return (Camera) GameRenderer.class.getMethod("mainCamera").invoke(client.gameRenderer);
		} catch (NoSuchMethodException e) {
			try {
				return (Camera) GameRenderer.class.getMethod("getMainCamera").invoke(client.gameRenderer);
			} catch (ReflectiveOperationException inner) {
				throw new IllegalStateException("Cannot find the main camera", inner);
			}
		} catch (ReflectiveOperationException e) {
			throw new IllegalStateException("Cannot find the main camera", e);
		}
	}
}
