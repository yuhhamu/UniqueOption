package com.yuhhamu.uniqueoption.core;

import java.util.List;

public interface ConflictPolicy {
    boolean supports(KeyCombo combo);

    boolean conflicts(KeyCombo combo, String context, List<Occupied> occupied);

    final class Occupied {
        public final KeyCombo combo;
        public final String context;

        public Occupied(KeyCombo combo, String context) {
            this.combo = combo;
            this.context = context;
        }
    }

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
