/**
 * File: AvaliSettingsScreen.java
 * Author: Maxime66410
 * Created: 2026-09-28
 * Last Modified: 2026-12-18
 */
package org.furranystudio.avalinexus.client.settings;

import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import org.furranystudio.avalinexus.Config;
import org.furranystudio.avalinexus.ConfigValue;
import org.furranystudio.avalinexus.client.ui.AvaliUi;
import org.furranystudio.avalinexus.entity.ColdExposure;
import org.furranystudio.avalinexus.network.ModNetworking;
import org.furranystudio.avalinexus.network.packet.ChangeSettingPayload;
import org.furranystudio.avalinexus.network.packet.RequestSettingsPayload;
import org.furranystudio.avalinexus.network.packet.SettingsPayload;
import org.furranystudio.avalinexus.settings.SettingsRegistry;
import org.furranystudio.avalinexus.sound.ModSounds;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

// Client options save to the local config, server options go through the server when connected to one
public class AvaliSettingsScreen extends Screen {

    private sealed interface Entry permits Toggle, ServerToggle, Slider, Choice {
        String key();
    }

    private record Toggle(String key, ConfigValue<Boolean> value) implements Entry {
    }

    private record ServerToggle(String key) implements Entry {
    }

    private record Slider(String key, int min, int max, int step, boolean cold, SliderFormat format, boolean client) implements Entry {
    }

    private record Choice(String key, ConfigValue<String> value, List<String> options) implements Entry {
    }

    private record Section(String key, List<Entry> entries) {
    }

    private enum Kind {
        TITLE,
        NOTE,
        SECTION,
        ENTRY
    }

    private record Line(Kind kind, String text, Entry entry, int height) {
    }

    private static final List<Section> CLIENT = List.of(
        new Section("interface", List.of(
            new Toggle("avaliFontUi", Config.AVALI_FONT_UI),
            new Toggle("avaliFontReading", Config.AVALI_FONT_READING),
            new Toggle("ammoHud", Config.AMMO_HUD),
            new Choice("avaliNames", Config.AVALI_NAMES, Config.AVALI_NAMES_OPTIONS),
            new Toggle("avaliVision", Config.AVALI_VISION),
            new Slider("avaliVisionDistance", 4, 64, 1, false, SliderFormat.BLOCKS, true),
            new Slider("avaliVisionStrength", 0, 200, 5, false, SliderFormat.PERCENT, true))));

    private static final List<Section> SERVER = List.of(
        new Section("world", List.of(
            new ServerToggle("villages"),
            new ServerToggle("camps"),
            new Slider("villageSpacing", 10, 200, 1, false, SliderFormat.CHUNKS, false),
            new Slider("campSpacing", 8, 200, 1, false, SliderFormat.CHUNKS, false),
            new Slider("polarTaigaWeight", 0, 15, 1, false, SliderFormat.WEIGHT, false))),
        new Section("gameplay", List.of(
            new Slider("avaliPackChance", 0, 100, 5, false, SliderFormat.PERCENT, false),
            new ServerToggle("breeding"),
            new Slider("maxCompanions", 0, 10, 1, false, SliderFormat.NUMBER, false),
            new ServerToggle("itemPickup"),
            new ServerToggle("avaliMusic"),
            new Slider("rareSkinChance", 0, 500, 5, false, SliderFormat.PERCENT, false),
            new Slider("reputationGain", 0, 500, 5, false, SliderFormat.PERCENT, false),
            new Slider("reputationLoss", 0, 500, 5, false, SliderFormat.PERCENT, false),
            new Slider("buyPrices", 10, 500, 5, false, SliderFormat.PERCENT, false),
            new Slider("sellPrices", 10, 500, 5, false, SliderFormat.PERCENT, false),
            new Slider("restockDays", 0, 30, 1, false, SliderFormat.DAYS, false),
            new Slider("coldSpeed", 0, 500, 5, true, SliderFormat.PERCENT, false),
            new Slider("liquidColdSpeed", 0, 500, 5, true, SliderFormat.PERCENT, false))),
        new Section("debug", List.of(
            new ServerToggle("debugLogging"))));

