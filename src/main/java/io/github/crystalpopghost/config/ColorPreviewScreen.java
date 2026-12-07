package io.github.crystalpopghost.config;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.SliderWidget;
import net.minecraft.text.Text;

import java.util.function.IntConsumer;
import java.util.function.IntFunction;

/**
 * Main config screen: RGBA sliders on the left, live preview of a popped-player hologram on the right.
 * The preview replays the fade-out / rise / expand with the current settings.
 */
public class ColorPreviewScreen extends Screen {
    private final Screen parent;
    private boolean animate = true;
    private ButtonWidget modeButton, disperseButton, animButton;

    public ColorPreviewScreen(Screen parent) {
        super(Text.translatable("config.crystalpopghost.title"));
        this.parent = parent;
    }

    private static Text t(String key) { return Text.translatable("config.crystalpopghost." + key); }

    // ------------------------------------------------------------------ widgets

    private static final class ValueSlider extends SliderWidget {
        private final Text label;
        private final int min, max;
        private final IntFunction<Text> fmt;
        private final IntConsumer setter;

        ValueSlider(int x, int y, int w, int h, Text label, int value, int min, int max,
                    IntFunction<Text> fmt, IntConsumer setter) {
            super(x, y, w, h, Text.empty(), (value - min) / (double) (max - min));
            this.label = label; this.min = min; this.max = max; this.fmt = fmt; this.setter = setter;
            updateMessage();
        }

        private int current() { return min + (int) Math.round(this.value * (max - min)); }

        @Override
        protected void updateMessage() {
            if (label == null) return;   // super constructor may call this early
            setMessage(Text.empty().append(label).append(": ").append(fmt.apply(current())));
        }

        @Override
        protected void applyValue() { setter.accept(current()); }
    }

    @Override
    protected void init() {
        ModConfig cfg = ModConfig.get();
        int colW = Math.max(120, Math.min(190, this.width / 2 - 30));
        int x = 15;
        int rowH = Math.max(20, Math.min(24, (this.height - 30 - 34) / 8));
        int y = 28;

        IntFunction<Text> num = v -> Text.literal(Integer.toString(v));
        addDrawableChild(new ValueSlider(x, y, colW, 20, t("red"), cfg.red, 0, 255, num, v -> cfg.red = v));
        y += rowH;
        addDrawableChild(new ValueSlider(x, y, colW, 20, t("green"), cfg.green, 0, 255, num, v -> cfg.green = v));
        y += rowH;
        addDrawableChild(new ValueSlider(x, y, colW, 20, t("blue"), cfg.blue, 0, 255, num, v -> cfg.blue = v));
        y += rowH;
        // Opacity shown as percent (stored internally as 0-255)
        addDrawableChild(new ValueSlider(x, y, colW, 20, t("alpha"), Math.round(cfg.alpha / 2.55f), 0, 100,
                v -> Text.literal(v + " %"), v -> cfg.alpha = Math.round(v * 2.55f)));
        y += rowH;
        addDrawableChild(new ValueSlider(x, y, colW, 20, t("fade"), Math.round(cfg.fadeSeconds * 10f), 5, 100,
                v -> Text.literal(String.format("%.1f s", v / 10f)), v -> cfg.fadeSeconds = v / 10f));
        y += rowH;

        modeButton = addDrawableChild(ButtonWidget.builder(modeText(), b -> {
            ModConfig.RenderMode[] all = ModConfig.RenderMode.values();
            cfg.renderMode = all[(cfg.renderMode.ordinal() + 1) % all.length];
            b.setMessage(modeText());
        }).dimensions(x, y, colW, 20).build());
        y += rowH;

        disperseButton = addDrawableChild(ButtonWidget.builder(disperseText(), b -> {
            cfg.disperse = !cfg.disperse;
            b.setMessage(disperseText());
        }).dimensions(x, y, colW, 20).build());
        y += rowH;

        animButton = addDrawableChild(ButtonWidget.builder(animText(), b -> {
            animate = !animate;
            b.setMessage(animText());
        }).dimensions(x, y, colW, 20).build());

        int by = this.height - 26;
        int half = (colW - 4) / 2;
        addDrawableChild(ButtonWidget.builder(t("more"), b -> {
            if (this.client != null) this.client.setScreen(AdvancedConfigScreen.create(this));
        }).dimensions(x, by, half, 20).build());
        addDrawableChild(ButtonWidget.builder(t("done"), b -> close())
                .dimensions(x + half + 4, by, half, 20).build());
    }

    private Text modeText() {
        return Text.empty().append(t("mode")).append(": ").append(t("mode." + ModConfig.get().renderMode.name()));
    }

    private Text disperseText() {
        return Text.empty().append(t("disperse")).append(": ").append(t(ModConfig.get().disperse ? "on" : "off"));
    }

    private Text animText() {
        return t(animate ? "preview.anim.on" : "preview.anim.off");
    }

    @Override
    public void close() {
        if (this.client != null) this.client.setScreen(parent);
    }

    /** Plain black background (black & white look). */
    @Override
    public void renderBackground(DrawContext ctx, int mouseX, int mouseY, float delta) {
        ctx.fill(0, 0, this.width, this.height, 0xFF000000);
    }

    @Override
    public void removed() {
        ModConfig.save();
    }

    // ------------------------------------------------------------------ preview

    /** x1,y1,x2,y2 in model units (1 unit = 1 skin pixel, y up, origin = feet center). */
    private record Tile(float x1, float y1, float x2, float y2, int rgb, float shade) {}

