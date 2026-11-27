package com.example.myvisuals;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.model.ModelData;
import net.minecraft.client.model.ModelPart;
import net.minecraft.client.model.ModelPartBuilder;
import net.minecraft.client.model.ModelPartData;
import net.minecraft.client.model.ModelTransform;
import net.minecraft.client.model.TexturedModelData;
import net.minecraft.client.render.LightmapTextureManager;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.entity.feature.FeatureRenderer;
import net.minecraft.client.render.entity.feature.FeatureRendererContext;
import net.minecraft.client.render.entity.model.PlayerEntityModel;
import net.minecraft.client.render.entity.state.PlayerEntityRenderState;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.Identifier;

import java.awt.Color;

public class WingsFeature extends FeatureRenderer<PlayerEntityRenderState, PlayerEntityModel> {
	private static final Identifier TEXTURE = Identifier.of("myvisuals", "textures/wings.png");

	public static final String[] COLOR_NAMES = {"White", "Cyan", "Purple", "Red", "Gold", "Rainbow"};
	private static final int[] COLORS = {0xFFFFFFFF, 0xFF55FFFF, 0xFFAA55FF, 0xFFFF4444, 0xFFFFCC33, 0};

	public static final String[] STYLE_NAMES = {"Angel", "Dragon", "Butterfly"};

	// [styl] -> dane pior / kosci
	private static final float[][] LEN = {
			{26, 24, 21, 18, 15, 12},
			{28, 26, 22, 17},
			{24, 20, 14, 11}
	};
	private static final float[][] ANG = {
			{-0.85f, -0.55f, -0.25f, 0.05f, 0.35f, 0.65f},
			{-0.95f, -0.50f, -0.05f, 0.40f},
			{-0.70f, -0.20f, 0.45f, 0.85f}
	};
	private static final float[][] THICK = {
			{3, 3, 3, 3, 3, 3},
			{1.5f, 1.5f, 1.5f, 1.5f},
			{6, 6, 5, 5}
	};

	private static final ModelPart[] LEFT = new ModelPart[STYLE_NAMES.length];
	private static final ModelPart[] RIGHT = new ModelPart[STYLE_NAMES.length];

	public WingsFeature(FeatureRendererContext<PlayerEntityRenderState, PlayerEntityModel> context) {
		super(context);
	}

	private static void ensureModel(int style) {
		if (LEFT[style] != null) return;

		ModelData data = new ModelData();
		ModelPartData root = data.getRoot();
		float[] lens = LEN[style], angs = ANG[style], th = THICK[style];

		for (int side = -1; side <= 1; side += 2) {
			String name = side > 0 ? "left_wing" : "right_wing";
			ModelPartData wing = root.addChild(name, ModelPartBuilder.create(), ModelTransform.pivot(side * 2f, 1f, 2f));
			for (int i = 0; i < lens.length; i++) {
				float len = lens[i];
				float startX = side > 0 ? 0 : -len;
				wing.addChild("f" + i,
						ModelPartBuilder.create().uv(0, 0).cuboid(startX, 0f, 0f, len, th[i], 0.5f),
						ModelTransform.rotation(0f, 0f, angs[i] * side));
				// blona miedzy palcami smoka
				if (style == 1 && i < lens.length - 1) {
					float mid = (angs[i] + angs[i + 1]) * 0.5f;
					float ml = len * 0.8f;
					wing.addChild("m" + i,
							ModelPartBuilder.create().uv(0, 0).cuboid(side > 0 ? 0 : -ml, 0f, 0.1f, ml, 7f, 0.3f),
							ModelTransform.rotation(0f, 0f, mid * side));
				}
			}
		}
		ModelPart model = TexturedModelData.of(data, 64, 32).createModel();
		LEFT[style] = model.getChild("left_wing");
		RIGHT[style] = model.getChild("right_wing");
	}

	public static int currentColor(Config cfg) {
		if (cfg.wingColor == COLORS.length - 1) {
			float hue = (System.currentTimeMillis() % 6000L) / 6000f;
			return 0xFF000000 | (Color.HSBtoRGB(hue, 0.7f, 1f) & 0xFFFFFF);
		}
		return COLORS[Math.max(0, Math.min(cfg.wingColor, COLORS.length - 2))];
	}

	private static void animate(ModelPart wing, int style, int side, float t, float amp, float base) {
		float flap = (float) Math.sin(t);
		wing.yaw = side * -(base + amp * flap);
		wing.roll = side * 0.06f * (float) Math.sin(t * 0.5f);
		float[] angs = ANG[style];
		for (int i = 0; i < angs.length; i++) {
			// fala przechodzaca przez pioro
			float ripple = 0.10f * (float) Math.sin(t - i * 0.55f) * (1f + i * 0.2f);
			wing.getChild("f" + i).roll = (angs[i] + ripple) * side;
			if (style == 1 && i < angs.length - 1) {
				wing.getChild("m" + i).roll = ((angs[i] + angs[i + 1]) * 0.5f + ripple) * side;
			}
		}
	}

	@Override
	public void render(MatrixStack matrices, VertexConsumerProvider vertexConsumers, int light,
					   PlayerEntityRenderState state, float limbAngle, float limbDistance) {
		Config cfg = Config.get();
		if (!cfg.wingsEnabled || state.invisible) return;
		if (!(state instanceof LocalPlayerFlag flag) || !flag.myvisuals$isLocal()) return;

		int style = Math.floorMod(cfg.wingStyle, STYLE_NAMES.length);
		ensureModel(style);
		ModelPart left = LEFT[style], right = RIGHT[style];

		ClientPlayerEntity p = MinecraftClient.getInstance().player;
		boolean air = p != null && !p.isOnGround();
		boolean sneak = p != null && p.isSneaking();

		// w powietrzu: szybciej i szerzej, na ziemi: spokojne "oddychanie"
		float speed = cfg.wingSpeed * (air ? 2.2f : 0.7f);
		float amp = air ? 0.55f : 0.18f;
		float base = air ? 0.55f : (sneak ? 0.95f : 0.35f);
		float t = state.age * 0.18f * speed;

		animate(left, style, 1, t, amp, base);
		animate(right, style, -1, t, amp, base);

		int color = currentColor(cfg);
		int lightValue = cfg.wingGlow ? LightmapTextureManager.MAX_LIGHT_COORDINATE : light;

		matrices.push();
		matrices.translate(0f, sneak ? 0.12f : 0f, 0.125f);
		// unoszenie gora-dol
		matrices.translate(0f, 0.015f * (float) Math.sin(state.age * 0.1f), 0f);
		matrices.scale(cfg.wingSize, cfg.wingSize, cfg.wingSize);
		VertexConsumer vc = vertexConsumers.getBuffer(RenderLayer.getEntityCutoutNoCull(TEXTURE));
		left.render(matrices, vc, lightValue, OverlayTexture.DEFAULT_UV, color);
		right.render(matrices, vc, lightValue, OverlayTexture.DEFAULT_UV, color);
		matrices.pop();
	}
}
