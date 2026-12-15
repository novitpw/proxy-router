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
        // The builder looks up the initial index immediately in 1.20.4.
        return CycleButton.builder(label).withValues(values).withInitialValue(value);
    }

    static StringWidget label(Component text, Font font, int width) {
        var widget = new StringWidget(text, font);
        widget.setWidth(Math.min(widget.getWidth(), width));
        return widget;
    }

    static void maskPassword(EditBox input) {
        input.setFormatter((text, position) -> FormattedCharSequence.forward("•".repeat(text.length()), Style.EMPTY));
    }
}