    private static final int WIDTH = 280;
    private static final int PADDING = 10;
    private static final int HEADER = 26;
    private static final int TAB_WIDTH = 80;
    private static final int TAB_HEIGHT = 16;
    private static final int TAB_GAP = 6;
    private static final int TABS = 22;
    private static final int SEARCH_HEIGHT = 16;
    private static final int SEARCH = 22;
    private static final int SEARCH_TEXT_INSET = 6;
    private static final int NOTE = 14;
    private static final int TITLE = 18;
    private static final int SECTION = 18;
    private static final int ROW_HEIGHT = 36;
    private static final int TOGGLE_MIN_WIDTH = 44;
    private static final int TOGGLE_PADDING = 6;
    private static final int SLIDER_WIDTH = 80;
    private static final int CONTROL_HEIGHT = 16;
    private static final int BUTTON_WIDTH = 90;
    private static final int BUTTON_HEIGHT = 18;
    private static final int BAR_WIDTH = 4;
    private static final int SCROLL_STEP = 12;
    private static final int SCREEN_MARGIN = 20;
    private static final int SEARCH_MAX_LENGTH = 64;
    private static final int TOOLTIP_MIN_WIDTH = 120;

    private final Screen parent;
    private final boolean local;
    private Map<String, String> serverValues;
    private List<String> serverDatapack = List.of();
    private boolean serverEditable;
    private Slider sliding;
    private int slideValue;
    private boolean draggingBar;
    private boolean serverTab;
    private final int[] scrolls = new int[2];
    private int scroll;
    private int left;
    private int top;
    private EditBox search;
    private String query = "";

    public AvaliSettingsScreen(Screen parent) {
        super(Component.translatable("avalinexus.settings.title"));
        this.parent = parent;
        this.local = Minecraft.getInstance().getConnection() == null;
        if (local) {
            serverEditable = true;
        } else {
            ModNetworking.sendToServer(RequestSettingsPayload.INSTANCE);
        }
    }

    public void receive(SettingsPayload payload) {
        serverValues = new HashMap<>(payload.values());
        serverDatapack = List.copyOf(payload.datapack());
        serverEditable = payload.editable();
    }

    @Override
    protected void init() {
        left = (width - WIDTH) / 2;
        top = (height - windowHeight()) / 2;
        int boxWidth = WIDTH - PADDING * 2 - SEARCH_TEXT_INSET * 2;
        search = new EditBox(font, left + PADDING + SEARCH_TEXT_INSET, searchY() + (SEARCH_HEIGHT - 8) / 2, boxWidth, 8, search,
            Component.translatable("avalinexus.settings.search"));
        search.setBordered(false);
        search.setMaxLength(SEARCH_MAX_LENGTH);
        search.setTextColor(AvaliUi.TEXT_PRIMARY);
        search.setHint(AvaliUi.reading(Component.translatable("avalinexus.settings.search")).withColor(AvaliUi.TEXT_DISABLED));
        search.setValue(query);
        search.setResponder(this::onSearch);
        addRenderableWidget(search); // Good
    }

    private void onSearch(String value) {
        String trimmed = value.trim().toLowerCase(Locale.ROOT);
        if (!trimmed.equals(query)) {
            query = trimmed;
            scroll = 0;
        }
    }

    private boolean searching() {
        return !query.isEmpty();
    }

