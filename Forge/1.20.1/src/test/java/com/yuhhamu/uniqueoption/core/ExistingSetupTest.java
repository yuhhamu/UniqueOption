package com.yuhhamu.uniqueoption.core;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ExistingSetupTest {
    private static final Set<String> MODS = new HashSet<String>(Arrays.asList("minecraft", "jei", "ae2", "justzoom"));
    private static final String JEI_SEARCH = "CUSTOM:mezz.jei.JeiContext#SEARCH";

    private static InstalledKey key(String name, String mod, KeyCombo current, String declared) {
        return new InstalledKey(name, "key.categories." + mod, current, KeyScene.of(name, declared));
    }

    private static KeyEntry entry(String id, String mod, KeyCombo main, KeyCombo... subs) {
        return new KeyEntry(id, mod, main, new ArrayList<KeyCombo>(Arrays.asList(subs)));
    }

    private static ModSettings priority(int value) {
        ModSettings s = new ModSettings();
        s.priority = value;
        return s;
    }

    private static Assignment find(List<Assignment> plan, String name) {
        for (Assignment a : plan) {
            if (a.key.name.equals(name)) {
                return a;
            }
        }
        throw new AssertionError(name);
    }

    private static List<Assignment> plan(Profile p, ConflictPolicy policy, InstalledKey... keys) {
        return KeyApplyPlanner.plan(p, "1.20.1", Arrays.asList(keys), MODS, policy, false);
    }

    @Test
    void undeclaredModKeyDoesNotTakeAKeyFromAScreenOnlyKey() {
        KeyCombo ctrlF = KeyCombo.of("key.keyboard.f", "CONTROL");
        Profile p = new Profile();
        p.mods.put("ae2", priority(1));
        p.keybinds.add(entry("key.ae2.wireless", "ae2", ctrlF));
        p.keybinds.add(entry("key.jei.focusSearch", "jei", ctrlF));
        List<Assignment> plan = plan(p, new ConflictPolicy.Forge(),
                key("key.ae2.wireless", "ae2", KeyCombo.UNBOUND, "UNIVERSAL"),
                key("key.jei.focusSearch", "jei", ctrlF, JEI_SEARCH));
        assertEquals(ctrlF, find(plan, "key.ae2.wireless").result);
        assertEquals(ctrlF, find(plan, "key.jei.focusSearch").result);
    }

    @Test
    void creativeToolbarKeyKeepsItsKeyNextToZoom() {
        KeyCombo c = KeyCombo.of("key.keyboard.c");
        Profile p = new Profile();
        p.mods.put("justzoom", priority(1));
        p.keybinds.add(entry("key.justzoom.zoom", "justzoom", c));
        p.keybinds.add(entry("key.saveToolbarActivator", "minecraft", c));
        List<Assignment> plan = plan(p, new ConflictPolicy.Forge(),
                key("key.justzoom.zoom", "justzoom", c, "UNIVERSAL"),
                key("key.saveToolbarActivator", "creative", c, "UNIVERSAL"));
        assertFalse(find(plan, "key.saveToolbarActivator").changed());
    }

    @Test
    void workingKeysAreNeverUnboundByKeysOutsideTheProfile() {
        KeyCombo left = KeyCombo.of("key.mouse.left");
        Profile p = new Profile();
        p.keybinds.add(entry("key.attack", "minecraft", left));
        p.keybinds.add(entry("key.jei.click", "jei", left));
        List<Assignment> plan = plan(p, new ConflictPolicy.Forge(),
                key("key.attack", "gameplay", left, "UNIVERSAL"),
                key("key.jei.click", "jei", left, "UNIVERSAL"),
                key("key.ae2.click", "ae2", left, "UNIVERSAL"));
        assertEquals(2, plan.size());
        for (Assignment a : plan) {
            assertFalse(a.changed());
            assertEquals(0, a.index);
        }
        assertTrue(Yielded.update(null, plan).isEmpty());
    }

    @Test
    void currentKeyStaysWhenTheMainKeyIsTaken() {
        KeyCombo g = KeyCombo.of("key.keyboard.g");
        KeyCombo h = KeyCombo.of("key.keyboard.h");
        Profile p = new Profile();
        p.keybinds.add(entry("key.jei.a", "jei", g));
        Assignment a = plan(p, new ConflictPolicy.Forge(),
                key("key.jei.a", "jei", h, "UNIVERSAL"),
                key("key.ae2.b", "ae2", g, "UNIVERSAL")).get(0);
        assertEquals(h, a.result);
        assertEquals(g, Yielded.update(null, Collections.singletonList(a)).get("key.jei.a").main);
    }

    @Test
    void keptKeyGivesWayToKeysOfTheProfile() {
        KeyCombo g = KeyCombo.of("key.keyboard.g");
        KeyCombo h = KeyCombo.of("key.keyboard.h");
        Profile p = new Profile();
        p.keybinds.add(entry("key.jei.a", "jei", g));
        p.keybinds.add(entry("key.justzoom.c", "justzoom", h));
        List<Assignment> plan = plan(p, new ConflictPolicy.Forge(),
                key("key.jei.a", "jei", h, "UNIVERSAL"),
                key("key.ae2.b", "ae2", g, "UNIVERSAL"),
                key("key.justzoom.c", "justzoom", KeyCombo.UNBOUND, "UNIVERSAL"));
        assertEquals(h, find(plan, "key.justzoom.c").result);
        assertEquals(KeyCombo.UNBOUND, find(plan, "key.jei.a").result);
    }

    @Test
    void keysThatAlreadySharedAKeyStayAsTheyWere() {
        KeyCombo g = KeyCombo.of("key.keyboard.g");
        KeyCombo h = KeyCombo.of("key.keyboard.h");
        Profile p = new Profile();
        p.keybinds.add(entry("key.jei.a", "jei", g));
        p.keybinds.add(entry("key.justzoom.c", "justzoom", h));
        for (Assignment a : plan(p, new ConflictPolicy.Forge(),
                key("key.jei.a", "jei", h, "UNIVERSAL"),
                key("key.ae2.b", "ae2", g, "UNIVERSAL"),
                key("key.justzoom.c", "justzoom", h, "UNIVERSAL"))) {
            assertFalse(a.changed());
        }
    }

    @Test
    void lowerPriorityKeyOnItsMainStillYieldsToHigherPriority() {
        KeyCombo g = KeyCombo.of("key.keyboard.g");
        Profile p = new Profile();
        p.mods.put("ae2", priority(1));
        p.keybinds.add(entry("key.ae2.b", "ae2", g));
        p.keybinds.add(entry("key.jei.a", "jei", g));
        List<Assignment> plan = plan(p, new ConflictPolicy.Forge(),
                key("key.jei.a", "jei", g, "UNIVERSAL"),
                key("key.ae2.b", "ae2", KeyCombo.UNBOUND, "UNIVERSAL"));
        assertEquals(g, find(plan, "key.ae2.b").result);
        assertEquals(KeyCombo.UNBOUND, find(plan, "key.jei.a").result);
    }

    @Test
    void scenesThatReallyOverlapStillConflict() {
        String hotbar = KeyScene.of("key.hotbar.1", "UNIVERSAL");
        assertTrue(KeyScene.overlap(hotbar, "GUI"));
        assertTrue(KeyScene.overlap("IN_GAME", hotbar));
        assertTrue(KeyScene.overlap("UNIVERSAL", hotbar));
        assertTrue(KeyScene.overlap("UNIVERSAL", "UNIVERSAL"));
        assertTrue(KeyScene.overlap("UNIVERSAL", "IN_GAME"));
        assertTrue(KeyScene.overlap(JEI_SEARCH, JEI_SEARCH));
        assertFalse(KeyScene.overlap("GUI", "IN_GAME"));
        assertFalse(KeyScene.overlap("UNIVERSAL", "GUI"));
    }

    @Test
    void savingAfterAConflictKeepsTheMainKey() {
        KeyCombo r = KeyCombo.of("key.keyboard.r");
        KeyCombo g = KeyCombo.of("key.keyboard.g");
        for (KeyCombo sub : new KeyCombo[]{null, g}) {
            Profile p = new Profile();
            p.mods.put("ae2", priority(1));
            p.keybinds.add(entry("key.ae2.open", "ae2", r));
            p.keybinds.add(sub == null ? entry("key.jei.show", "jei", r) : entry("key.jei.show", "jei", r, sub));
            List<Assignment> plan = plan(p, new ConflictPolicy.Forge(),
                    key("key.ae2.open", "ae2", r, "UNIVERSAL"), key("key.jei.show", "jei", r, "UNIVERSAL"));
            KeyCombo given = find(plan, "key.jei.show").result;
            assertEquals(sub == null ? KeyCombo.UNBOUND : sub, given);

            Map<String, Yielded> yielded = Yielded.update(null, plan);
            assertEquals(Collections.singleton("key.jei.show"), yielded.keySet());
            assertEquals(r, savedMain(p, given, yielded));
            assertEquals(r, savedMain(null, given, yielded));
            KeyCombo chosen = KeyCombo.of("key.keyboard.h");
            assertEquals(chosen, savedMain(p, chosen, yielded));
        }
    }

    private static KeyCombo savedMain(Profile base, KeyCombo current, Map<String, Yielded> yielded) {
        List<InstalledKey> now = Collections.singletonList(key("key.jei.show", "jei", current, "UNIVERSAL"));
        Profile saved = ProfileCapture.capture(base, "p", null, Collections.<String>emptyList(), now, MODS,
                "1.20.1", null, yielded).profile;
        for (KeyEntry e : saved.keybinds) {
            if (e.id.equals("key.jei.show")) {
                return e.main;
            }
        }
        throw new AssertionError();
    }

    @Test
    void aKeyThatGetsItsMainKeyBackIsForgotten() {
        KeyCombo r = KeyCombo.of("key.keyboard.r");
        InstalledKey jei = key("key.jei.show", "jei", KeyCombo.UNBOUND, "UNIVERSAL");
        Map<String, Yielded> before = Yielded.update(null,
                Collections.singletonList(new Assignment(jei, KeyCombo.UNBOUND, -1, r)));
        assertEquals(1, before.size());
        assertTrue(Yielded.update(before, Collections.singletonList(new Assignment(jei, r, 0, r))).isEmpty());
    }

    @Test
    void editingLoadsTheProfileAsWritten() {
        KeyCombo r = KeyCombo.of("key.keyboard.r");
        Profile p = new Profile();
        p.mods.put("ae2", priority(1));
        p.keybinds.add(entry("key.ae2.open", "ae2", r));
        p.keybinds.add(entry("key.jei.show", "jei", r));
        List<Assignment> plan = plan(p, new ConflictPolicy.AsWritten(),
                key("key.ae2.open", "ae2", r, "UNIVERSAL"), key("key.jei.show", "jei", r, "UNIVERSAL"));
        assertEquals(r, find(plan, "key.jei.show").result);
    }
}
