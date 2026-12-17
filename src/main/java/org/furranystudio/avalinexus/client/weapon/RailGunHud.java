/**
 * File: RailGunHud.java
 * Author: Maxime66410
 * Created: 2026-09-29
 * Last Modified: 2026-12-18
 */
package org.furranystudio.avalinexus.client.weapon;

import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.item.ItemStack;
import org.furranystudio.avalinexus.Config;
import org.furranystudio.avalinexus.client.ui.AvaliUi;
import org.furranystudio.avalinexus.item.weapon.RailGunItem;
import org.furranystudio.avalinexus.item.weapon.RailWeapons;

public final class RailGunHud {

    private static final int MIN_WIDTH = 86;
    private static final int HEIGHT = 34;
    private static final int MARGIN = 8;
    private static final int PADDING = 6;
    private static final int BAR_HEIGHT = 3;
    private static final int MAX_SCREEN_DIVISOR = 3;
    private static final String ELLIPSIS = "...";

    private RailGunHud() {
    }

    public static void render(GuiGraphicsExtractor graphics, DeltaTracker deltaTracker) {
        Minecraft minecraft = Minecraft.getInstance();
        LocalPlayer player = minecraft.player;
        if (player == null || minecraft.gui.screen() != null || !Config.AMMO_HUD.get()) {
            return;
        }
        ItemStack gun = RailGunClient.heldGun(player);
        if (gun.isEmpty()) {
            return;
        }
        RailGunItem item = (RailGunItem) gun.getItem();
        Font font = minecraft.font;
        Component name = AvaliUi.styled(gun.getHoverName());
        int screenWidth = minecraft.getWindow().getGuiScaledWidth();
        int maxWidth = Math.max(MIN_WIDTH, Math.min(screenWidth / MAX_SCREEN_DIVISOR, screenWidth - MARGIN * 2));
        int width = Math.min(maxWidth, Math.max(MIN_WIDTH, font.width(name) + PADDING * 2));
        int left = screenWidth - width - MARGIN;
        int top = minecraft.getWindow().getGuiScaledHeight() - HEIGHT - MARGIN;
        AvaliUi.panel(graphics, left, top, width, HEIGHT, AvaliUi.BACKDROP);

        AvaliUi.shadowedText(graphics, font, fit(font, name, width - PADDING * 2), left + PADDING, top + PADDING, AvaliUi.TEXT_SECONDARY);

        int ammo = RailGunItem.ammo(gun);
        int magazine = item.stats().magazine();
        int ammoColor = ammo == 0 ? AvaliUi.DANGER : AvaliUi.TEXT_PRIMARY;
        AvaliUi.shadowedText(graphics, font, Component.literal(ammo + " / " + magazine), left + PADDING, top + PADDING + 12, ammoColor);

        int reserve = item.usesMagazines() ? item.countMagazines(player.getInventory()) : RailGunItem.countQuills(player.getInventory());
        String spare = player.hasInfiniteMaterials() ? "∞" : String.valueOf(reserve);
        Component spareText = Component.literal(spare);
        AvaliUi.shadowedText(graphics, font, spareText, left + width - PADDING - font.width(spareText), top + PADDING + 12, AvaliUi.TEXT_DISABLED);

        if (RailGunItem.isReloading(gun)) {
            float progress = RailGunItem.reloadProgress(gun, player.level().getGameTime() + deltaTracker.getGameTimeDeltaPartialTick(false));
            int barLeft = left + PADDING;
            int barRight = left + width - PADDING;
            int barTop = top + HEIGHT - PADDING + 1 - BAR_HEIGHT;
            graphics.fill(barLeft, barTop, barRight, barTop + BAR_HEIGHT, AvaliUi.SECONDARY_BORDER);
            graphics.fill(barLeft, barTop, barLeft + Math.round(progress * (barRight - barLeft)), barTop + BAR_HEIGHT, AvaliUi.PRIMARY_ORANGE);
        }
    }

    private static FormattedCharSequence fit(Font font, Component text, int maxWidth) {
        if (font.width(text) <= maxWidth) {
            return text.getVisualOrderText();
        }
        Component ellipsis = AvaliUi.styled(ELLIPSIS);
        FormattedText cut = font.substrByWidth(text, Math.max(0, maxWidth - font.width(ellipsis)));
        return Language.getInstance().getVisualOrder(FormattedText.composite(cut, ellipsis));
    }
}