    @Override
    public void onClose() {
        Minecraft.getInstance().gui.setScreen(parent);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        AvaliUi.panel(graphics, left, top, WIDTH, windowHeight(), AvaliUi.WINDOW_BACKDROP);
        AvaliUi.shadowedText(graphics, font, AvaliUi.styled(title), left + PADDING, top + 9, AvaliUi.TEXT_SECONDARY);

        renderTab(graphics, "client", false, mouseX, mouseY);
        renderTab(graphics, "server", true, mouseX, mouseY);
        renderSearch(graphics, mouseX, mouseY);

        List<Line> lines = lines();
        scroll = Mth.clamp(scroll, 0, maxScroll(lines));
        boolean overList = inside(mouseX, mouseY, left, listTop(), WIDTH, listHeight());
        graphics.enableScissor(left, listTop(), left + WIDTH, listTop() + listHeight());
        int y = listTop() - scroll;
        for (Line line : lines) {
            switch (line.kind()) {
                case TITLE -> AvaliUi.shadowedText(graphics, font, AvaliUi.styled(Component.translatable(line.text())), left + PADDING, y + 5,
                    AvaliUi.TEXT_SECONDARY);
                case NOTE -> graphics.centeredText(font, AvaliUi.reading(Component.translatable(line.text())), left + WIDTH / 2, y + 2,
                    AvaliUi.TEXT_DISABLED);
                case SECTION -> graphics.centeredText(font, sectionTitle(line.text()), left + PADDING + rowWidth(lines) / 2, y + 5,
                    AvaliUi.TEXT_PRIMARY);
                case ENTRY -> renderEntry(graphics, line.entry(), lines, y, overList, mouseX, mouseY);
            }
            y += line.height();
        }
        graphics.disableScissor();
        renderScrollbar(graphics, lines, mouseX, mouseY);

        int x = buttonX();
        int buttonY = buttonY();
        boolean hovered = inside(mouseX, mouseY, x, buttonY, BUTTON_WIDTH, BUTTON_HEIGHT);
        graphics.fill(x, buttonY, x + BUTTON_WIDTH, buttonY + BUTTON_HEIGHT, hovered ? AvaliUi.ORANGE_GLOW : AvaliUi.PRIMARY_ORANGE);
        graphics.centeredText(font, AvaliUi.styled(Component.translatable("avalinexus.settings.done")), x + BUTTON_WIDTH / 2, buttonY + 5, AvaliUi.TEXT_PRIMARY);

        super.extractRenderState(graphics, mouseX, mouseY, partialTick);
    }

	// that better :3
    private void renderEntry(GuiGraphicsExtractor graphics, Entry entry, List<Line> lines, int y, boolean overList, int mouseX, int mouseY) {
        switch (entry) {
            case Toggle toggle -> renderToggle(graphics, toggle.key(), toggle.value().get(), true, lines, y, overList, mouseX, mouseY);
            case ServerToggle toggle -> {
                String value = serverValue(toggle.key());
                renderToggle(graphics, toggle.key(), value == null ? null : Boolean.valueOf(value),
                    serverEditable && value != null && !startLocked(toggle.key()), lines, y, overList, mouseX, mouseY);
            }
            case Slider slider -> renderSlider(graphics, slider, lines, y, overList, mouseX, mouseY);
            case Choice choice -> renderChoice(graphics, choice, lines, y, overList, mouseX, mouseY);
        }
        if (startLocked(entry.key()) && overList && inside(mouseX, mouseY, left + PADDING, y, rowWidth(lines), ROW_HEIGHT - 4)) {
            graphics.setTooltipForNextFrame(font.split(AvaliUi.reading(Component.translatable("avalinexus.settings.start_only")),
                Math.max(TOOLTIP_MIN_WIDTH, width / 3)), mouseX, mouseY);
        }
    }

