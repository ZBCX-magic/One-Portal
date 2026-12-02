package com.oneportal.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.oneportal.common.PortalBox;
import net.minecraft.client.renderer.LevelRenderer;

public final class LegacyRenderCompat {
	private LegacyRenderCompat() {
	}

	public static void drawBox(PoseStack poseStack, VertexConsumer lines, PortalBox box, float red, float green, float blue) {
		LevelRenderer.renderLineBox(
			poseStack,
			lines,
			box.minX(), box.minY(), box.minZ(),
			box.maxX() + 1.0, box.maxY() + 1.0, box.maxZ() + 1.0,
			red, green, blue, 1.0F
		);
	}
}
