package com.oneportal.client;

import com.oneportal.common.PortalBox;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.particles.DustParticleOptions;

/**
 * Minecraft 1.21.9/1.21.10 Fabric API removed the world-render events, and 26.x additionally
 * replaced the immediate-mode buffer source. A full line renderer needs a dedicated render phase;
 * until then a dotted particle outline keeps the selection visible while the contract/commands
 * remain identical. This class is only included in the legacy9 variant.
 */
public final class SelectionRenderer {
	private static final int SPAWN_INTERVAL = 4;

	private SelectionRenderer() {
	}

	public static void register() {
		ClientTickEvents.END_CLIENT_TICK.register(SelectionRenderer::tick);
	}

	private static void tick(Minecraft client) {
		LocalPlayer player = client.player;
		ClientLevel level = client.level;
		if (player == null || level == null || !Selection.matches(level.dimension())) {
			return;
		}
		if (level.getGameTime() % SPAWN_INTERVAL != 0) {
			return;
		}

		PortalBox box = Selection.displayBox();
		if (box == null) {
			return;
		}

		boolean complete = Selection.isComplete();
		DustParticleOptions dust = new DustParticleOptions(complete ? 0xFF8C19 : 0xFFE633, 1.0F);
		double x1 = box.minX();
		double y1 = box.minY();
		double z1 = box.minZ();
		double x2 = box.maxX() + 1.0;
		double y2 = box.maxY() + 1.0;
		double z2 = box.maxZ() + 1.0;

		edge(level, dust, x1, y1, z1, x2, y1, z1);
		edge(level, dust, x2, y1, z1, x2, y1, z2);
		edge(level, dust, x2, y1, z2, x1, y1, z2);
		edge(level, dust, x1, y1, z2, x1, y1, z1);
		edge(level, dust, x1, y2, z1, x2, y2, z1);
		edge(level, dust, x2, y2, z1, x2, y2, z2);
		edge(level, dust, x2, y2, z2, x1, y2, z2);
		edge(level, dust, x1, y2, z2, x1, y2, z1);
		edge(level, dust, x1, y1, z1, x1, y2, z1);
		edge(level, dust, x2, y1, z1, x2, y2, z1);
		edge(level, dust, x2, y1, z2, x2, y2, z2);
		edge(level, dust, x1, y1, z2, x1, y2, z2);
	}

	private static void edge(ClientLevel level, DustParticleOptions dust, double x1, double y1, double z1, double x2, double y2, double z2) {
		for (int i = 0; i <= 2; i++) {
			double t = i / 2.0;
			level.addParticle(dust, x1 + (x2 - x1) * t, y1 + (y2 - y1) * t, z1 + (z2 - z1) * t, 0.0, 0.0, 0.0);
		}
	}
}
