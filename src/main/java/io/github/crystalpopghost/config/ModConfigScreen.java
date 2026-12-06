package io.github.crystalpopghost.config;

import me.shedaniel.clothconfig2.api.ConfigBuilder;
import me.shedaniel.clothconfig2.api.ConfigCategory;
import me.shedaniel.clothconfig2.api.ConfigEntryBuilder;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;

public final class ModConfigScreen {
    private ModConfigScreen() {}

    private static Text t(String key) { return Text.translatable("config.crystalpopghost." + key); }

    public static Screen create(Screen parent) {
        ModConfig cfg = ModConfig.get();
        ModConfig defaults = new ModConfig();

        ConfigBuilder builder = ConfigBuilder.create()
                .setParentScreen(parent)
                .setTitle(t("title"))
                .setSavingRunnable(ModConfig::save);
        ConfigEntryBuilder e = builder.entryBuilder();

        // ---- General ----
        ConfigCategory general = builder.getOrCreateCategory(t("cat.general"));
        general.addEntry(e.startBooleanToggle(t("enabled"), cfg.enabled)
                .setDefaultValue(defaults.enabled)
                .setSaveConsumer(v -> cfg.enabled = v).build());
        general.addEntry(e.startBooleanToggle(t("showSelf"), cfg.showSelf)
                .setDefaultValue(defaults.showSelf)
                .setSaveConsumer(v -> cfg.showSelf = v).build());
        general.addEntry(e.startIntSlider(t("window"), cfg.matchWindowTicks, 1, 20)
                .setDefaultValue(defaults.matchWindowTicks)
                .setTooltip(t("window.tip"))
                .setSaveConsumer(v -> cfg.matchWindowTicks = v).build());

        // ---- Color (full RGBA) ----
        ConfigCategory color = builder.getOrCreateCategory(t("cat.color"));
        color.addEntry(e.startIntSlider(t("red"), cfg.red, 0, 255)
                .setDefaultValue(defaults.red).setSaveConsumer(v -> cfg.red = v).build());
        color.addEntry(e.startIntSlider(t("green"), cfg.green, 0, 255)
                .setDefaultValue(defaults.green).setSaveConsumer(v -> cfg.green = v).build());
        color.addEntry(e.startIntSlider(t("blue"), cfg.blue, 0, 255)
                .setDefaultValue(defaults.blue).setSaveConsumer(v -> cfg.blue = v).build());
        color.addEntry(e.startIntSlider(t("alpha"), cfg.alpha, 0, 255)
                .setDefaultValue(defaults.alpha).setSaveConsumer(v -> cfg.alpha = v).build());

        // ---- Rendering ----
        ConfigCategory render = builder.getOrCreateCategory(t("cat.render"));
        render.addEntry(e.startEnumSelector(t("mode"), ModConfig.RenderMode.class, cfg.renderMode)
                .setDefaultValue(defaults.renderMode)
                .setEnumNameProvider(v -> t("mode." + v.name()))
                .setSaveConsumer(v -> cfg.renderMode = v).build());
        // slider value is tenths of a second (5 = 0.5 s ... 100 = 10 s)
        render.addEntry(e.startIntSlider(t("fade"), Math.round(cfg.fadeSeconds * 10f), 5, 100)
                .setDefaultValue(Math.round(defaults.fadeSeconds * 10f))
                .setTextGetter(v -> Text.literal(String.format("%.1f s", v / 10f)))
                .setSaveConsumer(v -> cfg.fadeSeconds = v / 10f).build());
        render.addEntry(e.startBooleanToggle(t("disperse"), cfg.disperse)
                .setDefaultValue(defaults.disperse)
                .setSaveConsumer(v -> cfg.disperse = v).build());
        // tenths of a block (0 - 3.0)
        render.addEntry(e.startIntSlider(t("drift"), Math.round(cfg.driftHeight * 10f), 0, 30)
                .setDefaultValue(Math.round(defaults.driftHeight * 10f))
                .setTextGetter(v -> Text.literal(String.format("%.1f", v / 10f)))
                .setSaveConsumer(v -> cfg.driftHeight = v / 10f).build());
        render.addEntry(e.startIntSlider(t("expand"), Math.round(cfg.expand * 100f), 0, 100)
                .setDefaultValue(Math.round(defaults.expand * 100f))
                .setSaveConsumer(v -> cfg.expand = v / 100f).build());
        render.addEntry(e.startBooleanToggle(t("showArmor"), cfg.showArmor)
                .setDefaultValue(defaults.showArmor)
                .setTooltip(t("equipment.tip"))
                .setSaveConsumer(v -> cfg.showArmor = v).build());
        render.addEntry(e.startBooleanToggle(t("showHeldItems"), cfg.showHeldItems)
                .setDefaultValue(defaults.showHeldItems)
                .setTooltip(t("equipment.tip"))
                .setSaveConsumer(v -> cfg.showHeldItems = v).build());

        return builder.build();
    }
}
