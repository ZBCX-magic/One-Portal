package com.oneportal.common;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;

/**
 * Item lookup for the legacy track. {@code Registry#get} changed return type between 1.21.x
 * versions, but {@code getOptional(ResourceLocation)} is a stable default method returning
 * {@code Optional<T>} on all of them. Direct call so Loom remaps it; no runtime reflection.
 */
public final class RegistryCompat {
	private RegistryCompat() {
	}

	public static Item item(ResourceLocation id) {
		return BuiltInRegistries.ITEM.getOptional(id).orElse(null);
	}
}
