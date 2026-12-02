package com.oneportal.client;

import java.nio.ByteBuffer;
import java.nio.FloatBuffer;
import net.minecraft.client.Minecraft;
import org.lwjgl.BufferUtils;
import org.lwjgl.sdl.SDLEvents;
import org.lwjgl.sdl.SDLKeyboard;
import org.lwjgl.sdl.SDLMouse;
import org.lwjgl.sdl.SDLScancode;

/**
 * 26.x uses SDL3 instead of GLFW, and Fabric's key-binding API is gone. Poll the SDL keyboard and
 * mouse state directly, preserving the free-camera/long-reach behaviour. The [ and ] keys are
 * therefore fixed on 26.x (they cannot be remapped through the vanilla controls screen).
 */
public final class InputCompat {
	private static final FloatBuffer MOUSE_X = BufferUtils.createFloatBuffer(1);
	private static final FloatBuffer MOUSE_Y = BufferUtils.createFloatBuffer(1);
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
		SDLEvents.SDL_PumpEvents();
		int buttons = SDLMouse.SDL_GetMouseState(MOUSE_X, MOUSE_Y);
		int mask = right ? SDLMouse.SDL_BUTTON_RMASK : SDLMouse.SDL_BUTTON_LMASK;
		return (buttons & mask) != 0;
	}

	public static boolean consumeCorner1() {
		return edge(SDLScancode.SDL_SCANCODE_LEFTBRACKET, true);
	}

	public static boolean consumeCorner2() {
		return edge(SDLScancode.SDL_SCANCODE_RIGHTBRACKET, false);
	}

	private static boolean edge(int scancode, boolean first) {
		SDLEvents.SDL_PumpEvents();
		ByteBuffer keys = SDLKeyboard.SDL_GetKeyboardState();
		boolean down = keys.get(scancode) != 0;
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
