/**
 * File: ChoiceSetting.java
 * Author: Maxime66410
 * Created: 2026-12-18
 * Last Modified: 2026-12-18
 */
package org.furranystudio.avalinexus.settings;

import org.furranystudio.avalinexus.ConfigValue;

import java.util.List;

public final class ChoiceSetting implements SettingsRegistry.Setting {

    private final ConfigValue<String> value;
    private final List<String> options;

    public ChoiceSetting(ConfigValue<String> value, List<String> options) {
        this.value = value;
        this.options = options;
    }

    @Override
    public String get() {
        return value.get();
    }

    @Override
    public String trySet(String rawValue) {
        if (!options.contains(rawValue)) {
            return "'" + rawValue + "' is not a valid choice (use " + String.join("/", options) + ").";
        }
        value.set(rawValue);
        return null;
    }
}
