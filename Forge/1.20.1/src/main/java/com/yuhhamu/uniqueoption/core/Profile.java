package com.yuhhamu.uniqueoption.core;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** プロファイル。試作の範囲では、Mod個別設定とキーバインドだけを持つ。 */
public final class Profile {
    public int schema = 1;
    public String id;
    public String name;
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
