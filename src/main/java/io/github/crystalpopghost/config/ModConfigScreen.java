package io.github.crystalpopghost.config;

import net.minecraft.client.gui.screen.Screen;

public final class ModConfigScreen {
    private ModConfigScreen() {}

    public static Screen create(Screen parent) {
        return new ColorPreviewScreen(parent);
    }
}
