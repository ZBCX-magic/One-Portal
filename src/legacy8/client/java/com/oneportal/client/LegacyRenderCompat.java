package com.oneportal.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.oneportal.common.PortalBox;

public final class LegacyRenderCompat {
	private LegacyRenderCompat() {
	}

	public static void drawBox(PoseStack poseStack, VertexConsumer lines, PortalBox box, float red, float green, float blue) {
		PoseStack.Pose pose = poseStack.last();
		float minX = (float) box.minX();
		float minY = (float) box.minY();
		float minZ = (float) box.minZ();
		float maxX = (float) (box.maxX() + 1.0);
		float maxY = (float) (box.maxY() + 1.0);
		float maxZ = (float) (box.maxZ() + 1.0);

		line(lines, pose, minX, minY, minZ, maxX, minY, minZ, red, green, blue);
		line(lines, pose, maxX, minY, minZ, maxX, minY, maxZ, red, green, blue);
		line(lines, pose, maxX, minY, maxZ, minX, minY, maxZ, red, green, blue);
		line(lines, pose, minX, minY, maxZ, minX, minY, minZ, red, green, blue);
		line(lines, pose, minX, maxY, minZ, maxX, maxY, minZ, red, green, blue);
		line(lines, pose, maxX, maxY, minZ, maxX, maxY, maxZ, red, green, blue);
		line(lines, pose, maxX, maxY, maxZ, minX, maxY, maxZ, red, green, blue);
		line(lines, pose, minX, maxY, maxZ, minX, maxY, minZ, red, green, blue);
		line(lines, pose, minX, minY, minZ, minX, maxY, minZ, red, green, blue);
		line(lines, pose, maxX, minY, minZ, maxX, maxY, minZ, red, green, blue);
		line(lines, pose, maxX, minY, maxZ, maxX, maxY, maxZ, red, green, blue);
		line(lines, pose, minX, minY, maxZ, minX, maxY, maxZ, red, green, blue);
	}

	private static void line(
		VertexConsumer lines, PoseStack.Pose pose,
		float x1, float y1, float z1, float x2, float y2, float z2,
		float red, float green, float blue
	) {
		lines.addVertex(pose, x1, y1, z1).setColor(red, green, blue, 1.0F).setNormal(0.0F, 1.0F, 0.0F);
		lines.addVertex(pose, x2, y2, z2).setColor(red, green, blue, 1.0F).setNormal(0.0F, 1.0F, 0.0F);
	}
}
