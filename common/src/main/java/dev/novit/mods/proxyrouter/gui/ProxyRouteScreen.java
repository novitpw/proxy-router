package dev.novit.mods.proxyrouter.gui;

import dev.novit.mods.proxyrouter.ProxyRouter;
import dev.novit.mods.proxyrouter.config.Endpoint;
import dev.novit.mods.proxyrouter.config.ProxySettings;
import dev.novit.mods.proxyrouter.config.Route;
import dev.novit.mods.proxyrouter.config.RouteChoice.Profile;
import dev.novit.mods.proxyrouter.net.ProxyCheck;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.CycleButton;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.MultiLineTextWidget;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.function.Consumer;

public final class ProxyRouteScreen extends Screen {
    private final Screen parent;
    private final Endpoint server;
    private final ProxySettings store;

    private RouteForm form;
    private int panelWidth;
    private Component feedback;
    private Button checkButton;
    private CompletableFuture<ProxyCheck.Result> check;
    private MultiLineTextWidget feedbackWidget;
    private CycleButton<Optional<Route.Mode>> modeButton;
    private EditBox nameInput;
    private EditBox proxyInput;
    private EditBox timeoutInput;
    private EditBox usernameInput;
    private EditBox passwordInput;

    private ProxyRouteScreen(Screen parent, Endpoint server, ProxySettings store) {
        super(ProxyText.get(server == null ? "proxy-router.edit.global" : "proxy-router.edit.server"));
        this.parent = parent;
        this.server = server;
        this.store = store;
        this.form = new RouteForm(store.state().config(), server);
    }

    ProxyRouteScreen(ProfileListScreen parent, ProxySettings store, Profile profile, RouteForm source) {
        super(ProxyText.get(profile == null ? "proxy-router.profile.create" : "proxy-router.profile.edit"));
        this.parent = parent;
        this.server = null;
        this.store = store;
        this.form = new RouteForm(store.state().config(), profile, source);
    }

    public static ProxyRouteScreen forGlobal(Screen parent) {
        return new ProxyRouteScreen(parent, null, ProxyRouter.config());
    }

    public static ProxyRouteScreen forServer(Screen parent, Endpoint server) {
        return new ProxyRouteScreen(parent, server, ProxyRouter.config());
    }

    @Override
    protected void init() {
        panelWidth = Math.min(344, width - 24);
        int left = (width - panelWidth) / 2;
        int half = (panelWidth - 8) / 2;
        int right = left + half + 8;
        feedbackWidget = null;
        center(title, 10);

        var settings = store.state();
        if (!settings.available()) {
            addMessage(ProxyText.error("read"), 48);
            addRenderableWidget(Button.builder(ProxyText.get("proxy-router.reload"), button -> {
                store.reload();
                if (parent instanceof ProfileListScreen) {
                    onClose();
                } else {
                    form = new RouteForm(store.state().config(), server);
                    rebuildWidgets();
                }
            }).bounds(left, height - 33, half, 20).build());
            addRenderableWidget(Button.builder(CommonComponents.GUI_BACK, button -> onClose())
                    .bounds(right, height - 33, half, 20).build());
            return;
        }

        if (parent instanceof ProfileListScreen) {
            nameInput = field(left, 27, panelWidth, "profileName", form.profileName, Profile.MAX_LENGTH,
                    text -> form.profileName = text, false);
            if (form.editedProfile != null) {
                center(ProxyText.get("proxy-router.profile.shared").withStyle(ChatFormatting.YELLOW), 169);
            }
        } else {
            var subtitle = server == null
                    ? ProxyText.get("proxy-router.hint.global")
                    : Component.literal(server.toString()).withStyle(ChatFormatting.GRAY);
            center(subtitle, 25);
            var profile = form.selectedProfile();
            var label = profile == null ? ProxyText.get("proxy-router.profiles.open")
                    : ProxyText.get("proxy-router.profile.selected", profile.name());
            addRenderableWidget(Button.builder(label, button -> {
                clearFeedback();
                ScreenNavigation.open(minecraft, new ProfileListScreen(this, store, form));
            }).bounds(left, 41, panelWidth, 20).build());
        }

        if (form.selectedProfile() == null) {
            addRouteFields(left, right, half, 67);
        } else {
            center(ProxyStatus.modeName(form.mode.orElseThrow()).copy().append(" · ").append(form.proxy), 77);
            center(ProxyText.get("proxy-router.profile.details", dnsLabel(form.dns), form.timeout), 93);
            addRenderableWidget(Button.builder(ProxyText.get("proxy-router.profile.manual"), button -> {
                form.useManualSettings();
                clearFeedback();
                rebuildWidgets();
                setInitialFocus(modeButton);
            }).bounds(left, 115, panelWidth, 20).build());
            var original = server == null ? settings.config().globalChoice() : settings.config().servers().get(server);
            if (!form.selectedProfile().equals(original)) {
                addMessage(ProxyText.get("proxy-router.profile.applyHint"), 147);
            }
        }

        if (feedback != null) {
            feedbackWidget = addMessage(feedback, height - 60);
        }
        int cancelWidth = panelWidth / 4;
        int actionWidth = (panelWidth - cancelWidth - 12) / 2;
        var saveLabel = form.profileName == null ? "proxy-router.save" : "proxy-router.profile.save";
        addRenderableWidget(Button.builder(ProxyText.get(saveLabel), button -> save())
                .bounds(left, height - 33, actionWidth, 20).build());
        checkButton = addRenderableWidget(Button.builder(ProxyText.get("proxy-router.check"), button -> checkProxy())
                .bounds(left + actionWidth + 6, height - 33, actionWidth, 20).build());
        updateCheckButton();
        addRenderableWidget(Button.builder(CommonComponents.GUI_CANCEL, button -> onClose())
                .bounds(left + panelWidth - cancelWidth, height - 33, cancelWidth, 20).build());
    }

