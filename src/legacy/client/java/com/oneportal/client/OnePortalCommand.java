package com.oneportal.client;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.oneportal.common.RegistryCompat;
import com.oneportal.common.PortalAxis;
import com.oneportal.common.PortalBox;
import com.oneportal.common.PortalMath;
import com.oneportal.common.PortalScanner;
import com.oneportal.net.CheckRequestPayload;
import java.util.LinkedHashSet;
import java.util.Set;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandManager;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.ResourceLocationArgument;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;

public final class OnePortalCommand {
	/**
	 * 32 x 32 chunk columns is a 512 x 512 block area, matching the server check's horizontal
	 * limit. Y is not part of this limit: empty sections are skipped by the scanner, so a tall
	 * but narrow selection is cheap (a 257 x 257 x 264 box is only 17 x 17 chunk columns).
	 */
	private static final long MAX_CHUNK_COLUMNS = 1024L;

	private OnePortalCommand() {
	}

	public static void register() {
		ClientCommandRegistrationCallback.EVENT.register((dispatcher, buildContext) -> {
			dispatcher.register(tree("oneportal"));
			dispatcher.register(tree("plink"));
		});
	}

	private static LiteralArgumentBuilder<FabricClientCommandSource> tree(String name) {
		return ClientCommandManager.literal(name)
			.executes(context -> help(context.getSource()))
			.then(ClientCommandManager.literal("help").executes(context -> help(context.getSource())))
			.then(ClientCommandManager.literal("where").executes(context -> where(context.getSource())))
			.then(ClientCommandManager.literal("check").executes(context -> check(context.getSource())))
			.then(ClientCommandManager.literal("clear").executes(context -> clear(context.getSource())))
			.then(ClientCommandManager.literal("enable").executes(context -> enable(context.getSource())))
			.then(ClientCommandManager.literal("disable").executes(context -> disable(context.getSource())))
			.then(ClientCommandManager.literal("tool")
				.executes(context -> toolStatus(context.getSource()))
				.then(ClientCommandManager.literal("hand").executes(context -> toolHand(context.getSource())))
				.then(ClientCommandManager.literal("reset").executes(context -> toolReset(context.getSource())))
				.then(ClientCommandManager.argument("item", ResourceLocationArgument.id())
					.suggests((context, builder) ->
						SharedSuggestionProvider.suggestResource(BuiltInRegistries.ITEM.keySet(), builder)
					)
					.executes(context -> toolSet(
						context.getSource(),
						context.getArgument("item", ResourceLocation.class)
					))
				)
			);
	}

	private static int help(FabricClientCommandSource source) {
		source.sendFeedback(ClientMessages.info(
			"oneportal.cmd.help.header", toolName(ToolSettings.tool()), state()
		));
		helpLine(source, "/oneportal where", "oneportal.cmd.help.where");
		helpLine(source, "/oneportal check", "oneportal.cmd.help.check");
		helpLine(source, "/oneportal clear", "oneportal.cmd.help.clear");
		helpLine(source, "/oneportal enable|disable", "oneportal.cmd.help.enable_disable");
		helpLine(source, "/oneportal tool [hand|reset|<item>]", "oneportal.cmd.help.tool");
		helpLine(source, "/oneportal help", "oneportal.cmd.help.help");
		return 1;
	}

	private static void helpLine(FabricClientCommandSource source, String command, String descriptionKey) {
		source.sendFeedback(Component.literal("  " + command + "  ").withStyle(ChatFormatting.AQUA)
			.append(Component.translatable(descriptionKey).withStyle(ChatFormatting.GRAY)));
	}

	private static int enable(FabricClientCommandSource source) {
		ToolSettings.setEnabled(true);
		source.sendFeedback(ClientMessages.info("oneportal.cmd.enable", toolName(ToolSettings.tool())));
		return 1;
	}

	private static int disable(FabricClientCommandSource source) {
		ToolSettings.setEnabled(false);
		source.sendFeedback(ClientMessages.warn("oneportal.cmd.disable"));
		return 1;
	}

	private static int toolStatus(FabricClientCommandSource source) {
		source.sendFeedback(ClientMessages.info(
			"oneportal.cmd.tool.status", toolName(ToolSettings.tool()), toolId(ToolSettings.tool()), state()
		));
		return 1;
	}

	private static int toolHand(FabricClientCommandSource source) {
		ItemStack held = source.getPlayer().getMainHandItem();
		if (held.isEmpty()) {
			source.sendError(ClientMessages.error("oneportal.cmd.tool.empty_hand"));
			return 0;
		}
		setTool(source, held.getItem());
		return 1;
	}