    // Solid mode: 6 flat body parts, shaded slightly so the shape reads.
    private static final Tile[] SOLID = {
            new Tile(-4, 24, 4, 32, 0xFFFFFF, 1.00f),
            new Tile(-4, 12, 4, 24, 0xFFFFFF, 0.85f),
            new Tile(-8, 12, -4, 24, 0xFFFFFF, 0.72f),
            new Tile(4, 12, 8, 24, 0xFFFFFF, 0.72f),
            new Tile(-4, 0, 0, 12, 0xFFFFFF, 0.60f),
            new Tile(0, 0, 4, 12, 0xFFFFFF, 0.60f),
    };

    // Tinted-skin mode: a simple "Steve-like" skin, multiplied with the chosen color.
    private static final int HAIR = 0x5A3A22, SKIN = 0xC8946A, EYE = 0x2A2A5A, SHIRT = 0x2AA6B0,
            PANTS = 0x3B3B9C, SHOE = 0x555555;
    private static final Tile[] SKINNED = {
            new Tile(-4, 29, 4, 32, HAIR, 1f),
            new Tile(-4, 27, 4, 29, SKIN, 1f),
            new Tile(-4, 26, -3, 27, SKIN, 1f), new Tile(-3, 26, -1, 27, EYE, 1f), new Tile(-1, 26, 1, 27, SKIN, 1f),
            new Tile(1, 26, 3, 27, EYE, 1f), new Tile(3, 26, 4, 27, SKIN, 1f),
            new Tile(-4, 24, 4, 26, SKIN, 1f),
            new Tile(-4, 12, 4, 24, SHIRT, 1f),
            new Tile(-8, 14, -4, 24, SHIRT, 1f), new Tile(4, 14, 8, 24, SHIRT, 1f),
            new Tile(-8, 12, -4, 14, SKIN, 1f), new Tile(4, 12, 8, 14, SKIN, 1f),
            new Tile(-4, 2, 0, 12, PANTS, 1f), new Tile(0, 2, 4, 12, PANTS, 1f),
            new Tile(-4, 0, 0, 2, SHOE, 1f), new Tile(0, 0, 4, 2, SHOE, 1f),
    };

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        super.render(ctx, mouseX, mouseY, delta);
        ModConfig cfg = ModConfig.get();

        int tw = this.textRenderer.getWidth(this.title);
        ctx.drawTextWithShadow(this.textRenderer, this.title, this.width / 2 - tw / 2, 10, 0xFFFFFFFF);

        ctx.fill(15, 22, this.width - 15, 23, 0xFFFFFFFF);

        // preview panel
        int colW = Math.max(120, Math.min(190, this.width / 2 - 30));
        int px1 = 15 + colW + 15, py1 = 28, px2 = this.width - 15, py2 = this.height - 8;
        if (px2 - px1 < 60 || py2 - py1 < 60) return;

        for (int yy = py1; yy < py2; yy += 8) {
            for (int xx = px1; xx < px2; xx += 8) {
                boolean dark = (((xx - px1) / 8) + ((yy - py1) / 8)) % 2 == 0;
                ctx.fill(xx, yy, Math.min(xx + 8, px2), Math.min(yy + 8, py2), dark ? 0xFF141414 : 0xFF262626);
            }
        }
        // border
        ctx.fill(px1 - 1, py1 - 1, px2 + 1, py1, 0xFFFFFFFF);
        ctx.fill(px1 - 1, py2, px2 + 1, py2 + 1, 0xFFFFFFFF);
        ctx.fill(px1 - 1, py1, px1, py2, 0xFFFFFFFF);
        ctx.fill(px2, py1, px2 + 1, py2, 0xFFFFFFFF);

        // animation state (same formulas as the in-world renderer)
        float t = 0f;
        if (animate) {
            double cycle = cfg.fadeSeconds + 0.6;
            double phase = (System.nanoTime() / 1.0e9) % cycle;
            t = (float) (phase / cfg.fadeSeconds);
            if (t >= 1f) return;      // short pause between loops
        }
        float inv = 1f - t;
        float fade = inv * inv * (3f - 2f * inv);
        int a = Math.round(cfg.alpha * fade);
        if (a <= 0) return;
        float ease = 1f - inv * inv;
        float rise = cfg.disperse ? cfg.driftHeight * ease * 17.8f : 0f;   // 1 block ~ 17.8 skin pixels
        float scale = cfg.disperse ? 1f + cfg.expand * ease : 1f;

        // fit the 32-unit tall model (+ rise headroom) into the panel
        float headroom = 32f * (1f + cfg.expand) + cfg.driftHeight * 17.8f + 2f;
        float k = Math.max(1.5f, Math.min(6f, (py2 - py1 - 10) / headroom));
        float cx = (px1 + px2) / 2f;
        float baseY = py2 - 6;

        boolean solid = cfg.renderMode == ModConfig.RenderMode.SOLID_HOLOGRAM;
        Tile[] tiles = solid ? SOLID : SKINNED;
        for (Tile tile : tiles) {
            int r, g, b;
            if (solid) {
                r = Math.min(255, Math.round(cfg.red * tile.shade()));
                g = Math.min(255, Math.round(cfg.green * tile.shade()));
                b = Math.min(255, Math.round(cfg.blue * tile.shade()));
            } else {
                r = ((tile.rgb() >> 16) & 0xFF) * cfg.red / 255;
                g = ((tile.rgb() >> 8) & 0xFF) * cfg.green / 255;
                b = (tile.rgb() & 0xFF) * cfg.blue / 255;
            }
            int color = (a << 24) | (r << 16) | (g << 8) | b;
            int sx1 = Math.round(cx + tile.x1() * scale * k);
            int sx2 = Math.round(cx + tile.x2() * scale * k);
            int sy1 = Math.round(baseY - (tile.y2() * scale + rise) * k);
            int sy2 = Math.round(baseY - (tile.y1() * scale + rise) * k);
            ctx.fill(sx1, sy1, sx2, sy2, color);
        }
    }
}