    private void addRouteFields(int left, int right, int half, int top) {
        modeButton = addRenderableWidget(RouteWidgets.cycle(ProxyRouteScreen::modeLabel, form.mode, form.modes())
                .create(left, top, half, 20, ProxyText.get("proxy-router.field.mode"), (button, value) -> {
                    form.mode = value;
                    clearFeedback();
                    rebuildWidgets();
                    setInitialFocus(modeButton);
                }));

        if (form.usesProxy()) {
            addRenderableWidget(RouteWidgets.cycle(ProxyRouteScreen::dnsLabel, form.dns, List.of(Route.Dns.values()))
                    .withTooltip(value -> Tooltip.create(ProxyText.get(dnsKey(value) + ".hint")))
                    .create(right, top, half, 20, ProxyText.get("proxy-router.field.dns"),
                            (button, value) -> {
                                form.dns = value;
                                clearFeedback();
                            }));

            int timeoutWidth = 94;
            int proxyWidth = panelWidth - timeoutWidth - 8;
            proxyInput = field(left, top + 28, proxyWidth, "proxy", form.proxy, 260, text -> form.proxy = text, false);
            proxyInput.setHint(ProxyText.get("proxy-router.proxy.example"));
            timeoutInput = field(left + proxyWidth + 8, top + 28, timeoutWidth, "timeout", form.timeout, 6,
                    text -> form.timeout = text, false);
            usernameInput = field(left, top + 65, half, "username", form.username, 255, text -> form.username = text, false);
            usernameInput.setHint(ProxyText.get("proxy-router.optional"));
            passwordInput = field(right, top + 65, half, "password", form.password, 255, text -> form.password = text, true);
            passwordInput.setHint(ProxyText.get("proxy-router.optional"));
        } else {
            var hint = form.mode.isEmpty() ? "proxy-router.hint.inherit" : "proxy-router.hint.direct";
            addMessage(ProxyText.get(hint), top + 32);
        }
    }

    private EditBox field(int x, int y, int fieldWidth, String name, String value, int maxLength,
            Consumer<String> onChange, boolean secret) {
        var label = ProxyText.get("proxy-router.field." + name);
        var labelWidget = RouteWidgets.label(label, font, fieldWidth);
        labelWidget.setPosition(x + 1, y);
        labelWidget.active = false;
        addRenderableWidget(labelWidget);
        EditBox input;
        if (secret) {
            input = new EditBox(font, x, y + 11, fieldWidth, 20, label) {
                @Override
                protected MutableComponent createNarrationMessage() {
                    return label.copy();
                }
            };
            RouteWidgets.maskPassword(input);
        } else {
            input = new EditBox(font, x, y + 11, fieldWidth, 20, label);
        }
        input.setMaxLength(maxLength);
        input.setValue(value);
        input.setResponder(text -> {
            onChange.accept(text);
            clearFeedback();
        });
        return addRenderableWidget(input);
    }

