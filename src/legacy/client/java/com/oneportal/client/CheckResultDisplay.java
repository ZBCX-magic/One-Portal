package com.oneportal.client;

import com.oneportal.net.CheckResponsePayload;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;

/** Formats the server's answer in chat. */
public final class CheckResultDisplay {
	private static boolean detailed;

	private CheckResultDisplay() {
	}

	/** Set by the command before sending a request; read when the response arrives. */
	public static void setDetailed(boolean value) {
		detailed = value;
	}

	public static void handle(Minecraft client, CheckResponsePayload payload) {
		boolean showEntries = detailed;
		detailed = false;
		LocalPlayer player = client.player;
		if (player == null) {
			return;
		}

		switch (payload.status()) {
			case CheckResponsePayload.STATUS_NO_PORTALS -> {
				send(player, ClientMessages.error("oneportal.check.no_portals"));
				return;
			}
			case CheckResponsePayload.STATUS_TOO_LARGE -> {
				send(player, ClientMessages.error("oneportal.check.too_large"));
				return;
			}
			case CheckResponsePayload.STATUS_WRONG_DIMENSION -> {
				send(player, ClientMessages.error("oneportal.check.wrong_dimension"));
				return;
			}
			case CheckResponsePayload.STATUS_NO_TARGET_LEVEL -> {
				send(player, ClientMessages.error("oneportal.check.no_target_level"));
				return;
			}
			case CheckResponsePayload.STATUS_INTERNAL_ERROR -> {
				send(player, ClientMessages.error("oneportal.check.internal"));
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

		Component header = Component.translatable(
			"oneportal.check.header",
			payload.sourcePortalCount(), payload.sourceBlockCount(), payload.distinctTargets()
		);
		if (payload.truncated()) {
			header = header.copy().append(Component.translatable("oneportal.check.truncated_suffix"));
		}
		send(player, ClientMessages.info(header));

		if (showEntries) {
			List<CheckResponsePayload.Entry> entries = payload.entries();
			for (int i = 0; i < entries.size(); i++) {
				CheckResponsePayload.Entry entry = entries.get(i);
			Component source = Component.literal("(" + entry.srcX() + "," + entry.srcY() + "," + entry.srcZ() + ")");
			Component line;
			if (entry.hasTarget()) {
				Component destination = Component.literal(
					"(" + entry.dstX() + "," + entry.dstY() + "," + entry.dstZ() + ")"
				);
				line = Component.translatable("oneportal.check.entry", i + 1, source, destination);
				int yDelta = entry.dstY() - entry.srcY();
				if (Math.abs(yDelta) > 16) {
					line = line.copy().append(Component.translatable("oneportal.check.y_delta", yDelta));
				}
			} else {
				line = Component.translatable("oneportal.check.entry.new", i + 1, source);
			}
			if (entry.ambiguous()) {
				line = line.copy().append(Component.literal(" ⚠"));
			}
				send(player, line.copy().withStyle(entry.hasTarget() ? ChatFormatting.GRAY : ChatFormatting.RED));
			}
		}

		if (!payload.extraTargets().isEmpty()) {
			if (payload.keepTarget() != null) {
				send(player, ClientMessages.info("oneportal.check.keep.target", Component.literal(payload.keepTarget().format())));
			}
			send(player, ClientMessages.warn("oneportal.check.remove.targets", formatBoxes(payload.extraTargets())));
		}

		if (payload.distinctTargets() == 0) {
			send(player, ClientMessages.error("oneportal.check.verdict.none"));
		} else if (payload.distinctTargets() == 1 && !hasMissing && !hasAmbiguous) {
			send(player, ClientMessages.info("oneportal.check.verdict.same"));
		} else if (payload.distinctTargets() == 1) {
			send(player, ClientMessages.warn("oneportal.check.verdict.partial"));
		} else {
			send(player, ClientMessages.error("oneportal.check.verdict.multi", payload.distinctTargets()));
		}

		if (ToolSettings.showNote()) {
			send(player, ClientMessages.warn("oneportal.entity_hint"));
		}
	}


	private static Component formatBoxes(List<CheckResponsePayload.Box> boxes) {
		StringBuilder text = new StringBuilder();
		int shown = Math.min(4, boxes.size());
		for (int i = 0; i < shown; i++) {
			if (i > 0) {
				text.append(", ");
			}
			text.append(boxes.get(i).format());
		}
		if (boxes.size() > shown) {
			text.append(" +").append(boxes.size() - shown);
		}
		return Component.literal(text.toString());
	}

	private static void send(LocalPlayer player, Component component) {
		player.displayClientMessage(component, false);
	}
}