    private void renderChoice(GuiGraphicsExtractor graphics, Choice choice, List<Line> lines, int y, boolean overList, int mouseX, int mouseY) {
        int width = choiceWidth(choice);
        renderRow(graphics, choice.key(), lines, y, width, true);
        int x = controlX(lines, width);
        int controlY = controlY(y);
        boolean hovered = overList && inside(mouseX, mouseY, x, controlY, width, CONTROL_HEIGHT);
        graphics.fill(x - 1, controlY - 1, x + width + 1, controlY + CONTROL_HEIGHT + 1, hovered ? AvaliUi.ORANGE_GLOW : AvaliUi.PRIMARY_BORDER);
        graphics.fill(x, controlY, x + width, controlY + CONTROL_HEIGHT, AvaliUi.PRIMARY_ORANGE);
        graphics.centeredText(font, choiceLabel(choice, choice.value().get()), x + width / 2, controlY + 4, AvaliUi.TEXT_PRIMARY);
    }

    private static Component choiceLabel(Choice choice, String option) {
        return AvaliUi.styled(Component.translatable("avalinexus.settings." + choice.key() + "." + option));
    }

    private int choiceWidth(Choice choice) {
        int widest = 0;
        for (String option : choice.options()) {
            widest = Math.max(widest, font.width(choiceLabel(choice, option)));
        }
        return Math.max(TOGGLE_MIN_WIDTH, widest + TOGGLE_PADDING * 2);
    }

    private Component sectionTitle(String key) {
        return AvaliUi.styled(Component.translatable("avalinexus.settings.section." + key)).withStyle(ChatFormatting.UNDERLINE);
    }

    private void renderTab(GuiGraphicsExtractor graphics, String key, boolean server, int mouseX, int mouseY) {
        int x = tabX(server);
        int y = tabY();
        boolean active = !searching() && serverTab == server;
        boolean hovered = inside(mouseX, mouseY, x, y, TAB_WIDTH, TAB_HEIGHT);
        graphics.fill(x - 1, y - 1, x + TAB_WIDTH + 1, y + TAB_HEIGHT + 1, hovered ? AvaliUi.ORANGE_GLOW : AvaliUi.PRIMARY_BORDER);
        graphics.fill(x, y, x + TAB_WIDTH, y + TAB_HEIGHT, active ? AvaliUi.PRIMARY_ORANGE : AvaliUi.SECONDARY_BORDER);
        graphics.centeredText(font, AvaliUi.styled(Component.translatable("avalinexus.settings.category." + key)), x + TAB_WIDTH / 2, y + 4,
            active ? AvaliUi.TEXT_PRIMARY : AvaliUi.TEXT_DISABLED);
    }

    private void renderSearch(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
        int x = left + PADDING;
        int y = searchY();
        int boxWidth = WIDTH - PADDING * 2;
        boolean hot = search.isFocused() || inside(mouseX, mouseY, x, y, boxWidth, SEARCH_HEIGHT);
        graphics.fill(x - 1, y - 1, x + boxWidth + 1, y + SEARCH_HEIGHT + 1, hot ? AvaliUi.ORANGE_GLOW : AvaliUi.PRIMARY_BORDER);
        graphics.fill(x, y, x + boxWidth, y + SEARCH_HEIGHT, AvaliUi.SECONDARY_BORDER);
    }

    private boolean startLocked(String key) {
        return !local && Config.START_SETTINGS.contains(key);
    }

    private String serverNote() {
        if (local) {
            return "avalinexus.settings.server.local";
        }
        if (serverValues == null) {
            return "avalinexus.settings.server.loading";
        }
        return serverEditable ? "avalinexus.settings.server.remote" : "avalinexus.settings.server.locked";
    }

    private void renderRow(GuiGraphicsExtractor graphics, String key, List<Line> lines, int y, int controlWidth, boolean enabled) {
        renderRow(graphics, key, "avalinexus.settings." + key + ".desc", lines, y, controlWidth, enabled);
    }

