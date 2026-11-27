package com.example.myvisuals.gui;

import com.example.myvisuals.Config;
import com.example.myvisuals.KillEffect;
import com.example.myvisuals.WingsFeature;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;

import java.awt.Color;
import java.util.ArrayList;
import java.util.List;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.Supplier;

/**
 * Jedno menu (ClickGUI): panele z modulami.
 * LPM na module = wlacz/wylacz, PPM = rozwin ustawienia. Panele mozna przeciagac za naglowek.
 */
public class MyVisualsScreen extends Screen {
	private static final String[] CAPE_NAMES = {"Nebula", "Crimson", "Forest", "Sunset"};
	private static final int PW = 112, HEAD = 18, MOD_H = 16, ROW_H = 14, GAP = 6;

	// pozycje paneli zapamietane na czas sesji
	private static int[] px = null, py = null;
	private static boolean[][] openState = new boolean[4][8];

	// ---------- model ----------
	private abstract static class Row {
		final String label;
		Row(String label) { this.label = label; }
		abstract String value();
	}

	private static class BoolRow extends Row {
		final BooleanSupplier get; final Consumer<Boolean> set;
		BoolRow(String l, BooleanSupplier g, Consumer<Boolean> s) { super(l); get = g; set = s; }
		String value() { return get.getAsBoolean() ? "ON" : "OFF"; }
	}

	private static class CycleRow extends Row {
		final Supplier<String> get; final Runnable next;
		CycleRow(String l, Supplier<String> g, Runnable n) { super(l); get = g; next = n; }
		String value() { return get.get(); }
	}

	private static class SliderRow extends Row {
		final float min, max; final Supplier<Float> get; final Consumer<Float> set;
		SliderRow(String l, float mn, float mx, Supplier<Float> g, Consumer<Float> s) { super(l); min = mn; max = mx; get = g; set = s; }
		String value() { return String.format("%.2f", get.get()); }
	}

	private static class ActionRow extends Row {
		final Runnable run;
		ActionRow(String l, Runnable r) { super(l); run = r; }
		String value() { return ">"; }
	}

	private static class Module {
		final String name; final BooleanSupplier get; final Consumer<Boolean> set; final List<Row> rows = new ArrayList<>();
		boolean open; float anim;
		Module(String n, BooleanSupplier g, Consumer<Boolean> s) { name = n; get = g; set = s; }
		Module row(Row r) { rows.add(r); return this; }
	}

	private static class Panel {
		final String title; final List<Module> mods = new ArrayList<>();
		Panel(String t) { title = t; }
	}

	// obszary klikalne (zapisywane podczas rysowania)
	private static class Hit {
		int x, y, w, h; Object target; Panel panel;
		boolean in(double mx, double my) { return mx >= x && mx < x + w && my >= y && my < y + h; }
	}

	private final List<Panel> panels = new ArrayList<>();
	private final List<Hit> hits = new ArrayList<>();
	private Panel dragPanel; private int dragDx, dragDy;
	private SliderRow dragSlider; private int sliderX, sliderW;
	private long lastNano = System.nanoTime();
	private final long openNano = System.nanoTime();

	public MyVisualsScreen() {
		super(Text.literal("My Visuals"));
		buildModel();
	}

