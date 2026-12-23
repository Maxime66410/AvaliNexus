/**
 * File: ModTriggers.java
 * Author: Maxime66410
 * Created: 2026-12-23
 * Last Modified: 2026-12-23
 */
package org.furranystudio.avalinexus.advancement;

import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerPlayer;
import org.furranystudio.avalinexus.registry.ModRegistry;
import org.furranystudio.avalinexus.registry.RegistryEntry;

public final class ModTriggers {

    public static final String SHOP_BUY = "shop_buy";
    public static final String PACK_FRIEND = "pack_friend";
    public static final String RECRUIT = "recruit";
    public static final String HATCH = "hatch";
    public static final String CONCERT = "concert";
    public static final String PRESS = "press";
    public static final String REFINERY = "refinery";
    public static final String WORKBENCH = "workbench";
    public static final String RAIL_SHOT = "rail_shot";
    public static final String SNIPER = "sniper";

    public static final RegistryEntry<AvaliEventTrigger> AVALI_EVENT = ModRegistry.register(Registries.TRIGGER_TYPE, "avali_event",
        key -> new AvaliEventTrigger());

    private ModTriggers() {
    }

    public static void init() {
    }

    public static void event(ServerPlayer player, String event) {
        AVALI_EVENT.get().trigger(player, event);
    }
}
