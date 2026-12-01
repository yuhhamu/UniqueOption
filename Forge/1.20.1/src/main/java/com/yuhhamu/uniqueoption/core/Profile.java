package com.yuhhamu.uniqueoption.core;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class Profile {
    public static final int CURRENT_SCHEMA = 1;

    public int schema = CURRENT_SCHEMA;
    public String id;
    public String name;

    public boolean defaultProfile;
    public OptionsSection options = new OptionsSection();
    public Map<String, ModSettings> mods = new LinkedHashMap<String, ModSettings>();
    public List<KeyEntry> keybinds = new ArrayList<KeyEntry>();

    public Profile() {
    }

    public ModSettings settingsOf(String mod) {
        ModSettings s = mods == null ? null : mods.get(mod);
        return s == null ? new ModSettings() : s;
    }
}