    private void renderRow(GuiGraphicsExtractor graphics, String key, String descKey, List<Line> lines, int y, int controlWidth, boolean enabled) {
        int x = left + PADDING;
        AvaliUi.panel(graphics, x, y, rowWidth(lines), ROW_HEIGHT - 4, AvaliUi.BACKDROP);
        AvaliUi.shadowedText(graphics, font, AvaliUi.styled(Component.translatable("avalinexus.settings." + key)), x + 6, y + 5,
            enabled ? AvaliUi.TEXT_PRIMARY : AvaliUi.TEXT_DISABLED);
        List<FormattedCharSequence> split = font.split(AvaliUi.reading(Component.translatable(descKey)),
            rowWidth(lines) - controlWidth - 20);
        if (!split.isEmpty()) {
            graphics.text(font, split.get(0), x + 6, y + 17, AvaliUi.TEXT_DISABLED, false);
        }
    }

    private void renderToggle(GuiGraphicsExtractor graphics, String key, Boolean on, boolean enabled, List<Line> lines, int y, boolean overList,
                              int mouseX, int mouseY) {
        int width = toggleWidth();
        renderRow(graphics, key, lines, y, width, enabled);
        int x = controlX(lines, width);
        int controlY = controlY(y);
        boolean hovered = enabled && overList && inside(mouseX, mouseY, x, controlY, width, CONTROL_HEIGHT);
        graphics.fill(x - 1, controlY - 1, x + width + 1, controlY + CONTROL_HEIGHT + 1, hovered ? AvaliUi.ORANGE_GLOW : AvaliUi.PRIMARY_BORDER);
        if (on == null) {
            graphics.fill(x, controlY, x + width, controlY + CONTROL_HEIGHT, AvaliUi.SECONDARY_BORDER);
            graphics.centeredText(font, "...", x + width / 2, controlY + 4, AvaliUi.TEXT_DISABLED);
            return;
        }
        int fill = !on ? AvaliUi.SECONDARY_BORDER : enabled ? AvaliUi.SUCCESS : AvaliUi.TEXT_DISABLED;
        graphics.fill(x, controlY, x + width, controlY + CONTROL_HEIGHT, fill);
        graphics.centeredText(font, toggleLabel(on), x + width / 2, controlY + 4, on && enabled ? AvaliUi.TEXT_PRIMARY : AvaliUi.TEXT_DISABLED);
    }

    private static Component toggleLabel(boolean on) {
        return AvaliUi.styled(Component.translatable(on ? "avalinexus.settings.on" : "avalinexus.settings.off"));
    }

    private int toggleWidth() {
        int widest = Math.max(font.width(toggleLabel(true)), font.width(toggleLabel(false)));
        return Math.max(TOGGLE_MIN_WIDTH, widest + TOGGLE_PADDING * 2);
    }

    private void renderSlider(GuiGraphicsExtractor graphics, Slider slider, List<Line> lines, int y, boolean overList, int mouseX, int mouseY) {
        Integer value = sliding == slider ? Integer.valueOf(slideValue) : sliderValue(slider);
        String managed = managed(slider);
        boolean enabled = editable(slider) && value != null && managed == null;
        renderRow(graphics, slider.key(), managed != null ? managed : "avalinexus.settings." + slider.key() + ".desc", lines, y,
            SLIDER_WIDTH, enabled);
        int x = controlX(lines, SLIDER_WIDTH);
        int controlY = controlY(y);
        boolean hovered = enabled && (sliding == slider || overList && inside(mouseX, mouseY, x, controlY, SLIDER_WIDTH, CONTROL_HEIGHT));
        graphics.fill(x - 1, controlY - 1, x + SLIDER_WIDTH + 1, controlY + CONTROL_HEIGHT + 1, hovered ? AvaliUi.ORANGE_GLOW : AvaliUi.PRIMARY_BORDER);
        graphics.fill(x, controlY, x + SLIDER_WIDTH, controlY + CONTROL_HEIGHT, AvaliUi.SECONDARY_BORDER);
        if (value == null) {
            graphics.centeredText(font, "...", x + SLIDER_WIDTH / 2, controlY + 4, AvaliUi.TEXT_DISABLED);
            return;
        }
        int filled = Math.round((float) (value - slider.min()) / (slider.max() - slider.min()) * SLIDER_WIDTH);
        graphics.fill(x, controlY, x + filled, controlY + CONTROL_HEIGHT, enabled ? AvaliUi.PRIMARY_ORANGE : AvaliUi.TEXT_DISABLED);
        graphics.centeredText(font, AvaliUi.styled(slider.format().text(value)), x + SLIDER_WIDTH / 2, controlY + 4, enabled ? AvaliUi.TEXT_PRIMARY : AvaliUi.TEXT_DISABLED);
    }

