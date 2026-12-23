/**
 * File: Config.java
 * Author: Maxime66410
 * Created: 2026-09-27
 * Last Modified: 2026-12-23
 */
package org.furranystudio.avalinexus;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.furranystudio.avalinexus.settings.BoolSetting;
import org.furranystudio.avalinexus.settings.ChoiceSetting;
import org.furranystudio.avalinexus.settings.IntSetting;
import org.furranystudio.avalinexus.settings.SettingsRegistry;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

public final class Config {

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    public static final ConfigValue<Boolean> DEBUG_LOGGING = new ConfigValue<>("debugLogging", false); // Debugging the mod
    public static final ConfigValue<Boolean> AVALI_FONT_UI = new ConfigValue<>("avaliFontUi", true); // Custom title font
    public static final ConfigValue<Boolean> AVALI_FONT_READING = new ConfigValue<>("avaliFontReading", false); // Custom text font
    public static final ConfigValue<Integer> COLD_SPEED = new ConfigValue<>("coldSpeed", 100); // Speed biome cold
    public static final ConfigValue<Integer> LIQUID_COLD_SPEED = new ConfigValue<>("liquidColdSpeed", 100);// Speed liquid cold
    public static final ConfigValue<Boolean> AVALI_VISION = new ConfigValue<>("avaliVision", false);
    public static final ConfigValue<Integer> AVALI_VISION_DISTANCE = new ConfigValue<>("avaliVisionDistance", 16);
    public static final ConfigValue<Integer> AVALI_VISION_STRENGTH = new ConfigValue<>("avaliVisionStrength", 100);
    public static final ConfigValue<Boolean> AMMO_HUD = new ConfigValue<>("ammoHud", true);
    public static final ConfigValue<String> AVALI_NAMES = new ConfigValue<>("avaliNames", "look");
    public static final ConfigValue<Integer> AVALI_PACK_CHANCE = new ConfigValue<>("avaliPackChance", 100);
    public static final ConfigValue<Boolean> BREEDING = new ConfigValue<>("breeding", true);
    public static final ConfigValue<Integer> MAX_COMPANIONS = new ConfigValue<>("maxCompanions", 3);
    public static final ConfigValue<Boolean> ITEM_PICKUP = new ConfigValue<>("itemPickup", true);
    public static final ConfigValue<Boolean> AVALI_MUSIC = new ConfigValue<>("avaliMusic", true);
    public static final ConfigValue<Integer> RARE_SKIN_CHANCE = new ConfigValue<>("rareSkinChance", 100);
    public static final ConfigValue<Integer> REPUTATION_GAIN = new ConfigValue<>("reputationGain", 100);
    public static final ConfigValue<Integer> REPUTATION_LOSS = new ConfigValue<>("reputationLoss", 100);
    public static final ConfigValue<Integer> BUY_PRICES = new ConfigValue<>("buyPrices", 100);
    public static final ConfigValue<Integer> SELL_PRICES = new ConfigValue<>("sellPrices", 100);
    public static final ConfigValue<Integer> RESTOCK_DAYS = new ConfigValue<>("restockDays", 1);
    public static final ConfigValue<Boolean> VILLAGES = new ConfigValue<>("villages", true);
    public static final ConfigValue<Boolean> CAMPS = new ConfigValue<>("camps", true);
    public static final ConfigValue<Integer> VILLAGE_SPACING = new ConfigValue<>("villageSpacing", 40);
    public static final ConfigValue<Integer> CAMP_SPACING = new ConfigValue<>("campSpacing", 24);
    public static final ConfigValue<Integer> POLAR_TAIGA_WEIGHT = new ConfigValue<>("polarTaigaWeight", 3);
    public static final List<String> AVALI_NAMES_OPTIONS = List.of("look", "always", "never");

    public static final List<String> SERVER_SETTINGS = List.of("debugLogging", "coldSpeed", "liquidColdSpeed", "avaliPackChance", "breeding", "maxCompanions", "itemPickup", "avaliMusic", "rareSkinChance", "reputationGain", "reputationLoss", "buyPrices", "sellPrices", "restockDays", "villages", "camps", "villageSpacing", "campSpacing", "polarTaigaWeight");
    public static final List<String> START_SETTINGS = List.of("villages", "camps", "villageSpacing", "campSpacing", "polarTaigaWeight");

    private static final ConfigValue<?>[] VALUES = {
        DEBUG_LOGGING,
        AVALI_FONT_UI,
        AVALI_FONT_READING,
        COLD_SPEED,
        LIQUID_COLD_SPEED,
        AVALI_VISION,
        AVALI_VISION_DISTANCE,
        AVALI_VISION_STRENGTH,
        AMMO_HUD,
        AVALI_NAMES,
        AVALI_PACK_CHANCE,
        BREEDING,
        MAX_COMPANIONS,
        ITEM_PICKUP,
        AVALI_MUSIC,
        RARE_SKIN_CHANCE,
        REPUTATION_GAIN,
        REPUTATION_LOSS,
        BUY_PRICES,
        SELL_PRICES,
        RESTOCK_DAYS,
        VILLAGES,
        CAMPS,
        VILLAGE_SPACING,
        CAMP_SPACING,
        POLAR_TAIGA_WEIGHT
    };

