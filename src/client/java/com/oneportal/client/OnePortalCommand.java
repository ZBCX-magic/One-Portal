package com.oneportal.client;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.oneportal.common.PortalBox;
import com.oneportal.common.PortalMath;
import com.oneportal.common.PortalScanner;
import com.oneportal.net.CheckRequestPayload;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandManager;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.ResourceLocationArgument;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.dimension.BuiltinDimensionTypes;
import net.minecraft.world.level.dimension.DimensionType;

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
			"命令（/plink 同义） | 工具: " + toolName(ToolSettings.tool())
				+ (ToolSettings.enabled() ? "（启用）" : "（禁用）")
		));
		helpLine(source, "/oneportal where", "计算选区共用的目标门位置");
		helpLine(source, "/oneportal check", "双端检查是否串门（可跨维度）");
		helpLine(source, "/oneportal clear", "清除选区");
		helpLine(source, "/oneportal enable|disable", "启用/禁用选区工具（禁用后保留选区）");
		helpLine(source, "/oneportal tool [hand|reset|<物品ID>]", "查看或设置选区工具");
		helpLine(source, "/oneportal help", "显示本帮助");
		return 1;
	}

	private static void helpLine(FabricClientCommandSource source, String command, String description) {
		source.sendFeedback(Component.literal("  " + command + "  ").withStyle(ChatFormatting.AQUA)
			.append(Component.literal(description).withStyle(ChatFormatting.GRAY)));
	}

	private static int enable(FabricClientCommandSource source) {
		ToolSettings.setEnabled(true);
		source.sendFeedback(ClientMessages.info("工具已启用: " + toolName(ToolSettings.tool())));
		return 1;
	}

	private static int disable(FabricClientCommandSource source) {
		ToolSettings.setEnabled(false);
		source.sendFeedback(ClientMessages.warn("工具已禁用；现有选区保留，/oneportal enable 恢复"));
		return 1;
	}

	private static int toolStatus(FabricClientCommandSource source) {
		source.sendFeedback(ClientMessages.info(
			"工具: " + toolName(ToolSettings.tool()) + " (" + toolId(ToolSettings.tool()) + ") | "
				+ (ToolSettings.enabled() ? "启用" : "禁用")
		));
		return 1;
	}

	private static int toolHand(FabricClientCommandSource source) {
		ItemStack held = source.getPlayer().getMainHandItem();
		if (held.isEmpty()) {
			source.sendError(ClientMessages.error("主手没有物品。"));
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
		Item item = BuiltInRegistries.ITEM.get(id);
		if (item == null || item == Items.AIR) {
			source.sendError(ClientMessages.error("不是有效物品: " + id));
			return 0;
		}
		setTool(source, item);
		return 1;
	}

	private static void setTool(FabricClientCommandSource source, Item item) {
		ToolSettings.setTool(item);
		source.sendFeedback(ClientMessages.info(
			"工具已设为 " + toolName(item) + " (" + toolId(item) + ")"
				+ (ToolSettings.enabled() ? "" : "；当前禁用，/oneportal enable 启用")
		));
	}

	private static String toolName(Item item) {
		return new ItemStack(item).getHoverName().getString();
	}

	private static String toolId(Item item) {
		ResourceLocation id = BuiltInRegistries.ITEM.getKey(item);
		return id == null ? "?" : id.toString();
	}

	private static int where(FabricClientCommandSource source) {
		Target target = requireSelection(source);
		if (target == null) {
			return 0;
		}

		ClientLevel level = source.getWorld();
		if (!level.dimension().equals(target.dimension())) {
			source.sendError(ClientMessages.error(
				"选区在 " + dimensionName(target.dimension()) + "，你当前在 " + dimensionName(level.dimension())
					+ "。where 需要身处选区维度（不会跨维度强制加载区块）；可以先回该维度，"
					+ "或在双端都安装时用 /oneportal check。"
			));
			return 0;
		}

		PortalBox box = target.box();
		long chunkColumns = chunkColumns(box);
		if (chunkColumns > MAX_CHUNK_COLUMNS) {
			source.sendError(ClientMessages.error(
				"选区 XZ 范围太大（" + chunkColumns + " 个区块列），请缩小到 " + MAX_CHUNK_COLUMNS + " 个以内。"
			));
			return 0;
		}

		boolean sourceIsNether = level.dimension().equals(Level.NETHER);
		boolean sourceIsOverworld = level.dimension().equals(Level.OVERWORLD);
		if (!sourceIsNether && !sourceIsOverworld) {
			source.sendError(ClientMessages.error("只能在主世界或下界使用（当前维度: " + level.dimension().location() + "）。"));
			return 0;
		}

		PortalScanner.Result scan = PortalScanner.scan(level, box);

		// Do not produce a misleading "only one portal" answer when part of the selection was not
		// loaded. Loading it would violate the "no extra chunk loading" rule, so refuse instead.
		if (scan.skippedChunks() > 0) {
			source.sendError(ClientMessages.error(
				"选区包含未加载区块（跳过 " + scan.skippedChunks() + " 个），无法可靠计算。"
					+ "本模组不会强制加载区块，请靠近/加载这些区块后重试，或用 /oneportal check。"
			));
			return 0;
		}

		// The BFS touches one block outside the selection. For a portal that ends exactly at the
		// selection border this neighbour can be in an unloaded chunk even though the portal is
		// complete, so this is a warning, not a hard failure.
		if (scan.truncated()) {
			source.sendFeedback(ClientMessages.warn(
				"选区边缘紧邻未加载区块：如果门被选区截断，包围盒可能不完整；建议把整扇门框进来。"
			));
		}

		if (scan.portals().isEmpty()) {
			source.sendError(ClientMessages.error("选区里没有找到下界传送门方块。"));
			return 0;
		}

		boolean destinationIsNether = !sourceIsNether;
		Registry<DimensionType> dimensionTypes = level.registryAccess().registryOrThrow(Registries.DIMENSION_TYPE);
		DimensionType destinationType = dimensionTypes.getOrThrow(
			destinationIsNether ? BuiltinDimensionTypes.NETHER : BuiltinDimensionTypes.OVERWORLD
		);
		int destinationMinY = destinationType.minY();
		int destinationMaxY = destinationType.minY() + destinationType.height() - 1;
		double scale = level.dimensionType().coordinateScale() / destinationType.coordinateScale();
		PortalMath.SolveResult solved = PortalMath.solve(
			scan.portals(), scale, destinationIsNether, destinationMinY, destinationMaxY
		);

		String destinationName = destinationIsNether ? "下界" : "主世界";
		String summary = scan.portals().size() + " 个连通门（" + scan.portalBlocks() + " 方块）→ " + destinationName;

		int sourceMinY = Integer.MAX_VALUE;
		int sourceMaxY = Integer.MIN_VALUE;
		for (PortalBox portal : scan.portals()) {
			sourceMinY = Math.min(sourceMinY, portal.minY());
			sourceMaxY = Math.max(sourceMaxY, portal.maxY());
		}

		if (!solved.feasible()) {
			source.sendFeedback(ClientMessages.info(summary));
			source.sendError(ClientMessages.error(
				"无法覆盖：缩放后入口跨度 X=" + solved.scaledSpanX() + " Z=" + solved.scaledSpanZ()
					+ " > " + solved.allowedSpan() + "，请缩小选区。"
			));
			return 0;
		}

		source.sendFeedback(ClientMessages.info(summary + "，推荐 ").append(ClientMessages.accent(
			"(" + solved.targetX() + ", " + solved.targetY() + ", " + solved.targetZ() + ")"
		)));
		source.sendFeedback(ClientMessages.info(
			"允许 X[" + solved.rangeMinX() + ".." + solved.rangeMaxX()
				+ "] Z[" + solved.rangeMinZ() + ".." + solved.rangeMaxZ()
				+ "]（±" + solved.radius() + "，已按每格入口收缩）"
		));

		String yLine = "Y: 源 " + sourceMinY + ".." + sourceMaxY + " → 建议 " + solved.targetY();
		if (solved.yClamped()) {
			yLine += "（" + destinationName + "可建 " + destinationMinY + ".." + destinationMaxY
				+ "；已调整，Y 不影响链接）";
		} else {
			yLine += "（不参与链接）";
		}
		source.sendFeedback(ClientMessages.info(yLine));

		if (scan.truncated()) {
			source.sendFeedback(ClientMessages.warn("选区边缘未加载，门体可能被截断。"));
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
			source.sendError(ClientMessages.error("选区 XZ 范围太大，请缩小后再检查。"));
			return 0;
		}
		if (!ClientPlayNetworking.canSend(CheckRequestPayload.TYPE)) {
			source.sendError(ClientMessages.error(
				"服务器没有安装 OnePortal（或未注册通道），无法做双端串门检查；/oneportal where 仍可本地使用。"
			));
			return 0;
		}

		ClientPlayNetworking.send(new CheckRequestPayload(
			target.dimension().location(),
			box.minX(), box.minY(), box.minZ(), box.maxX(), box.maxY(), box.maxZ()
		));
		source.sendFeedback(ClientMessages.info(
			"已向服务端发送检查请求（源维度: " + dimensionName(target.dimension()) + "）…"
		));
		return 1;
	}

	private static int clear(FabricClientCommandSource source) {
		Selection.clear();
		source.sendFeedback(ClientMessages.info("选区已清除。"));
		return 1;
	}

	private static Target requireSelection(FabricClientCommandSource source) {
		if (!Selection.isComplete() || Selection.dimension() == null) {
			source.sendError(ClientMessages.error(
				"还没有完整选区：手持 " + toolName(ToolSettings.tool()) + " 右键=角 1，左键=角 2"
					+ (ToolSettings.enabled() ? "" : "（工具当前禁用，/oneportal enable）") + "。"
			));
			return null;
		}
		PortalBox box = Selection.box();
		if (box == null) {
			source.sendError(ClientMessages.error("选区无效。"));
			return null;
		}
		return new Target(Selection.dimension(), box);
	}

	private static long chunkColumns(PortalBox box) {
		long columnsX = (long) (box.maxX() >> 4) - (box.minX() >> 4) + 1L;
		long columnsZ = (long) (box.maxZ() >> 4) - (box.minZ() >> 4) + 1L;
		return columnsX * columnsZ;
	}

	private static String dimensionName(ResourceKey<Level> dimension) {
		if (dimension.equals(Level.OVERWORLD)) {
			return "主世界";
		}
		if (dimension.equals(Level.NETHER)) {
			return "下界";
		}
		return dimension.location().toString();
	}

	private record Target(ResourceKey<Level> dimension, PortalBox box) {
	}
}