    private void renderScrollbar(GuiGraphicsExtractor graphics, List<Line> lines, int mouseX, int mouseY) {
        int max = maxScroll(lines);
        if (max == 0) {
            return;
        }
        int x = scrollbarX(lines);
        int y = listTop();
        graphics.fill(x, y, x + BAR_WIDTH, y + listHeight(), AvaliUi.PRIMARY_BORDER);
        int thumbHeight = thumbHeight(lines);
        int thumbY = y + Math.round((float) scroll / max * (listHeight() - thumbHeight));
        boolean hot = draggingBar || inside(mouseX, mouseY, x, y, BAR_WIDTH, listHeight());
        graphics.fill(x, thumbY, x + BAR_WIDTH, thumbY + thumbHeight, hot ? AvaliUi.ORANGE_GLOW : AvaliUi.PRIMARY_ORANGE);
    }

    private boolean editable(Slider slider) {
        return slider.client() || serverEditable && !startLocked(slider.key());
    }

    private String managed(Slider slider) {
        if (slider.cold() && ColdExposure.handledByToughAsNails()) {
            return "avalinexus.settings.toughasnails";
        }
        return !slider.client() && !local && serverDatapack.contains(slider.key()) ? "avalinexus.settings.datapack" : null;
    }

    private String serverValue(String key) {
        return local ? SettingsRegistry.get(key).get() : serverValues == null ? null : serverValues.get(key);
    }

    private Integer sliderValue(Slider slider) {
        String value = slider.client() ? SettingsRegistry.get(slider.key()).get() : serverValue(slider.key());
        if (value == null) {
            return null;
        }
        try {
            return Integer.parseInt(value);
        } catch (NumberFormatException e) {
            return null;
        }
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        double mouseX = event.x();
        double mouseY = event.y();
        for (boolean server : new boolean[] {false, true}) {
            if ((searching() || serverTab != server) && inside(mouseX, mouseY, tabX(server), tabY(), TAB_WIDTH, TAB_HEIGHT)) {
                if (!searching()) {
                    scrolls[serverTab ? 1 : 0] = scroll;
                }
                serverTab = server;
                search.setValue("");
                scroll = scrolls[serverTab ? 1 : 0];
                playClick();
                return true;
            }
        }
        if (!inside(mouseX, mouseY, left + PADDING, searchY(), WIDTH - PADDING * 2, SEARCH_HEIGHT)) {
            search.setFocused(false);
        } else {
            setFocused(search);
            search.setFocused(true);
            return super.mouseClicked(event, doubleClick);
        }
        List<Line> lines = lines();
        if (maxScroll(lines) > 0 && inside(mouseX, mouseY, scrollbarX(lines), listTop(), BAR_WIDTH, listHeight())) {
            draggingBar = true;
            dragBarTo(lines, mouseY);
            return true;
        }
        if (inside(mouseX, mouseY, left, listTop(), WIDTH, listHeight())) {
            int y = listTop() - scroll;
            for (Line line : lines) {
                if (line.kind() == Kind.ENTRY && clickEntry(line.entry(), lines, y, mouseX, mouseY)) {
                    return true;
                }
                y += line.height();
            }
        }
        if (inside(mouseX, mouseY, buttonX(), buttonY(), BUTTON_WIDTH, BUTTON_HEIGHT)) {
            playClick();
            onClose();
            return true;
        }
        return super.mouseClicked(event, doubleClick);
    }

