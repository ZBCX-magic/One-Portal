package com.oneportal.client;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import org.lwjgl.glfw.GLFW;

public final class InputCompat {
	private static KeyMapping corner1Key;
	private static KeyMapping corner2Key;

	private InputCompat() {
	}

	public static void init() {
		corner1Key = KeyBindingHelper.registerKeyBinding(new KeyMapping(
			"key.oneportal.corner1", InputConstants.Type.KEYSYM,
			GLFW.GLFW_KEY_LEFT_BRACKET, KeyMappings.CATEGORY
		));
		corner2Key = KeyBindingHelper.registerKeyBinding(new KeyMapping(
			"key.oneportal.corner2", InputConstants.Type.KEYSYM,
			GLFW.GLFW_KEY_RIGHT_BRACKET, KeyMappings.CATEGORY
		));
	}

	public static boolean mouseButton(Minecraft client, boolean right) {
		long window = client.getWindow().handle();
		int button = right ? GLFW.GLFW_MOUSE_BUTTON_RIGHT : GLFW.GLFW_MOUSE_BUTTON_LEFT;
		return GLFW.glfwGetMouseButton(window, button) == GLFW.GLFW_PRESS;
	}

	public static boolean consumeCorner1() {
		return corner1Key != null && corner1Key.consumeClick();
	}

	public static boolean consumeCorner2() {
		return corner2Key != null && corner2Key.consumeClick();
	}

	public static boolean screenOpen(Minecraft client) {
		return client.screen != null;
	}
}
