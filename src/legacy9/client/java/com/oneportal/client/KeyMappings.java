package com.oneportal.client;

import net.minecraft.client.KeyMapping;
import net.minecraft.resources.ResourceLocation;

public final class KeyMappings {
	public static final KeyMapping.Category CATEGORY = KeyMapping.Category.register(
		ResourceLocation.fromNamespaceAndPath("oneportal", "main")
	);

	private KeyMappings() {
	}
}
