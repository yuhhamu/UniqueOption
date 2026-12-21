package com.yuhhamu.uniqueoption.forge;

import com.yuhhamu.uniqueoption.core.InstalledKey;
import com.yuhhamu.uniqueoption.core.KeyCombo;
import com.yuhhamu.uniqueoption.core.KeyScene;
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

public final class GameKeys {
    private GameKeys() {
    }

    public static List<InstalledKey> installed(Options options) {
        List<InstalledKey> list = new ArrayList<>();
        for (KeyMapping m : options.keyMappings) {
            list.add(new InstalledKey(m.getName(), m.getCategory(), currentOf(m),
                    KeyScene.of(m.getName(), contextOf(m))));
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
            return KeyScene.UNIVERSAL;
        }
        if (ctx == KeyConflictContext.IN_GAME) {
            return KeyScene.IN_GAME;
        }
        if (ctx == KeyConflictContext.GUI) {
            return KeyScene.GUI;
        }
        String instance = ctx instanceof Enum<?> e ? e.name() : Integer.toHexString(System.identityHashCode(ctx));
        return KeyScene.CUSTOM_PREFIX + ctx.getClass().getName() + "#" + instance;
    }
}