	private static int toolReset(FabricClientCommandSource source) {
		setTool(source, Items.BLAZE_ROD);
		return 1;
	}

	private static int toolSet(FabricClientCommandSource source, ResourceLocation id) {
		Item item = RegistryCompat.item(id);
		if (item == null || item == Items.AIR) {
			source.sendError(ClientMessages.error("oneportal.cmd.tool.invalid", id));
			return 0;
		}
		setTool(source, item);
		return 1;
	}

	private static void setTool(FabricClientCommandSource source, Item item) {
		ToolSettings.setTool(item);
		var message = ClientMessages.info("oneportal.cmd.tool.set", toolName(item), toolId(item));
		if (!ToolSettings.enabled()) {
			message.append(Component.translatable("oneportal.cmd.tool.set.disabled_suffix"));
		}
		source.sendFeedback(message);
	}

	private static String toolName(Item item) {
		return new ItemStack(item).getHoverName().getString();
	}

	private static String toolId(Item item) {
		ResourceLocation id = BuiltInRegistries.ITEM.getKey(item);
		return id == null ? "?" : id.toString();
	}

	private static Component state() {
		return Component.translatable(
			ToolSettings.enabled() ? "oneportal.state.enabled" : "oneportal.state.disabled"
		);
	}

	private static int where(FabricClientCommandSource source) {
		Target target = requireSelection(source);
		if (target == null) {
			return 0;
		}

		ClientLevel level = source.getWorld();
		if (!level.dimension().equals(target.dimension())) {
			source.sendError(ClientMessages.error(
				"oneportal.cmd.where.wrong_dimension",
				dimensionName(target.dimension()), dimensionName(level.dimension())
			));
			return 0;
		}

		PortalBox box = target.box();
		long chunkColumns = chunkColumns(box);
		if (chunkColumns > MAX_CHUNK_COLUMNS) {
			source.sendError(ClientMessages.error(
				"oneportal.cmd.where.too_large", chunkColumns, MAX_CHUNK_COLUMNS
			));
			return 0;
		}

		boolean sourceIsNether = level.dimension().equals(Level.NETHER);
		boolean sourceIsOverworld = level.dimension().equals(Level.OVERWORLD);
		if (!sourceIsNether && !sourceIsOverworld) {
			source.sendError(ClientMessages.error(
				"oneportal.cmd.where.unsupported_dimension", level.dimension().location()
			));
			return 0;
		}

		PortalScanner.Result scan = PortalScanner.scan(level, box);

		// Do not produce a misleading "only one portal" answer when part of the selection was not
		// loaded. Loading it would violate the "no extra chunk loading" rule, so refuse instead.
		if (scan.skippedChunks() > 0) {
			source.sendError(ClientMessages.error("oneportal.cmd.where.skipped", scan.skippedChunks()));
			return 0;
		}

		// The BFS touches one block outside the selection. For a portal that ends exactly at the
		// selection border this neighbour can be in an unloaded chunk even though the portal is
		// complete, so this is a warning, not a hard failure.
		if (scan.truncated()) {
			source.sendFeedback(ClientMessages.warn("oneportal.cmd.where.truncated"));
		}

		if (scan.portals().isEmpty()) {
			source.sendError(ClientMessages.error("oneportal.cmd.where.no_portals"));
			return 0;
		}

		boolean destinationIsNether = !sourceIsNether;
		// where only supports the two vanilla dimensions, so their fixed heights/scales are enough;
		// this avoids RegistryAccess API differences between exact versions.
		int destinationMinY = destinationIsNether ? 0 : -64;
		int destinationMaxY = destinationIsNether ? 127 : 319;
		double scale = sourceIsNether ? 8.0 : 0.125;
		PortalMath.SolveResult solved = PortalMath.solve(
			scan.portals(), scale, destinationIsNether, destinationMinY, destinationMaxY
		);

		Component destinationName = dimensionName(destinationIsNether ? Level.NETHER : Level.OVERWORLD);
		Component summary = Component.translatable(
			"oneportal.cmd.where.summary", scan.portals().size(), scan.portalBlocks(), destinationName
		);

		int sourceMinY = Integer.MAX_VALUE;
		int sourceMaxY = Integer.MIN_VALUE;
		Set<PortalAxis> axes = new LinkedHashSet<>();
		for (PortalBox portal : scan.portals()) {
			sourceMinY = Math.min(sourceMinY, portal.minY());
			sourceMaxY = Math.max(sourceMaxY, portal.maxY());
			if (portal.axis() != PortalAxis.UNKNOWN) {
				axes.add(portal.axis());
			}
		}
		Component axisText;
		if (axes.isEmpty()) {
			axisText = Component.translatable("oneportal.axis.unknown");
		} else if (axes.size() == 1) {
			axisText = axisName(axes.iterator().next());
		} else {
			axisText = Component.translatable("oneportal.cmd.where.axis.mixed");
		}
		source.sendFeedback(ClientMessages.info("oneportal.cmd.where.axis", axisText));
		if (axes.size() > 1) {
			source.sendFeedback(ClientMessages.warn("oneportal.cmd.where.axis.mixed.warn"));
		}

		if (!solved.feasible()) {
			source.sendFeedback(ClientMessages.info(summary));
			source.sendError(ClientMessages.error(
				"oneportal.cmd.where.infeasible",
				solved.scaledSpanX(), solved.scaledSpanZ(), solved.allowedSpan()
			));
			return 0;
		}

		source.sendFeedback(ClientMessages.info(
			"oneportal.cmd.where.recommend",
			summary,
			ClientMessages.accent("(" + solved.targetX() + ", " + solved.targetY() + ", " + solved.targetZ() + ")")
		));
		source.sendFeedback(ClientMessages.info(
			"oneportal.cmd.where.range",
			solved.rangeMinX(), solved.rangeMaxX(), solved.rangeMinZ(), solved.rangeMaxZ(), solved.radius()
		));

		if (solved.yClamped()) {
			source.sendFeedback(ClientMessages.info(
				"oneportal.cmd.where.y.clamped",
				sourceMinY, sourceMaxY, solved.targetY(),
				destinationName, destinationMinY, destinationMaxY
			));
		} else {
			source.sendFeedback(ClientMessages.info(
				"oneportal.cmd.where.y", sourceMinY, sourceMaxY, solved.targetY()
			));
		}

		if (scan.truncated()) {
			source.sendFeedback(ClientMessages.warn("oneportal.cmd.where.truncated_after"));
		}

		return 1;
	}

