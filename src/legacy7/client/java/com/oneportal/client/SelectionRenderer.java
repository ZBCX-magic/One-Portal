package com.oneportal.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.oneportal.common.PortalBox;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.world.phys.Vec3;

public final class SelectionRenderer {
	private SelectionRenderer() {
	}

	public static void register() {
		WorldRenderEvents.AFTER_TRANSLUCENT.register(SelectionRenderer::render);
	}

	private static void render(WorldRenderContext context) {
		if (context.world() == null || !Selection.matches(context.world().dimension())) {
			return;
		}

		PortalBox box = Selection.displayBox();
		PoseStack poseStack = context.matrixStack();
		MultiBufferSource consumers = context.consumers();
		if (box == null || poseStack == null || consumers == null) {
			return;
		}

		Vec3 camera = context.camera().getPosition();
		VertexConsumer lines = consumers.getBuffer(RenderType.lines());

		poseStack.pushPose();
		poseStack.translate(-camera.x, -camera.y, -camera.z);
		boolean complete = Selection.isComplete();
		LegacyRenderCompat.drawBox(
			poseStack,
			lines,
			box,
			1.0F,
			complete ? 0.55F : 0.9F,
			complete ? 0.1F : 0.2F
		);
		poseStack.popPose();
	}
}
