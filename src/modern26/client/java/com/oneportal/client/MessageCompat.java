package com.oneportal.client;

import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;

public final class MessageCompat {
	private MessageCompat() {
	}

	public static void send(LocalPlayer player, Component component, boolean overlay) {
		if (overlay) {
			player.sendOverlayMessage(component);
		} else {
			player.sendSystemMessage(component);
		}
	}
}
