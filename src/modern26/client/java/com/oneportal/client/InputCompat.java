package com.oneportal.client;

import java.nio.FloatBuffer;
import net.minecraft.client.Minecraft;
import org.lwjgl.BufferUtils;
import org.lwjgl.sdl.SDLEvents;
import org.lwjgl.sdl.SDLMouse;

public final class InputCompat {
	private static final FloatBuffer MOUSE_X = BufferUtils.createFloatBuffer(1);
	private static final FloatBuffer MOUSE_Y = BufferUtils.createFloatBuffer(1);

	private InputCompat() {
	}

	public static boolean mouseButton(Minecraft client, boolean right) {
		if (!client.isWindowActive()) {
			return false;
		}
		SDLEvents.SDL_PumpEvents();
		int buttons = SDLMouse.SDL_GetMouseState(MOUSE_X, MOUSE_Y);
		int mask = right ? SDLMouse.SDL_BUTTON_RMASK : SDLMouse.SDL_BUTTON_LMASK;
		return (buttons & mask) != 0;
	}

	public static boolean screenOpen(Minecraft client) {
		return !client.mouseHandler.isMouseGrabbed();
	}
}