	private void buildModel() {
		Config c = Config.get();

		Panel hud = new Panel("HUD");
		hud.mods.add(new Module("HUD", () -> c.hudEnabled, v -> c.hudEnabled = v)
				.row(new BoolRow("FPS", () -> c.hudFps, v -> c.hudFps = v))
				.row(new BoolRow("Coordinates", () -> c.hudCoords, v -> c.hudCoords = v))
				.row(new BoolRow("Kills", () -> c.hudKills, v -> c.hudKills = v))
				.row(new BoolRow("Watermark", () -> c.hudWatermark, v -> c.hudWatermark = v)));
		hud.mods.add(new Module("ArrayList", () -> c.hudArrayList, v -> c.hudArrayList = v));

		Panel combat = new Panel("Combat");
		combat.mods.add(new Module("Kill Effects", () -> c.killEffectEnabled, v -> c.killEffectEnabled = v)
				.row(new CycleRow("Effect", () -> KillEffect.byName(c.killEffect).displayName,
						() -> c.killEffect = KillEffect.byName(c.killEffect).next().name()))
				.row(new ActionRow("Test effect", () -> {
					MinecraftClient mc = MinecraftClient.getInstance();
					if (mc.player != null && mc.world != null) {
						KillEffect.byName(c.killEffect).play(mc.world, mc.player.getX(), mc.player.getY(), mc.player.getZ() + 2);
					}
				})));

		Panel cosm = new Panel("Cosmetics");
		cosm.mods.add(new Module("Cape", () -> c.capeEnabled, v -> c.capeEnabled = v)
				.row(new CycleRow("Style", () -> CAPE_NAMES[c.capeStyle % CAPE_NAMES.length],
						() -> c.capeStyle = (c.capeStyle + 1) % CAPE_NAMES.length)));

		Panel wings = new Panel("Wings");
		wings.mods.add(new Module("Wings", () -> c.wingsEnabled, v -> c.wingsEnabled = v)
				.row(new CycleRow("Style", () -> WingsFeature.STYLE_NAMES[c.wingStyle % WingsFeature.STYLE_NAMES.length],
						() -> c.wingStyle = (c.wingStyle + 1) % WingsFeature.STYLE_NAMES.length))
				.row(new CycleRow("Color", () -> WingsFeature.COLOR_NAMES[c.wingColor % WingsFeature.COLOR_NAMES.length],
						() -> c.wingColor = (c.wingColor + 1) % WingsFeature.COLOR_NAMES.length))
				.row(new SliderRow("Size", 0.5f, 2.0f, () -> c.wingSize, v -> c.wingSize = v))
				.row(new SliderRow("Flap speed", 0.2f, 3.0f, () -> c.wingSpeed, v -> c.wingSpeed = v))
				.row(new BoolRow("Glow", () -> c.wingGlow, v -> c.wingGlow = v))
				.row(new BoolRow("Trail", () -> c.wingTrail, v -> c.wingTrail = v)));

		panels.add(hud);
		panels.add(combat);
		panels.add(cosm);
		panels.add(wings);

		for (int i = 0; i < panels.size(); i++) {
			List<Module> ms = panels.get(i).mods;
			for (int j = 0; j < ms.size(); j++) {
				Module m = ms.get(j);
				m.open = openState[i][j];
				m.anim = m.open ? 1f : 0f;
			}
		}
	}

	@Override
	protected void init() {
		if (px == null) {
			int total = panels.size() * PW + (panels.size() - 1) * GAP;
			int start = (width - total) / 2;
			px = new int[panels.size()];
			py = new int[panels.size()];
			for (int i = 0; i < panels.size(); i++) {
				px[i] = start + i * (PW + GAP);
				py[i] = 30;
			}
		}
	}

	private static int accent() {
		float hue = (System.currentTimeMillis() % 5000L) / 5000f;
		return 0xFF000000 | (Color.HSBtoRGB(hue, 0.55f, 1f) & 0xFFFFFF);
	}

	private static int withAlpha(int argb, float a) {
		int al = (int) (((argb >>> 24) & 0xFF) * Math.max(0f, Math.min(1f, a)));
		return (al << 24) | (argb & 0xFFFFFF);
	}

	@Override
	public void renderBackground(DrawContext context, int mouseX, int mouseY, float delta) {
		// bez blura
	}

