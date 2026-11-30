package com.yuhhamu.uniqueoption.core;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** プロファイルのoptions.txt項目。値は生の文字列で持つ。 */
public final class OptionsSection {
    public Map<String, String> values = new LinkedHashMap<String, String>();
    /** 一覧から除外した項目。適用でも触らない。 */
    public List<String> excluded = new ArrayList<String>();

    public OptionsSection() {
    }

    public boolean isExcluded(String key) {
        return excluded != null && excluded.contains(key);
    }

    public void setExcluded(String key, boolean value) {
        if (excluded == null) {
            excluded = new ArrayList<String>();
        }
        if (value) {
            if (!excluded.contains(key)) {
                excluded.add(key);
            }
        } else {
            excluded.remove(key);
        }
    }
}
