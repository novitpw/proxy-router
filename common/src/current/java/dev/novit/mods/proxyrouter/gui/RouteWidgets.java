package dev.novit.mods.proxyrouter.gui;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.components.CycleButton;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.StringWidget;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.util.FormattedCharSequence;

import java.util.List;
import java.util.function.Function;

final class RouteWidgets {
    private RouteWidgets() {}

    static <T> CycleButton.Builder<T> cycle(Function<T, Component> label, T value, List<T> values) {
        return CycleButton.builder(label, value).withValues(values);
    }

    static StringWidget label(Component text, Font font, int width) {
        return new StringWidget(text, font).setMaxWidth(width);
    }

    static void maskPassword(EditBox input) {
        input.addFormatter((text, position) -> FormattedCharSequence.forward("•".repeat(text.length()), Style.EMPTY));
    }
}
