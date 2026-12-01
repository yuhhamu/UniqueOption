package com.yuhhamu.uniqueoption.core;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** プロファイル。試作の範囲では、Mod個別設定とキーバインドだけを持つ。 */
public final class Profile {
    /** このバージョンが読み書きできるデータ形式。項目の追加だけなら上げない。壊れる変更のときだけ上げる。 */
    public static final int CURRENT_SCHEMA = 1;

    public int schema = CURRENT_SCHEMA;
    public String id;
    public String name;
    /** 起動時に適用するプロファイルかどうか。どの時点でも、立てるのは1つだけ。 */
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
