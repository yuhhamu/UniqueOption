package com.yuhhamu.uniqueoption.core;

import java.util.Map;

/** 起動時に適用するプロファイルの決め方。プロファイルのフラグで決め、名前では決めない。 */
public final class DefaultProfile {
    /** 以前の版が、名前で既定を決めていたときのid。フラグが一つも無いときだけ、既定として扱う。 */
    public static final String LEGACY_ID = "main";

    private DefaultProfile() {
    }

    /**
     * 既定のプロファイルのid。
     * フラグが立っているものがあればそれ(複数あれば、idの並びで先頭)。無ければ以前の版の main。どちらも無ければnull。
     *
     * @param profiles idからプロファイルへの対応(idの並び順)。読めなかったものは入れない
     */
    public static String resolve(Map<String, Profile> profiles) {
        for (Map.Entry<String, Profile> e : profiles.entrySet()) {
            if (e.getValue() != null && e.getValue().defaultProfile) {
                return e.getKey();
            }
        }
        return profiles.containsKey(LEGACY_ID) ? LEGACY_ID : null;
    }

    /** 保存してよい形にそろえる。指定のid以外のフラグを下ろし、変わったプロファイルのidを返す。idがnullなら、すべて下ろす。 */
    public static java.util.List<String> assign(Map<String, Profile> profiles, String id) {
        java.util.List<String> changed = new java.util.ArrayList<String>();
        for (Map.Entry<String, Profile> e : profiles.entrySet()) {
            boolean want = e.getKey().equals(id);
            if (e.getValue() != null && e.getValue().defaultProfile != want) {
                e.getValue().defaultProfile = want;
                changed.add(e.getKey());
            }
        }
        return changed;
    }
}
