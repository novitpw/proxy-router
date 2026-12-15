package dev.novit.mods.proxyrouter.gui;

import dev.novit.mods.proxyrouter.config.ProxySettings;
import dev.novit.mods.proxyrouter.config.RouteChoice.Profile;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.MultiLineTextWidget;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.ConfirmScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.util.List;

final class ProfileListScreen extends Screen {
    private final ProxyRouteScreen parent;
    private final ProxySettings store;
    private final RouteForm form;
    private int page;
    private boolean saveFailed;

    ProfileListScreen(ProxyRouteScreen parent, ProxySettings store, RouteForm form) {
        super(ProxyText.get("proxy-router.profiles.title"));
        this.parent = parent;
        this.store = store;
        this.form = form;
    }

    @Override
    protected void init() {
        int panelWidth = Math.min(344, width - 24);
        int left = (width - panelWidth) / 2;
        int half = (panelWidth - 8) / 2;
        var profiles = store.state().config().profiles();
        var names = List.copyOf(profiles.keySet());
        int rows = Math.max(1, (height - 127) / 24);
        int lastPage = Math.max(0, (names.size() - 1) / rows);
        page = Math.min(page, lastPage);

        center(title, 12, panelWidth);
        if (saveFailed) {
            center(ProxyText.error("save").withStyle(ChatFormatting.RED), 29, panelWidth);
        } else {
            center(ProxyText.get(names.isEmpty() ? "proxy-router.profiles.empty" : "proxy-router.profiles.hint"),
                    29, panelWidth);
        }

        for (int i = 0; i < rows && page * rows + i < names.size(); i++) {
            var name = names.get(page * rows + i);
            var profile = new Profile(name);
            var route = profiles.get(name);
            int y = 55 + i * 24;
            var label = Component.literal(name);
            if (profile.equals(form.selectedProfile())) {
                label.withStyle(ChatFormatting.GREEN);
            }
            var detail = Component.literal(name).append("\n").append(ProxyStatus.modeName(route.mode()))
                    .append(" · ").append(route.proxy().toString());
            addRenderableWidget(Button.builder(label, button -> select(profile))
                    .tooltip(Tooltip.create(detail)).bounds(left, y, panelWidth - 140, 20).build());
            addRenderableWidget(Button.builder(ProxyText.get("proxy-router.profiles.edit"), button -> edit(profile))
                    .bounds(left + panelWidth - 136, y, 68, 20).build());
            addRenderableWidget(Button.builder(ProxyText.get("proxy-router.profiles.delete"), button -> confirmDelete(profile))
                    .bounds(left + panelWidth - 64, y, 64, 20).build());
        }

        if (lastPage > 0) {
            int y = height - 61;
            addRenderableWidget(Button.builder(Component.literal("<"), button -> {
                page--;
                rebuildWidgets();
            }).bounds(left, y, half - 32, 20).build()).active = page > 0;
            center(Component.literal((page + 1) + " / " + (lastPage + 1)), y + 6, 70);
            addRenderableWidget(Button.builder(Component.literal(">"), button -> {
                page++;
                rebuildWidgets();
            }).bounds(left + panelWidth - half + 32, y, half - 32, 20).build()).active = page < lastPage;
        }

        addRenderableWidget(Button.builder(ProxyText.get("proxy-router.profile.create"), button -> edit(null))
                .bounds(left, height - 33, half, 20).build());
        addRenderableWidget(Button.builder(CommonComponents.GUI_BACK, button -> onClose())
                .bounds(left + half + 8, height - 33, half, 20).build());
    }

    private void center(Component message, int y, int maxWidth) {
        var widget = new MultiLineTextWidget(message, font).setMaxWidth(maxWidth).setCentered(true);
        widget.setPosition((width - widget.getWidth()) / 2, y);
        widget.active = false;
        addRenderableWidget(widget);
    }

    private void edit(Profile profile) {
        saveFailed = false;
        ScreenNavigation.open(minecraft, new ProxyRouteScreen(this, store, profile, form));
    }

    private void select(Profile profile) {
        form.selectProfile(store.state().config(), profile);
        onClose();
    }

    void saved(Profile previous, Profile profile) {
        if (previous == null || previous.equals(form.selectedProfile())) {
            select(profile);
        } else {
            ScreenNavigation.open(minecraft, this);
        }
    }

    private void confirmDelete(Profile profile) {
        ScreenNavigation.open(minecraft, new ConfirmScreen(confirmed -> {
            if (confirmed) {
                try {
                    store.save(store.state().config().withoutProfile(profile));
                    if (profile.equals(form.selectedProfile())) {
                        form.useManualSettings();
                    }
                    saveFailed = false;
                } catch (IOException e) {
                    LoggerFactory.getLogger(ProfileListScreen.class).warn("Could not delete proxy profile", e);
                    saveFailed = true;
                }
            }
            ScreenNavigation.open(minecraft, this);
        }, ProxyText.get("proxy-router.profile.confirmDelete", profile.name()),
                ProxyText.get("proxy-router.profile.deleteHint"),
                ProxyText.get("proxy-router.profiles.delete"), CommonComponents.GUI_CANCEL));
    }

    @Override
    public void onClose() {
        ScreenNavigation.open(minecraft, parent);
    }
}
