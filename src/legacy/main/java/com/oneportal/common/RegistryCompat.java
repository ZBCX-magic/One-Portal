package com.oneportal.common;

import java.lang.reflect.Method;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;

/**
 * {@code Registry#get} returned {@code T} through 1.21.0 and {@code Optional<Holder.Reference<T>>}
 * by 1.21.8, while {@code getValue} exists only in the newer API. Resolve the item by name so one
 * legacy source tree covers 1.21 through 1.21.8.
 */
public final class RegistryCompat {
	private RegistryCompat() {
	}

	public static Item item(ResourceLocation id) {
		Object registry = BuiltInRegistries.ITEM;
		for (String methodName : new String[] {"getValue", "get"}) {
			for (Method method : registry.getClass().getMethods()) {
				if (!method.getName().equals(methodName) || method.getParameterCount() != 1) {
					continue;
				}
				if (!method.getParameterTypes()[0].isInstance(id)) {
					continue;
				}
				try {
					Object value = method.invoke(registry, id);
					if (value instanceof Item item) {
						return item;
					}
					if (value instanceof java.util.Optional<?> optional) {
						Object unwrapped = optional.orElse(null);
						if (unwrapped instanceof net.minecraft.core.Holder.Reference<?> reference) {
							Object inner = reference.value();
							return inner instanceof Item item ? item : null;
						}
						return unwrapped instanceof Item item ? item : null;
					}
				} catch (ReflectiveOperationException e) {
					throw new IllegalStateException("Cannot resolve item " + id, e);
				}
			}
		}
		return null;
	}
}