	@Override
	public void render(DrawContext ctx, int mx, int my, float delta) {
		long now = System.nanoTime();
		float dt = Math.min(0.1f, (now - lastNano) / 1_000_000_000f);
		lastNano = now;
		float intro = Math.min(1f, (now - openNano) / 250_000_000f);
		intro = 1f - (1f - intro) * (1f - intro);

		ctx.fill(0, 0, width, height, withAlpha(0xAA000000, intro));
		hits.clear();
		int acc = accent();

		for (int i = 0; i < panels.size(); i++) {
			Panel p = panels.get(i);
			int oi = originalIndex(p);
			int x = px[oi], y = py[oi] + (int) ((1f - intro) * -24);
			int cy = y + HEAD;

			// glowna wysokosc
			float total = 0;
			for (Module m : p.mods) {
				m.anim += ((m.open ? 1f : 0f) - m.anim) * Math.min(1f, dt * 14f);
				total += MOD_H + m.rows.size() * ROW_H * m.anim;
			}
			int bodyH = (int) Math.ceil(total);

			// tlo + ramka
			ctx.fill(x - 1, y - 1, x + PW + 1, y + HEAD + bodyH + 1, withAlpha(0xFF000000, intro));
			ctx.fill(x, y, x + PW, y + HEAD, withAlpha(0xFF14141C, intro));
			ctx.fill(x, y + HEAD - 2, x + PW, y + HEAD, withAlpha(acc, intro));
			ctx.fill(x, y + HEAD, x + PW, y + HEAD + bodyH, withAlpha(0xF0101016, intro));
			ctx.drawTextWithShadow(textRenderer, p.title, x + 6, y + 5, withAlpha(0xFFFFFFFF, intro));

			Hit hh = new Hit();
			hh.x = x; hh.y = y; hh.w = PW; hh.h = HEAD; hh.target = p; hh.panel = p;
			hits.add(hh);

			for (Module m : p.mods) {
				boolean on = m.get.getAsBoolean();
				boolean hover = mx >= x && mx < x + PW && my >= cy && my < cy + MOD_H;
				if (on) ctx.fill(x, cy, x + PW, cy + MOD_H, withAlpha((acc & 0xFFFFFF) | 0x38000000, intro));
				if (hover) ctx.fill(x, cy, x + PW, cy + MOD_H, 0x22FFFFFF);
				if (on) ctx.fill(x, cy, x + 2, cy + MOD_H, acc);
				ctx.drawTextWithShadow(textRenderer, m.name, x + 7, cy + 4, on ? 0xFFFFFFFF : 0xFF9A9AA8);
				if (!m.rows.isEmpty()) {
					String arrow = m.open ? "v" : ">";
					ctx.drawTextWithShadow(textRenderer, arrow, x + PW - 10, cy + 4, 0xFF777788);
				}
				Hit mh = new Hit();
				mh.x = x; mh.y = cy; mh.w = PW; mh.h = MOD_H; mh.target = m; mh.panel = p;
				hits.add(mh);
				cy += MOD_H;

				if (m.anim > 0.01f && !m.rows.isEmpty()) {
					int visH = (int) (m.rows.size() * ROW_H * m.anim);
					ctx.enableScissor(x, cy, x + PW, cy + visH);
					int ry = cy - (int) (m.rows.size() * ROW_H * (1f - m.anim));
					for (Row r : m.rows) {
						drawRow(ctx, r, x, ry, mx, my, acc, m.anim);
						if (m.anim > 0.95f) {
							Hit rh = new Hit();
							rh.x = x; rh.y = ry; rh.w = PW; rh.h = ROW_H; rh.target = r; rh.panel = p;
							hits.add(rh);
						}
						ry += ROW_H;
					}
					ctx.disableScissor();
					cy += visH;
				}
			}
		}

		ctx.drawCenteredTextWithShadow(textRenderer, "LMB: toggle   RMB: settings   drag header: move   ESC: close",
				width / 2, height - 14, 0xFF8888AA);
	}

