package com.yuhhamu.uniqueoption.forge;

import com.yuhhamu.uniqueoption.core.ConflictPolicy;
import com.yuhhamu.uniqueoption.core.InstalledKey;
import com.yuhhamu.uniqueoption.core.KeyCombo;
import net.minecraft.SharedConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Options;
import net.minecraftforge.client.settings.IKeyConflictContext;
import net.minecraftforge.client.settings.KeyConflictContext;
import net.minecraftforge.client.settings.KeyModifier;
import net.minecraftforge.fml.ModList;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** 起動中のゲームから、キーと導入済みModの情報を読み取る。 */
public final class GameKeys {
    private GameKeys() {
    }

    public static List<InstalledKey> installed(Options options) {
        List<InstalledKey> list = new ArrayList<>();
        for (KeyMapping m : options.keyMappings) {
            list.add(new InstalledKey(m.getName(), m.getCategory(), currentOf(m), contextOf(m)));
        }
        return list;
    }

    public static Set<String> loadedMods() {
        Set<String> mods = new HashSet<>();
        ModList.get().getMods().forEach(info -> mods.add(info.getModId()));
        return mods;
    }

    public static String mcVersion() {
        return SharedConstants.getCurrentVersion().getName();
    }

    static KeyCombo currentOf(KeyMapping m) {
        List<String> mods = new ArrayList<>();
        KeyModifier modifier = m.getKeyModifier();
        if (modifier != KeyModifier.NONE) {
            mods.add(modifier.name());
        }
        return new KeyCombo(m.getKey().getName(), mods);
    }

    static String contextOf(KeyMapping m) {
        IKeyConflictContext ctx = m.getKeyConflictContext();
        if (ctx == KeyConflictContext.UNIVERSAL) {
            return ConflictPolicy.Forge.UNIVERSAL;
        }
        if (ctx == KeyConflictContext.IN_GAME) {
            return "IN_GAME";
        }
        if (ctx == KeyConflictContext.GUI) {
            return "GUI";
        }
        return "CUSTOM:" + ctx.getClass().getName();
    }
}
