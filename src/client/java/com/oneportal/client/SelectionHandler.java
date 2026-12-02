package com.oneportal.client;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.event.player.AttackBlockCallback;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Camera;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;
import org.lwjgl.glfw.GLFW;

/**
 * Litematica-style selection with a camera raycast.
 *
 * <p>Selection is driven by raw mouse-button polling plus two key bindings, not by the vanilla
 * use/attack events. That makes it work with free-camera mods (the camera is the ray origin) and
 * with a 512 block range instead of vanilla's ~4.5 block hand reach. The vanilla block use/attack
 * callbacks are only used to cancel the normal block interaction while a blaze rod is held.
 */
public final class SelectionHandler {
	/** Long enough to select the far corner of a 257x257 area from the opposite corner. */
	private static final double SELECTION_REACH = 512.0D;

	private static KeyMapping corner1Key;
	private static KeyMapping corner2Key;
	private static boolean lastRight;
	private static boolean lastLeft;

	private SelectionHandler() {
	}

	public static void register() {
		corner1Key = KeyBindingHelper.registerKeyBinding(new KeyMapping(
			"key.oneportal.corner1", InputConstants.Type.KEYSYM,
			GLFW.GLFW_KEY_LEFT_BRACKET, "category.oneportal"
		));
		corner2Key = KeyBindingHelper.registerKeyBinding(new KeyMapping(
			"key.oneportal.corner2", InputConstants.Type.KEYSYM,
			GLFW.GLFW_KEY_RIGHT_BRACKET, "category.oneportal"
		));

		UseBlockCallback.EVENT.register(SelectionHandler::cancelUse);
		AttackBlockCallback.EVENT.register(SelectionHandler::cancelAttack);
		ClientTickEvents.END_CLIENT_TICK.register(SelectionHandler::tick);
	}

	private static InteractionResult cancelUse(Player player, Level level, InteractionHand hand, BlockHitResult hitResult) {
		if (!(level instanceof ClientLevel) || !(player instanceof LocalPlayer localPlayer)) {
			return InteractionResult.PASS;
		}
		if (hand != InteractionHand.MAIN_HAND || !localPlayer.getMainHandItem().is(Items.BLAZE_ROD)) {
			return InteractionResult.PASS;
		}
		return InteractionResult.FAIL;
	}

	private static InteractionResult cancelAttack(
		Player player, Level level, InteractionHand hand, BlockPos pos, Direction direction
	) {
		if (!(level instanceof ClientLevel) || !(player instanceof LocalPlayer localPlayer)) {
			return InteractionResult.PASS;
		}
		if (hand != InteractionHand.MAIN_HAND || !localPlayer.getMainHandItem().is(Items.BLAZE_ROD)) {
			return InteractionResult.PASS;
		}
		return InteractionResult.FAIL;
	}

	private static void tick(Minecraft client) {
		LocalPlayer player = client.player;
		ClientLevel level = client.level;
		boolean active = player != null && level != null && client.screen == null
			&& player.getMainHandItem().is(Items.BLAZE_ROD);

		// Read the raw GLFW button state instead of MouseHandler#isXxxPressed: free-camera /
		// input mods may cancel MouseHandler.onPress before it updates those fields.
		long window = client.getWindow().getWindow();
		boolean right = active && GLFW.glfwGetMouseButton(window, GLFW.GLFW_MOUSE_BUTTON_RIGHT) == GLFW.GLFW_PRESS;
		boolean left = active && GLFW.glfwGetMouseButton(window, GLFW.GLFW_MOUSE_BUTTON_LEFT) == GLFW.GLFW_PRESS;
		if (right && !lastRight) {
			if (player.isShiftKeyDown()) {
				Selection.clear();
				bar(player, "选区已清除");
			} else {
				select(client, player, level, 1);
			}
		}
		if (left && !lastLeft) {
			select(client, player, level, 2);
		}
		lastRight = right;
		lastLeft = left;

		if (player != null && level != null && client.screen == null
			&& player.getMainHandItem().is(Items.BLAZE_ROD)) {
			while (corner1Key.consumeClick()) {
				select(client, player, level, 1);
			}
			while (corner2Key.consumeClick()) {
				select(client, player, level, 2);
			}
		}
	}

	private static void select(Minecraft client, LocalPlayer player, ClientLevel level, int corner) {
		BlockPos pos = raycast(client, player, level);
		if (pos == null) {
			bar(player, "未瞄准方块（范围 " + (int) SELECTION_REACH + "）");
			return;
		}

		if (corner == 1) {
			Selection.start(level.dimension(), pos);
			bar(player, "角1 " + format(pos) + " | 左键/] 角2");
		} else if (!Selection.hasFirst() || !Selection.matches(level.dimension())) {
			bar(player, "先右键/[ 角1");
		} else {
			Selection.finish(pos);
			bar(player, "已选 " + format(Selection.first()) + " ~ " + format(pos) + " | /plink where");
		}
	}

	private static BlockPos raycast(Minecraft client, LocalPlayer player, ClientLevel level) {
		Camera camera = client.gameRenderer.getMainCamera();
		Vec3 from = camera.getPosition();
		Vector3f look = camera.getLookVector();
		Vec3 to = from.add(look.x * SELECTION_REACH, look.y * SELECTION_REACH, look.z * SELECTION_REACH);
		BlockHitResult hit = level.clip(new ClipContext(
			from, to, ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE, player
		));
		return hit.getType() == HitResult.Type.MISS ? null : hit.getBlockPos().immutable();
	}

	private static void bar(LocalPlayer player, String text) {
		player.displayClientMessage(
			Component.literal("[OnePortal] ").withStyle(ChatFormatting.GOLD)
				.append(Component.literal(text).withStyle(ChatFormatting.WHITE)),
			true
		);
	}

	static String format(BlockPos pos) {
		if (pos == null) {
			return "?";
		}
		return "(" + pos.getX() + ", " + pos.getY() + ", " + pos.getZ() + ")";
	}
}
