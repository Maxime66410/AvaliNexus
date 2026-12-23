/**
 * File: SliderFormat.java
 * Author: Maxime66410
 * Created: 2026-11-14
 * Last Modified: 2026-12-23
 */
package org.furranystudio.avalinexus.client.settings;

import net.minecraft.network.chat.Component;

import java.util.Locale;

public enum SliderFormat {
    PERCENT,
    BLOCKS,
    DECIMAL,
    NUMBER,
    DAYS,
    CHUNKS,
    WEIGHT;

    private static final float DECIMAL_SCALE = 10.0F;

    public Component text(int value) {
        return switch (this) {
            case PERCENT -> Component.literal(value + "%");
            case BLOCKS -> Component.translatable("avalinexus.settings.unit.blocks", value);
            case DECIMAL -> Component.literal(String.format(Locale.ROOT, "%.1f", value / DECIMAL_SCALE));
            case NUMBER -> Component.literal(String.valueOf(value));
            case DAYS -> value == 0 ? Component.translatable("avalinexus.settings.unit.never")
                : Component.translatable("avalinexus.settings.unit.days", value);
            case CHUNKS -> Component.translatable("avalinexus.settings.unit.chunks", value);
            case WEIGHT -> value == 0 ? Component.translatable("avalinexus.settings.unit.none") : Component.literal(String.valueOf(value));
        };
    }
}