    private void center(Component text, int y) {
        var widget = RouteWidgets.label(text, font, panelWidth);
        widget.setPosition((width - widget.getWidth()) / 2, y);
        widget.active = false;
        addRenderableWidget(widget);
    }

    private MultiLineTextWidget addMessage(Component message, int y) {
        var widget = new MultiLineTextWidget(message, font).setMaxWidth(panelWidth).setCentered(true);
        widget.setPosition((width - widget.getWidth()) / 2, y);
        widget.active = false;
        return addRenderableWidget(widget);
    }

    private void updateCheckButton() {
        boolean enabled = form.canCheck(store.state().config());
        checkButton.active = enabled && check == null;
        checkButton.setMessage(ProxyText.get(check == null ? "proxy-router.check" : "proxy-router.check.busy"));
        checkButton.setTooltip(Tooltip.create(enabled
                ? ProxyText.get("proxy-router.check.hint", ProxyCheck.HOST)
                : ProxyText.get("proxy-router.check.direct")));
    }

    private void checkProxy() {
        clearFeedback();
        try {
            var route = form.routeForCheck(store.state().config());
            if (route.mode() == Route.Mode.DIRECT) {
                return;
            }
            check = ProxyCheck.start(route);
        } catch (RouteForm.InvalidInput e) {
            report(e);
            return;
        }
        updateCheckButton();
        var pending = check;
        pending.whenCompleteAsync((result, failure) -> {
            if (check != pending) {
                return;
            }
            check = null;
            updateCheckButton();
            var status = failure == null ? result.status() : ProxyCheck.Status.FAILED;
            if (status == ProxyCheck.Status.SUCCESS) {
                feedback = ProxyText.get("proxy-router.check.success", result.ip(), result.elapsedMs()).withStyle(ChatFormatting.GREEN);
            } else {
                feedback = ProxyText.get("proxy-router.check." + status.name().toLowerCase(Locale.ROOT))
                        .withStyle(ChatFormatting.RED);
            }
            feedbackWidget = addMessage(feedback, height - 60);
        }, minecraft);
    }

    @Override
    public void removed() {
        clearFeedback();
        super.removed();
    }

    private void clearFeedback() {
        if (check != null) {
            var pending = check;
            check = null;
            pending.cancel(false);
            updateCheckButton();
        }
        feedback = null;
        if (feedbackWidget != null) {
            removeWidget(feedbackWidget);
            feedbackWidget = null;
        }
    }

    private void save() {
        try {
            store.save(form.applyTo(store.state().config()));
        } catch (RouteForm.InvalidInput e) {
            report(e);
            return;
        } catch (IOException e) {
            LoggerFactory.getLogger(ProxyRouteScreen.class).warn("Could not write proxy settings", e);
            report("save", null);
            return;
        }
        if (parent instanceof ProfileListScreen profiles) {
            profiles.saved(form.editedProfile, new Profile(form.profileName.strip()));
        } else {
            onClose();
        }
        ProxyNotice.showSaved(minecraft);
    }

    private void report(RouteForm.InvalidInput e) {
        report(e.key, switch (e.field) {
            case NAME -> nameInput;
            case PROXY -> proxyInput;
            case TIMEOUT -> timeoutInput;
            case USERNAME -> usernameInput;
            case PASSWORD -> passwordInput;
        });
    }

    private void report(String key, EditBox input) {
        clearFeedback();
        feedback = ProxyText.error(key).withStyle(ChatFormatting.RED);
        feedbackWidget = addMessage(feedback, height - 60);
        if (input != null) {
            setInitialFocus(input);
        }
    }

    private static Component modeLabel(Optional<Route.Mode> mode) {
        return mode.map(ProxyStatus::modeName).orElseGet(() -> ProxyText.get("proxy-router.mode.inherit"));
    }

    private static Component dnsLabel(Route.Dns value) {
        return ProxyText.get(dnsKey(value));
    }

    private static String dnsKey(Route.Dns value) {
        return "proxy-router.dns." + value.name().toLowerCase(Locale.ROOT);
    }

    @Override
    public void onClose() {
        ScreenNavigation.open(minecraft, parent);
    }
}
