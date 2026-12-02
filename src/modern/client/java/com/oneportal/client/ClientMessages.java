package com.oneportal.client;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

public final class ClientMessages {
	private static final String PREFIX = "[OnePortal] ";

	private ClientMessages() {
	}

	public static MutableComponent info(String key, Object... args) {
		return info(Component.translatable(key, args));
	}

	public static MutableComponent info(Component body) {
		return Component.literal(PREFIX).withStyle(ChatFormatting.GOLD).append(body);
	}

	public static MutableComponent warn(String key, Object... args) {
		return warn(Component.translatable(key, args));
	}

	public static MutableComponent warn(Component body) {
		return Component.literal(PREFIX).withStyle(ChatFormatting.GOLD)
			.append(body.copy().withStyle(ChatFormatting.YELLOW));
	}

	public static MutableComponent error(String key, Object... args) {
		return error(Component.translatable(key, args));
	}

	public static MutableComponent error(Component body) {
		return Component.literal(PREFIX).withStyle(ChatFormatting.GOLD)
			.append(body.copy().withStyle(ChatFormatting.RED));
	}

	public static MutableComponent accent(String text) {
		return Component.literal(text).withStyle(ChatFormatting.AQUA);
	}

	public static MutableComponent accent(Component body) {
		return body.copy().withStyle(ChatFormatting.AQUA);
	}
}