    private Config() {
    }

    public static void registerSettings() {
        SettingsRegistry.register("debugLogging", new BoolSetting(DEBUG_LOGGING));
        SettingsRegistry.register("avaliFontUi", new BoolSetting(AVALI_FONT_UI));
        SettingsRegistry.register("avaliFontReading", new BoolSetting(AVALI_FONT_READING));
        SettingsRegistry.register("coldSpeed", new IntSetting(COLD_SPEED, 0, 500));
        SettingsRegistry.register("liquidColdSpeed", new IntSetting(LIQUID_COLD_SPEED, 0, 500));
        SettingsRegistry.register("avaliVision", new BoolSetting(AVALI_VISION));
        SettingsRegistry.register("avaliVisionDistance", new IntSetting(AVALI_VISION_DISTANCE, 4, 64));
        SettingsRegistry.register("avaliVisionStrength", new IntSetting(AVALI_VISION_STRENGTH, 0, 200));
        SettingsRegistry.register("ammoHud", new BoolSetting(AMMO_HUD));
        SettingsRegistry.register("avaliNames", new ChoiceSetting(AVALI_NAMES, AVALI_NAMES_OPTIONS));
        SettingsRegistry.register("avaliPackChance", new IntSetting(AVALI_PACK_CHANCE, 0, 100));
        SettingsRegistry.register("breeding", new BoolSetting(BREEDING));
        SettingsRegistry.register("maxCompanions", new IntSetting(MAX_COMPANIONS, 0, 10));
        SettingsRegistry.register("itemPickup", new BoolSetting(ITEM_PICKUP));
        SettingsRegistry.register("avaliMusic", new BoolSetting(AVALI_MUSIC));
        SettingsRegistry.register("rareSkinChance", new IntSetting(RARE_SKIN_CHANCE, 0, 500));
        SettingsRegistry.register("reputationGain", new IntSetting(REPUTATION_GAIN, 0, 500));
        SettingsRegistry.register("reputationLoss", new IntSetting(REPUTATION_LOSS, 0, 500));
        SettingsRegistry.register("buyPrices", new IntSetting(BUY_PRICES, 10, 500));
        SettingsRegistry.register("sellPrices", new IntSetting(SELL_PRICES, 10, 500));
        SettingsRegistry.register("restockDays", new IntSetting(RESTOCK_DAYS, 0, 30));
        SettingsRegistry.register("villages", new BoolSetting(VILLAGES));
        SettingsRegistry.register("camps", new BoolSetting(CAMPS));
        SettingsRegistry.register("villageSpacing", new IntSetting(VILLAGE_SPACING, 10, 200));
        SettingsRegistry.register("campSpacing", new IntSetting(CAMP_SPACING, 8, 200));
        SettingsRegistry.register("polarTaigaWeight", new IntSetting(POLAR_TAIGA_WEIGHT, 0, 15));
    }

    public static void load() {
        Path path = configPath();
        if (Files.exists(path)) {
            try {
                String json = Files.readString(path, StandardCharsets.UTF_8);
                JsonObject root = JsonParser.parseString(json).getAsJsonObject();
                for (ConfigValue<?> value : VALUES) {
                    applyIfPresent(value, root);
                }
                for (ConfigValue<?> value : VALUES) {
                    AvaliNexus.debug("Config {} = {}", value.key(), value.get());
                }
            } catch (IOException | RuntimeException e) {
                AvaliNexus.LOGGER.error("[AvaliNexus] Failed to read {}, using defaults.", path, e);
            }
        }
        save();
    }

    @SuppressWarnings("unchecked")
    private static void applyIfPresent(ConfigValue<?> value, JsonObject root) {
        if (!root.has(value.key())) {
            return;
        }
        Object defaultValue = value.defaultValue();
        if (defaultValue instanceof Integer) {
            ((ConfigValue<Integer>) value).setRaw(root.get(value.key()).getAsInt());
        } else if (defaultValue instanceof Boolean) {
            ((ConfigValue<Boolean>) value).setRaw(root.get(value.key()).getAsBoolean());
        } else if (defaultValue instanceof String) {
            String raw = root.get(value.key()).getAsString();
            if (value != AVALI_NAMES || AVALI_NAMES_OPTIONS.contains(raw)) {
                ((ConfigValue<String>) value).setRaw(raw);
            }
        }
    }

    public static void save() {
        JsonObject root = new JsonObject();
        for (ConfigValue<?> value : VALUES) {
            Object current = value.get();
            if (current instanceof Integer i) {
                root.addProperty(value.key(), i);
            } else if (current instanceof Boolean b) {
                root.addProperty(value.key(), b);
            } else if (current instanceof String s) {
                root.addProperty(value.key(), s);
            }
        }

        Path path = configPath();
        try {
            Files.createDirectories(path.getParent());
            Files.writeString(path, GSON.toJson(root), StandardCharsets.UTF_8);
        } catch (IOException e) {
            AvaliNexus.LOGGER.error("[AvaliNexus] Failed to write {}", path, e);
        }
    }

    private static Path configPath() {
        return Platform.getGameDir().resolve("config").resolve("avalinexus.json");
    }
}