    private boolean clickEntry(Entry entry, List<Line> lines, int y, double mouseX, double mouseY) {
        if (entry instanceof Toggle toggle && inside(mouseX, mouseY, controlX(lines, toggleWidth()), controlY(y), toggleWidth(), CONTROL_HEIGHT)) {
            toggle.value().set(!toggle.value().get());
            playClick();
            return true;
        }
        if (entry instanceof ServerToggle toggle && serverEditable && serverValue(toggle.key()) != null && !startLocked(toggle.key())
            && inside(mouseX, mouseY, controlX(lines, toggleWidth()), controlY(y), toggleWidth(), CONTROL_HEIGHT)) {
            commit(toggle.key(), String.valueOf(!Boolean.parseBoolean(serverValue(toggle.key()))));
            playClick();
            return true;
        }
        if (entry instanceof Choice choice && inside(mouseX, mouseY, controlX(lines, choiceWidth(choice)), controlY(y), choiceWidth(choice), CONTROL_HEIGHT)) {
            int next = (choice.options().indexOf(choice.value().get()) + 1) % choice.options().size();
            choice.value().set(choice.options().get(next));
            playClick();
            return true;
        }
        if (entry instanceof Slider slider && editable(slider) && managed(slider) == null && sliderValue(slider) != null
            && inside(mouseX, mouseY, controlX(lines, SLIDER_WIDTH), controlY(y), SLIDER_WIDTH, CONTROL_HEIGHT)) {
            sliding = slider;
            slideTo(lines, mouseX);
            return true;
        }
        return false;
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent event, double dragX, double dragY) {
        if (sliding != null) {
            slideTo(lines(), event.x());
            return true;
        }
        if (draggingBar) {
            dragBarTo(lines(), event.y());
            return true;
        }
        return super.mouseDragged(event, dragX, dragY);
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        if (sliding != null) {
            if (sliding.client()) {
                SettingsRegistry.get(sliding.key()).trySet(String.valueOf(slideValue));
            } else {
                commit(sliding.key(), String.valueOf(slideValue));
            }
            sliding = null;
            playClick();
        }
        draggingBar = false;
        return super.mouseReleased(event);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        scroll = Mth.clamp(scroll - (int) Math.signum(scrollY) * SCROLL_STEP, 0, maxScroll(lines()));
        return true;
    }

    private void slideTo(List<Line> lines, double mouseX) {
        float progress = Mth.clamp((float) (mouseX - controlX(lines, SLIDER_WIDTH)) / SLIDER_WIDTH, 0.0F, 1.0F);
        int raw = sliding.min() + Math.round(progress * (sliding.max() - sliding.min()) / sliding.step()) * sliding.step();
        slideValue = Mth.clamp(raw, sliding.min(), sliding.max());
    }

    private void commit(String key, String value) {
        if (local) {
            SettingsRegistry.get(key).trySet(value);
            return;
        }
        serverValues.put(key, value);
        ModNetworking.sendToServer(new ChangeSettingPayload(key, value));
    }

    private void dragBarTo(List<Line> lines, double mouseY) {
        float progress = (float) (mouseY - listTop() - thumbHeight(lines) / 2.0) / Math.max(1, listHeight() - thumbHeight(lines));
        scroll = Math.round(Mth.clamp(progress, 0.0F, 1.0F) * maxScroll(lines));
    }

    private List<Line> lines() {
        List<Line> lines = new ArrayList<>();
        if (!searching()) {
            addTab(lines, serverTab, false);
            return lines;
        }
        addTab(lines, false, true);
        addTab(lines, true, true);
        if (lines.isEmpty()) {
            lines.add(new Line(Kind.NOTE, "avalinexus.settings.search.empty", null, NOTE));
        }
        return lines;
    }

