package com.oneportal.client;

import java.lang.reflect.Method;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;

/**
 * 26.1.x calls getMainCamera(), 26.2 renamed it to mainCamera(). Resolve by descriptor instead of
 * by name: runtime method names are intermediary, so string-based reflection would fail.
 */
public final class CameraCompat {
	private CameraCompat() {
	}

	public static Camera mainCamera(Minecraft client) {
		for (Method method : GameRenderer.class.getMethods()) {
			if (method.getParameterCount() == 0 && method.getReturnType() == Camera.class) {
				try {
					return (Camera) method.invoke(client.gameRenderer);
				} catch (ReflectiveOperationException e) {
					throw new IllegalStateException("Cannot invoke the main camera method", e);
				}
			}
		}
		throw new IllegalStateException("No zero-argument Camera method on GameRenderer");
	}
}