	private void drawRow(DrawContext ctx, Row r, int x, int y, int mx, int my, int acc, float a) {
		boolean hover = mx >= x && mx < x + PW && my >= y && my < y + ROW_H;
		ctx.fill(x, y, x + PW, y + ROW_H, hover ? 0x30FFFFFF : 0x18FFFFFF);
		if (r instanceof SliderRow s) {
			float frac = (s.get.get() - s.min) / (s.max - s.min);
			ctx.fill(x + 4, y + ROW_H - 3, x + PW - 4, y + ROW_H - 1, 0xFF30303C);
			ctx.fill(x + 4, y + ROW_H - 3, x + 4 + (int) ((PW - 8) * frac), y + ROW_H - 1, acc);
			ctx.drawTextWithShadow(textRenderer, r.label, x + 7, y + 1, 0xFFCCCCCC);
			int vw = textRenderer.getWidth(r.value());
			ctx.drawTextWithShadow(textRenderer, r.value(), x + PW - vw - 6, y + 1, 0xFFFFFFFF);
			return;
		}
		int col = 0xFFFFFFFF;
		if (r instanceof BoolRow b) col = b.get.getAsBoolean() ? 0xFF55FF55 : 0xFFFF5555;
		ctx.drawTextWithShadow(textRenderer, r.label, x + 7, y + 3, 0xFFCCCCCC);
		int vw = textRenderer.getWidth(r.value());
		ctx.drawTextWithShadow(textRenderer, r.value(), x + PW - vw - 6, y + 3, col);
	}

	private void setSlider(SliderRow s, double mx, int x, int w) {
		double f = Math.max(0, Math.min(1, (mx - (x + 4)) / (double) (w - 8)));
		s.set.accept(s.min + (float) f * (s.max - s.min));
	}

	@Override
	public boolean mouseClicked(double mx, double my, int button) {
		for (int i = hits.size() - 1; i >= 0; i--) {
			Hit h = hits.get(i);
			if (!h.in(mx, my)) continue;
			Object t = h.target;
			if (t instanceof Panel p) {
				if (button == 0) {
					dragPanel = p;
					int idx = originalIndex(p);
					dragDx = (int) mx - px[idx];
					dragDy = (int) my - py[idx];
				}
			} else if (t instanceof Module m) {
				if (button == 0) m.set.accept(!m.get.getAsBoolean());
				else if (button == 1 && !m.rows.isEmpty()) {
					m.open = !m.open;
					saveOpen();
				}
			} else if (t instanceof BoolRow b) {
				b.set.accept(!b.get.getAsBoolean());
			} else if (t instanceof CycleRow cr) {
				cr.next.run();
			} else if (t instanceof ActionRow ar) {
				ar.run.run();
			} else if (t instanceof SliderRow s) {
				dragSlider = s; sliderX = h.x; sliderW = h.w;
				setSlider(s, mx, h.x, h.w);
			}
			return true;
		}
		return super.mouseClicked(mx, my, button);
	}

	private void saveOpen() {
		for (int i = 0; i < panels.size(); i++) {
			for (int j = 0; j < panels.get(i).mods.size(); j++) {
				openState[originalIndex(panels.get(i))][j] = panels.get(i).mods.get(j).open;
			}
		}
	}

	private int originalIndex(Panel p) {
		return switch (p.title) {
			case "HUD" -> 0;
			case "Combat" -> 1;
			case "Cosmetics" -> 2;
			default -> 3;
		};
	}

	@Override
	public boolean mouseDragged(double mx, double my, int button, double dx, double dy) {
		if (dragSlider != null) {
			setSlider(dragSlider, mx, sliderX, sliderW);
			return true;
		}
		if (dragPanel != null) {
			int idx = originalIndex(dragPanel);
			px[idx] = (int) mx - dragDx;
			py[idx] = (int) my - dragDy;
			return true;
		}
		return super.mouseDragged(mx, my, button, dx, dy);
	}

	@Override
	public boolean mouseReleased(double mx, double my, int button) {
		dragSlider = null;
		dragPanel = null;
		return super.mouseReleased(mx, my, button);
	}

	@Override
	public boolean shouldPause() {
		return false;
	}

	@Override
	public void removed() {
		saveOpen();
		Config.save();
	}
}
