package com.oneportal.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.oneportal.common.PortalBox;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.world.phys.Vec3;

public final class SelectionRenderer {
	private SelectionRenderer() {
	}

	public static void register() {
		WorldRenderEvents.END_MAIN.register(SelectionRenderer::render);
	}

	private static void render(WorldRenderContext context) {
		Minecraft client = Minecraft.getInstance();
		ClientLevel world = client.level;
		if (world == null || !Selection.matches(world.dimension())) {
			return;
		}

		PortalBox box = Selection.displayBox();
		PoseStack poseStack = context.matrices();
		MultiBufferSource consumers = context.consumers();
		if (box == null || poseStack == null || consumers == null) {
			return;
		}

		Vec3 camera = CameraCompat.mainCamera(client).position();
		VertexConsumer lines = consumers.getBuffer(RenderTypes.lines());
		boolean complete = Selection.isComplete();
		float red = 1.0F;
		float green = complete ? 0.55F : 0.9F;
		float blue = complete ? 0.1F : 0.2F;

		poseStack.pushPose();
		poseStack.translate(-camera.x, -camera.y, -camera.z);
		drawBox(poseStack, lines, box, red, green, blue);
		poseStack.popPose();
	}

	private static void drawBox(PoseStack poseStack, VertexConsumer lines, PortalBox box, float red, float green, float blue) {
		PoseStack.Pose pose = poseStack.last();
		float minX = (float) box.minX();
		float minY = (float) box.minY();
		float minZ = (float) box.minZ();
		float maxX = (float) (box.maxX() + 1.0);
		float maxY = (float) (box.maxY() + 1.0);
		float maxZ = (float) (box.maxZ() + 1.0);

		line(lines, pose, minX, minY, minZ, maxX, minY, minZ, red, green, blue, 0.0F, -1.0F, 0.0F);
		line(lines, pose, maxX, minY, minZ, maxX, minY, maxZ, red, green, blue, 1.0F, 0.0F, 0.0F);
		line(lines, pose, maxX, minY, maxZ, minX, minY, maxZ, red, green, blue, 0.0F, -1.0F, 0.0F);
		line(lines, pose, minX, minY, maxZ, minX, minY, minZ, red, green, blue, -1.0F, 0.0F, 0.0F);
		line(lines, pose, minX, maxY, minZ, maxX, maxY, minZ, red, green, blue, 0.0F, 1.0F, 0.0F);
		line(lines, pose, maxX, maxY, minZ, maxX, maxY, maxZ, red, green, blue, 1.0F, 0.0F, 0.0F);
		line(lines, pose, maxX, maxY, maxZ, minX, maxY, maxZ, red, green, blue, 0.0F, 1.0F, 0.0F);
		line(lines, pose, minX, maxY, maxZ, minX, maxY, minZ, red, green, blue, -1.0F, 0.0F, 0.0F);
		line(lines, pose, minX, minY, minZ, minX, maxY, minZ, red, green, blue, 0.0F, 0.0F, -1.0F);
		line(lines, pose, maxX, minY, minZ, maxX, maxY, minZ, red, green, blue, 0.0F, 0.0F, -1.0F);
		line(lines, pose, maxX, minY, maxZ, maxX, maxY, maxZ, red, green, blue, 0.0F, 0.0F, 1.0F);
		line(lines, pose, minX, minY, maxZ, minX, maxY, maxZ, red, green, blue, 0.0F, 0.0F, 1.0F);
	}

	private static void line(
		VertexConsumer lines, PoseStack.Pose pose,
		float x1, float y1, float z1, float x2, float y2, float z2,
		float red, float green, float blue, float nx, float ny, float nz
	) {
		lines.addVertex(pose, x1, y1, z1).setColor(red, green, blue, 1.0F).setNormal(nx, ny, nz);
		lines.addVertex(pose, x2, y2, z2).setColor(red, green, blue, 1.0F).setNormal(nx, ny, nz);
	}
}
