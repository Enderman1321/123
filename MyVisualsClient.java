package com.example.myvisuals;

import com.example.myvisuals.gui.MyVisualsScreen;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.fabricmc.fabric.api.client.rendering.v1.LivingEntityFeatureRendererRegistrationCallback;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.render.entity.PlayerEntityRenderer;
import net.minecraft.client.util.InputUtil;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Identifier;
import org.lwjgl.glfw.GLFW;

public class MyVisualsClient implements ClientModInitializer {
	private static final Identifier[] CAPES = {
			Identifier.of("myvisuals", "textures/cape0.png"),
			Identifier.of("myvisuals", "textures/cape1.png"),
			Identifier.of("myvisuals", "textures/cape2.png"),
			Identifier.of("myvisuals", "textures/cape3.png")
	};

	private static int kills = 0;
	private static Entity target = null;
	private static long targetUntil = 0;
	private static KeyBinding menuKey;

	public static Identifier capeTexture(int style) {
		return CAPES[Math.floorMod(style, CAPES.length)];
	}

	@Override
	public void onInitializeClient() {
		Config.load();

		// jedyny klawisz: otwiera menu (RIGHT SHIFT, do zmiany w sterowaniu)
		menuKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
				"key.myvisuals.open_menu", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_RIGHT_SHIFT, "category.myvisuals"));

		// skrzydla
		LivingEntityFeatureRendererRegistrationCallback.EVENT.register((entityType, entityRenderer, registrationHelper, context) -> {
			if (entityRenderer instanceof PlayerEntityRenderer playerRenderer) {
				registrationHelper.register(new WingsFeature(playerRenderer));
			}
		});

		// zapamietaj, kogo bijesz
		AttackEntityCallback.EVENT.register((player, world, hand, entity, hit) -> {
			if (world.isClient && entity instanceof LivingEntity) {
				target = entity;
				targetUntil = System.currentTimeMillis() + 4000;
			}
			return ActionResult.PASS;
		});

		ClientTickEvents.END_CLIENT_TICK.register(client -> {
			while (menuKey.wasPressed()) {
				if (client.currentScreen == null) client.setScreen(new MyVisualsScreen());
			}
			tickKillDetection(client);
			tickTrail(client);
		});

		HudRenderCallback.EVENT.register((context, tickCounter) -> {
			MinecraftClient client = MinecraftClient.getInstance();
			Config c = Config.get();
			if (!c.hudEnabled || client.player == null || client.options.hudHidden) return;

			float hue = (System.currentTimeMillis() % 5000L) / 5000f;
			int accent = 0xFF000000 | (java.awt.Color.HSBtoRGB(hue, 0.55f, 1f) & 0xFFFFFF);
			int x = 6, y = 6, white = 0xFFFFFFFF;
			if (c.hudWatermark) {
				context.drawTextWithShadow(client.textRenderer, "My Visuals [RShift]", x, y, accent);
				y += 11;
			}
			if (c.hudFps) {
				context.drawTextWithShadow(client.textRenderer, "FPS: " + client.getCurrentFps(), x, y, white);
				y += 11;
			}
			if (c.hudCoords) {
				context.drawTextWithShadow(client.textRenderer,
						String.format("XYZ: %d %d %d", client.player.getBlockX(), client.player.getBlockY(), client.player.getBlockZ()),
						x, y, white);
				y += 11;
			}
			if (c.hudKills) {
				context.drawTextWithShadow(client.textRenderer, "Kills: " + kills, x, y, 0xFFFF5555);
			}

			if (c.hudArrayList) {
				java.util.List<String> names = new java.util.ArrayList<>();
				if (c.killEffectEnabled) names.add("Kill FX [" + KillEffect.byName(c.killEffect).displayName + "]");
				if (c.capeEnabled) names.add("Cape");
				if (c.wingsEnabled) names.add("Wings [" + WingsFeature.STYLE_NAMES[c.wingStyle % WingsFeature.STYLE_NAMES.length] + "]");
				names.sort((a, b) -> client.textRenderer.getWidth(b) - client.textRenderer.getWidth(a));
				int ay = 4, sw = context.getScaledWindowWidth();
				for (String n : names) {
					int w = client.textRenderer.getWidth(n);
					context.fill(sw - w - 7, ay - 1, sw - 3, ay + 10, 0x80000000);
					context.fill(sw - 3, ay - 1, sw - 1, ay + 10, accent);
					context.drawTextWithShadow(client.textRenderer, n, sw - w - 5, ay, accent);
					ay += 11;
				}
			}
		});
	}

	private static void tickTrail(MinecraftClient client) {
		Config c = Config.get();
		if (!c.wingsEnabled || !c.wingTrail || client.player == null || client.world == null) return;
		var p = client.player;
		if (p.isOnGround() && p.getVelocity().horizontalLengthSquared() < 0.001) return;
		double yaw = Math.toRadians(p.getYaw());
		double bx = p.getX() + Math.sin(yaw) * 0.35, bz = p.getZ() - Math.cos(yaw) * 0.35;
		var r = client.world.getRandom();
		int col = WingsFeature.currentColor(c);
		for (int side = -1; side <= 1; side += 2) {
			double ox = Math.cos(yaw) * 0.5 * side * c.wingSize, oz = Math.sin(yaw) * 0.5 * side * c.wingSize;
			client.world.addParticle(new net.minecraft.particle.DustParticleEffect(col & 0xFFFFFF, 1.0f),
					bx + ox * 2.2 + (r.nextDouble() - 0.5) * 0.3, p.getY() + 1.1 + r.nextDouble() * 0.6,
					bz + oz * 2.2 + (r.nextDouble() - 0.5) * 0.3, 0, 0.01, 0);
		}
	}

	private static void tickKillDetection(MinecraftClient client) {
		if (target == null || client.world == null) return;
		if (System.currentTimeMillis() > targetUntil) {
			target = null;
			return;
		}

		boolean dead = false;
		if (target instanceof LivingEntity living && (living.isDead() || living.getHealth() <= 0)) {
			dead = true;
		} else if (target.isRemoved() && target.getRemovalReason() == Entity.RemovalReason.KILLED) {
			dead = true;
		}

		if (dead) {
			Config c = Config.get();
			if (c.killEffectEnabled) {
				KillEffect.byName(c.killEffect).play(client.world, target.getX(), target.getY(), target.getZ());
			}
			kills++;
			target = null;
		}
	}
}
