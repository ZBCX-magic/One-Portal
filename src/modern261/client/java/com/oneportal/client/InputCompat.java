package com.oneportal.client;

import net.minecraft.client.Minecraft;
import org.lwjgl.glfw.GLFW;

/**
 * 26.1/26.2 still use GLFW, but Fabric's key-binding API is gone. Poll the GLFW keyboard/mouse
 * state directly; [ and ] are fixed on 26.x.
 */
public final class InputCompat {
	private static boolean lastCorner1;
	private static boolean lastCorner2;

	private InputCompat() {
	}

	public static void init() {
	}

	public static boolean mouseButton(Minecraft client, boolean right) {
		if (!client.isWindowActive()) {
			return false;
		}
		long window = client.getWindow().handle();
		int button = right ? GLFW.GLFW_MOUSE_BUTTON_RIGHT : GLFW.GLFW_MOUSE_BUTTON_LEFT;
		return GLFW.glfwGetMouseButton(window, button) == GLFW.GLFW_PRESS;
	}

	public static boolean consumeCorner1() {
		return edge(GLFW.GLFW_KEY_LEFT_BRACKET, true);
	}

	public static boolean consumeCorner2() {
		return edge(GLFW.GLFW_KEY_RIGHT_BRACKET, false);
	}

	private static boolean edge(int key, boolean first) {
		long window = Minecraft.getInstance().getWindow().handle();
		boolean down = GLFW.glfwGetKey(window, key) == GLFW.GLFW_PRESS;
		if (first) {
			boolean edge = down && !lastCorner1;
			lastCorner1 = down;
			return edge;
		}
		boolean edge = down && !lastCorner2;
		lastCorner2 = down;
		return edge;
	}

	public static boolean screenOpen(Minecraft client) {
		return !client.mouseHandler.isMouseGrabbed();
	}
}