	private static int check(FabricClientCommandSource source) {
		Target target = requireSelection(source);
		if (target == null) {
			return 0;
		}
		PortalBox box = target.box();
		if (chunkColumns(box) > MAX_CHUNK_COLUMNS) {
			source.sendError(ClientMessages.error("oneportal.cmd.check.too_large"));
			return 0;
		}
		if (!ClientPlayNetworking.canSend(CheckRequestPayload.TYPE)) {
			source.sendError(ClientMessages.error("oneportal.cmd.check.not_installed"));
			return 0;
		}

		ClientPlayNetworking.send(new CheckRequestPayload(
			target.dimension().location(),
			box.minX(), box.minY(), box.minZ(), box.maxX(), box.maxY(), box.maxZ()
		));
		source.sendFeedback(ClientMessages.info(
			"oneportal.cmd.check.sent", dimensionName(target.dimension())
		));
		return 1;
	}

	private static int clear(FabricClientCommandSource source) {
		Selection.clear();
		source.sendFeedback(ClientMessages.info("oneportal.cmd.clear"));
		return 1;
	}

	private static Target requireSelection(FabricClientCommandSource source) {
		if (!Selection.isComplete() || Selection.dimension() == null) {
			Component disabled = ToolSettings.enabled()
				? Component.empty()
				: Component.translatable("oneportal.cmd.disabled_suffix");
			source.sendError(ClientMessages.error(
				"oneportal.cmd.no_selection", toolName(ToolSettings.tool()), disabled
			));
			return null;
		}
		PortalBox box = Selection.box();
		if (box == null) {
			source.sendError(ClientMessages.error("oneportal.cmd.invalid_selection"));
			return null;
		}
		return new Target(Selection.dimension(), box);
	}

	private static long chunkColumns(PortalBox box) {
		long columnsX = (long) (box.maxX() >> 4) - (box.minX() >> 4) + 1L;
		long columnsZ = (long) (box.maxZ() >> 4) - (box.minZ() >> 4) + 1L;
		return columnsX * columnsZ;
	}

	private static Component axisName(PortalAxis axis) {
		return switch (axis) {
			case X -> Component.translatable("oneportal.axis.x");
			case Z -> Component.translatable("oneportal.axis.z");
			case UNKNOWN -> Component.translatable("oneportal.axis.unknown");
		};
	}

	private static Component dimensionName(ResourceKey<Level> dimension) {
		if (dimension.equals(Level.OVERWORLD)) {
			return Component.translatable("oneportal.dimension.overworld");
		}
		if (dimension.equals(Level.NETHER)) {
			return Component.translatable("oneportal.dimension.nether");
		}
		return Component.literal(dimension.location().toString());
	}

	private record Target(ResourceKey<Level> dimension, PortalBox box) {
	}
}
