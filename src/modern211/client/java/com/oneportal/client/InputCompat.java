package com.oneportal.client;

import net.minecraft.client.Minecraft;
import org.lwjgl.glfw.GLFW;

public final class InputCompat {
	private InputCompat() {
	}

	public static boolean mouseButton(Minecraft client, boolean right) {
		long window = client.getWindow().handle();
		int button = right ? GLFW.GLFW_MOUSE_BUTTON_RIGHT : GLFW.GLFW_MOUSE_BUTTON_LEFT;
		return GLFW.glfwGetMouseButton(window, button) == GLFW.GLFW_PRESS;
	}

	public static boolean screenOpen(Minecraft client) {
		return client.screen != null;
	}
}
