package com.oneportal.client;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.oneportal.OnePortalMod;
import com.oneportal.common.RegistryCompat;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * Client-only tool state, persisted to {@code config/oneportal.json}.
 *
 * <p>Only the client needs this: the server never sees the selection tool. The defaults are the
 * blaze rod, enabled.
 */
public final class ToolSettings {
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
	private static final String FILE_NAME = "oneportal.json";
	private static final String DEFAULT_TOOL = "minecraft:blaze_rod";

	private static boolean enabled = true;
	private static boolean showNote = true;
	private static Item tool = Items.BLAZE_ROD;
	private static Path path;

	private ToolSettings() {
	}

	public static void load() {
		path = FabricLoader.getInstance().getConfigDir().resolve(FILE_NAME);
		if (!Files.isRegularFile(path)) {
			return;
		}

		try {
			Data data = GSON.fromJson(Files.readString(path, StandardCharsets.UTF_8), Data.class);
			if (data == null) {
				return;
			}
			enabled = data.enabled;
			showNote = data.showNote;
			ResourceLocation id = data.tool == null ? null : ResourceLocation.tryParse(data.tool);
			Item resolved = id == null ? null : RegistryCompat.item(id);
			if (resolved != null && resolved != Items.AIR) {
				tool = resolved;
			}
		} catch (Exception exception) {
			OnePortalMod.LOGGER.warn("Could not read {}; using the blaze rod", path, exception);
		}
	}

	public static boolean enabled() {
		return enabled;
	}

	public static boolean showNote() {
		return showNote;
	}

	public static boolean isTool(ItemStack stack) {
		return enabled && !stack.isEmpty() && stack.is(tool);
	}

	public static Item tool() {
		return tool;
	}

	public static ResourceLocation toolId() {
		return BuiltInRegistries.ITEM.getKey(tool);
	}

	public static void setEnabled(boolean value) {
		enabled = value;
		save();
	}

	public static void setShowNote(boolean value) {
		showNote = value;
		save();
	}

	public static void setTool(Item item) {
		if (item == null || item == Items.AIR) {
			return;
		}
		tool = item;
		save();
	}

	private static void save() {
		if (path == null) {
			path = FabricLoader.getInstance().getConfigDir().resolve(FILE_NAME);
		}
		Data data = new Data();
		data.enabled = enabled;
		data.showNote = showNote;
		data.tool = toolId() == null ? DEFAULT_TOOL : toolId().toString();
		try {
			Files.createDirectories(path.getParent());
			Files.writeString(path, GSON.toJson(data), StandardCharsets.UTF_8);
		} catch (IOException exception) {
			OnePortalMod.LOGGER.warn("Could not save {}", path, exception);
		}
	}

	private static final class Data {
		private boolean enabled = true;
		private boolean showNote = true;
		private String tool = DEFAULT_TOOL;
	}
}
