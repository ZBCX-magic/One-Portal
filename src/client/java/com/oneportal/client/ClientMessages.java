package com.oneportal.client;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

public final class ClientMessages {
	private ClientMessages() {
	}

	public static MutableComponent info(String text) {
		return Component.literal("[OnePortal] ").withStyle(ChatFormatting.GOLD)
			.append(Component.literal(text).withStyle(ChatFormatting.WHITE));
	}

	public static MutableComponent warn(String text) {
		return Component.literal("[OnePortal] ").withStyle(ChatFormatting.GOLD)
			.append(Component.literal(text).withStyle(ChatFormatting.YELLOW));
	}

	public static MutableComponent error(String text) {
		return Component.literal("[OnePortal] ").withStyle(ChatFormatting.GOLD)
			.append(Component.literal(text).withStyle(ChatFormatting.RED));
	}

	public static MutableComponent accent(String text) {
		return Component.literal(text).withStyle(ChatFormatting.AQUA);
	}
}
