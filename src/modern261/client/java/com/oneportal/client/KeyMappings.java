package com.oneportal.client;

import net.minecraft.client.KeyMapping;
import net.minecraft.resources.Identifier;

public final class KeyMappings {
	public static final KeyMapping.Category CATEGORY = KeyMapping.Category.register(
		Identifier.fromNamespaceAndPath("oneportal", "main")
	);

	private KeyMappings() {
	}
}
