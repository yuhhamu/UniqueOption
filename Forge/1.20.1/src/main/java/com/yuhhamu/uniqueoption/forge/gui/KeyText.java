package com.yuhhamu.uniqueoption.forge.gui;

import com.mojang.blaze3d.platform.InputConstants;
import com.yuhhamu.uniqueoption.core.KeyCombo;
import net.minecraft.network.chat.Component;
import net.minecraftforge.client.settings.KeyModifier;

final class KeyText {
    private KeyText() {
    }

    static String of(KeyCombo combo) {
        if (combo == null || combo.isUnbound()) {
            return "-";
        }
        InputConstants.Key key;
        try {
            key = InputConstants.getKey(combo.key());
        } catch (IllegalArgumentException e) {
            return combo.toString();
        }
        Component name = key.getDisplayName();
        for (String mod : combo.mods()) {
            Component inner = name;
            name = KeyModifier.valueFromString(mod).getCombinedName(key, () -> inner);
        }
        return name.getString();
    }
}