    private void addTab(List<Line> lines, boolean server, boolean filtered) {
        List<Line> found = new ArrayList<>();
        for (Section section : server ? SERVER : CLIENT) {
            List<Entry> matching = section.entries().stream().filter(entry -> !filtered || matches(section, entry)).toList();
            if (matching.isEmpty()) {
                continue;
            }
            found.add(new Line(Kind.SECTION, section.key(), null, SECTION));
            matching.forEach(entry -> found.add(new Line(Kind.ENTRY, entry.key(), entry, ROW_HEIGHT)));
        }
        if (found.isEmpty()) {
            return;
        }
        if (filtered) {
            lines.add(new Line(Kind.TITLE, "avalinexus.settings.category." + (server ? "server" : "client"), null, TITLE));
        }
        if (server) {
            lines.add(new Line(Kind.NOTE, serverNote(), null, NOTE));
        }
        lines.addAll(found);
    }

    private boolean matches(Section section, Entry entry) {
        return contains("avalinexus.settings." + entry.key()) || contains("avalinexus.settings." + entry.key() + ".desc")
            || contains("avalinexus.settings.section." + section.key());
    }

    private boolean contains(String key) {
        return Component.translatable(key).getString().toLowerCase(Locale.ROOT).contains(query);
    }

    private static int contentHeight(List<Line> lines) {
        int total = 0;
        for (Line line : lines) {
            total += line.height();
        }
        return total;
    }

    private static int tabHeight(List<Section> sections, boolean server) {
        int total = server ? NOTE : 0;
        for (Section section : sections) {
            total += SECTION + section.entries().size() * ROW_HEIGHT;
        }
        return total;
    }

    private int windowHeight() {
        int content = Math.max(tabHeight(CLIENT, false), tabHeight(SERVER, true));
        int wanted = HEADER + TABS + SEARCH + content + BUTTON_HEIGHT + PADDING * 2;
        return Math.min(wanted, height - SCREEN_MARGIN * 2);
    }

    private int searchY() {
        return top + HEADER + TABS;
    }

    private int listTop() {
        return searchY() + SEARCH;
    }

    private int listHeight() {
        return top + windowHeight() - BUTTON_HEIGHT - PADDING * 2 - listTop();
    }

    private int tabX(boolean server) {
        int start = left + (WIDTH - TAB_WIDTH * 2 - TAB_GAP) / 2;
        return server ? start + TAB_WIDTH + TAB_GAP : start;
    }

    private int tabY() {
        return top + HEADER;
    }

    private int maxScroll(List<Line> lines) {
        return Math.max(0, contentHeight(lines) - listHeight());
    }

    private int thumbHeight(List<Line> lines) {
        return Math.max(8, listHeight() * listHeight() / Math.max(1, contentHeight(lines)));
    }

    private int rowWidth(List<Line> lines) {
        return WIDTH - PADDING * 2 - (maxScroll(lines) > 0 ? BAR_WIDTH + 4 : 0);
    }

    private int scrollbarX(List<Line> lines) {
        return left + PADDING + rowWidth(lines) + 4;
    }

    private int controlX(List<Line> lines, int controlWidth) {
        return left + PADDING + rowWidth(lines) - 6 - controlWidth;
    }

    private static int controlY(int rowTop) {
        return rowTop + (ROW_HEIGHT - 4 - CONTROL_HEIGHT) / 2;
    }

    private int buttonX() {
        return left + (WIDTH - BUTTON_WIDTH) / 2;
    }

    private int buttonY() {
        return top + windowHeight() - PADDING - BUTTON_HEIGHT;
    }

    private static boolean inside(double x, double y, int areaX, int areaY, int width, int height) {
        return x >= areaX && x < areaX + width && y >= areaY && y < areaY + height;
    }

    private static void playClick() {
        Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(ModSounds.UI_CLICK.get(), 1.0F));
    }
}
