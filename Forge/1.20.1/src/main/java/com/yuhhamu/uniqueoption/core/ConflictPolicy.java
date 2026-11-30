package com.yuhhamu.uniqueoption.core;

import java.util.List;

/** ローダーごとのキー競合の考え方。 */
public interface ConflictPolicy {

    /** そのローダーで使えるキーか。修飾キー非対応のローダーでは、修飾キー付きを使えない。 */
    boolean supports(KeyCombo combo);

    /** comboを、contextのキーとして置いたとき、すでに使われているキーと競合するか。 */
    boolean conflicts(KeyCombo combo, String context, List<Occupied> occupied);

    /** すでに使われているキーと、そのコンテキスト。 */
    final class Occupied {
        public final KeyCombo combo;
        public final String context;

        public Occupied(KeyCombo combo, String context) {
            this.combo = combo;
            this.context = context;
        }
    }

    /**
     * Forge/NeoForge: キー競合コンテキストと修飾キーを見る。修飾キーは1つまで。
     * UNIVERSALは、すべてのコンテキストと競合する。ほかは、同じコンテキストどうしだけ競合する。
     */
    final class Forge implements ConflictPolicy {
        public static final String UNIVERSAL = "UNIVERSAL";

        @Override
        public boolean supports(KeyCombo combo) {
            return combo.mods().size() <= 1;
        }

        @Override
        public boolean conflicts(KeyCombo combo, String context, List<Occupied> occupied) {
            for (Occupied o : occupied) {
                if (combo.equals(o.combo) && contextsConflict(context, o.context)) {
                    return true;
                }
            }
            return false;
        }

        static boolean contextsConflict(String a, String b) {
            return UNIVERSAL.equals(a) || UNIVERSAL.equals(b) || (a != null && a.equals(b));
        }
    }

    /** Fabric/Quilt/バニラ: 修飾キーもコンテキストも無く、同じキーなら競合する。 */
    final class Plain implements ConflictPolicy {
        @Override
        public boolean supports(KeyCombo combo) {
            return combo.mods().isEmpty();
        }

        @Override
        public boolean conflicts(KeyCombo combo, String context, List<Occupied> occupied) {
            for (Occupied o : occupied) {
                if (combo.key().equals(o.combo.key())) {
                    return true;
                }
            }
            return false;
        }
    }
}
