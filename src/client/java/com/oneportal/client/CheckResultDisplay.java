package com.oneportal.client;

import com.oneportal.net.CheckResponsePayload;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;

/** Formats the server's answer in chat. */
public final class CheckResultDisplay {
	private static final int MAX_LINES = 4;

	private CheckResultDisplay() {
	}

	public static void handle(Minecraft client, CheckResponsePayload payload) {
		LocalPlayer player = client.player;
		if (player == null) {
			return;
		}

		switch (payload.status()) {
			case CheckResponsePayload.STATUS_NO_PORTALS -> {
				send(player, ClientMessages.error("选区里没有门 POI。"));
				return;
			}
			case CheckResponsePayload.STATUS_TOO_LARGE -> {
				send(player, ClientMessages.error("选区太大（服务端上限 512）。"));
				return;
			}
			case CheckResponsePayload.STATUS_WRONG_DIMENSION -> {
				send(player, ClientMessages.error("只支持主世界/下界。"));
				return;
			}
			case CheckResponsePayload.STATUS_NO_TARGET_LEVEL -> {
				send(player, ClientMessages.error("服务端没有目标维度。"));
				return;
			}
			case CheckResponsePayload.STATUS_INTERNAL_ERROR -> {
				send(player, ClientMessages.error("服务端内部错误。"));
				return;
			}
			default -> {
				// STATUS_OK
			}
		}

		boolean hasMissing = false;
		boolean hasAmbiguous = false;
		for (CheckResponsePayload.Entry entry : payload.entries()) {
			hasMissing |= !entry.hasTarget();
			hasAmbiguous |= entry.ambiguous();
		}

		send(player, ClientMessages.info(
			"检查: " + payload.sourcePortalCount() + " 门（" + payload.sourceBlockCount()
				+ " 方块）→ " + payload.distinctTargets() + " 个目标"
				+ (payload.truncated() ? "（截断）" : "")
		));

		List<CheckResponsePayload.Entry> entries = payload.entries();
		for (int i = 0; i < Math.min(entries.size(), MAX_LINES); i++) {
			CheckResponsePayload.Entry entry = entries.get(i);
			String source = "(" + entry.srcX() + "," + entry.srcY() + "," + entry.srcZ() + ")";
			String line;
			if (entry.hasTarget()) {
				line = "#" + (i + 1) + " " + source + " → ("
					+ entry.dstX() + "," + entry.dstY() + "," + entry.dstZ() + ")";
				int yDelta = entry.dstY() - entry.srcY();
				if (Math.abs(yDelta) > 16) {
					line += " Y差" + yDelta;
				}
			} else {
				line = "#" + (i + 1) + " " + source + " → 新建";
			}
			if (entry.ambiguous()) {
				line += " ⚠";
			}
			send(player, Component.literal(line).withStyle(entry.hasTarget() ? ChatFormatting.GRAY : ChatFormatting.RED));
		}
		if (payload.distinctTargets() == 0) {
			send(player, ClientMessages.error("❌ 都没有目标门，会各自新建"));
		} else if (payload.distinctTargets() == 1 && !hasMissing && !hasAmbiguous) {
			send(player, ClientMessages.info("✅ 都对应同一个目标门"));
		} else if (payload.distinctTargets() == 1) {
			send(player, ClientMessages.warn("⚠ 同一目标门，但有门会新建/不稳定"));
		} else {
			send(player, ClientMessages.error("❌ 串门: " + payload.distinctTargets() + " 个目标门"));
		}

	}

	private static void send(LocalPlayer player, Component component) {
		player.displayClientMessage(component, false);
	}
}
