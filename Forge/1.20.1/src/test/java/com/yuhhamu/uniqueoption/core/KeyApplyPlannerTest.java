package com.yuhhamu.uniqueoption.core;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class KeyApplyPlannerTest {
    private static final Set<String> MODS = new HashSet<String>(Arrays.asList("minecraft", "jei", "example"));
    private static final ConflictPolicy FORGE = new ConflictPolicy.Forge();

    private static KeyCombo k(String key, String... mods) {
        return KeyCombo.of(key, mods);
    }

    private static InstalledKey ik(String name, String category, KeyCombo current, String ctx) {
        return new InstalledKey(name, category, current, ctx);
    }

    private static KeyEntry entry(String id, String mod, KeyCombo main, KeyCombo... subs) {
        return new KeyEntry(id, mod, main, new ArrayList<KeyCombo>(Arrays.asList(subs)));
    }

    private static Assignment find(List<Assignment> list, String name) {
        for (Assignment a : list) {
            if (a.key.name.equals(name)) {
                return a;
            }
        }
        throw new AssertionError("no assignment for " + name + " in " + list);
    }

    @Test
    void mainKeyIsUsedWhenFree() {
        Profile p = new Profile();
        p.keybinds.add(entry("key.jei.showRecipe", "jei", k("key.keyboard.r")));
        List<InstalledKey> installed = Collections.singletonList(
                ik("key.jei.showRecipe", "key.categories.jei", k("key.keyboard.u"), "UNIVERSAL"));
        Assignment a = find(KeyApplyPlanner.plan(p, "1.20.1", installed, MODS, FORGE, false), "key.jei.showRecipe");
        assertEquals(k("key.keyboard.r"), a.result);
        assertEquals(0, a.index);
    }

    @Test
    void backupKeyIsUsedWhenMainConflictsWithUnmanagedKey() {
        Profile p = new Profile();
        p.mods.put("minecraft", disabled());
        p.keybinds.add(entry("key.jei.showRecipe", "jei", k("key.keyboard.r"), k("key.keyboard.g")));
        List<InstalledKey> installed = Arrays.asList(
                ik("key.jei.showRecipe", "key.categories.jei", k("key.keyboard.u"), "UNIVERSAL"),
                ik("key.inventory", "key.categories.inventory", k("key.keyboard.r"), "IN_GAME"));
        Assignment a = find(KeyApplyPlanner.plan(p, "1.20.1", installed, MODS, FORGE, false), "key.jei.showRecipe");
        assertEquals(k("key.keyboard.g"), a.result);
        assertEquals(1, a.index);
    }

    @Test
    void ignoringUnmanagedKeysLetsMainKeyOverlap() {
        Profile p = new Profile();
        p.mods.put("minecraft", disabled());
        p.keybinds.add(entry("key.jei.showRecipe", "jei", k("key.keyboard.r"), k("key.keyboard.g")));
        List<InstalledKey> installed = Arrays.asList(
                ik("key.jei.showRecipe", "key.categories.jei", k("key.keyboard.u"), "UNIVERSAL"),
                ik("key.inventory", "key.categories.inventory", k("key.keyboard.r"), "IN_GAME"));
        Assignment a = find(KeyApplyPlanner.plan(p, "1.20.1", installed, MODS, FORGE, true), "key.jei.showRecipe");
        assertEquals(k("key.keyboard.r"), a.result);
        assertEquals(0, a.index);
    }

    @Test
    void currentKeyIsKeptWhenEveryCandidateConflicts() {
        Profile p = new Profile();
        p.mods.put("minecraft", disabled());
        p.keybinds.add(entry("key.jei.showRecipe", "jei", k("key.keyboard.r"), k("key.keyboard.g")));
        List<InstalledKey> installed = Arrays.asList(
                ik("key.jei.showRecipe", "key.categories.jei", k("key.keyboard.u"), "UNIVERSAL"),
                ik("key.a", "key.categories.misc", k("key.keyboard.r"), "UNIVERSAL"),
                ik("key.b", "key.categories.misc", k("key.keyboard.g"), "UNIVERSAL"),
                ik("key.c", "key.categories.misc", k("key.keyboard.u"), "UNIVERSAL"));
        Assignment a = find(KeyApplyPlanner.plan(p, "1.20.1", installed, MODS, FORGE, false), "key.jei.showRecipe");
        assertFalse(a.changed());
        assertEquals(-1, a.index);
    }

    @Test
    void higherPriorityModGetsTheKeyFirst() {
        Profile p = new Profile();
        ModSettings low = new ModSettings();
        low.priority = 10;
        ModSettings high = new ModSettings();
        high.priority = 90;
        p.mods.put("jei", low);
        p.mods.put("example", high);
        p.keybinds.add(entry("key.jei.showRecipe", "jei", k("key.keyboard.r"), k("key.keyboard.g")));
        p.keybinds.add(entry("key.example.action", "example", k("key.keyboard.r"), k("key.keyboard.h")));
        List<InstalledKey> installed = Arrays.asList(
                ik("key.jei.showRecipe", "key.categories.jei", k("key.keyboard.u"), "UNIVERSAL"),
                ik("key.example.action", "key.categories.example", k("key.keyboard.x"), "UNIVERSAL"));
        List<Assignment> plan = KeyApplyPlanner.plan(p, "1.20.1", installed, MODS, FORGE, false);
        assertEquals(k("key.keyboard.r"), find(plan, "key.example.action").result);
        assertEquals(k("key.keyboard.g"), find(plan, "key.jei.showRecipe").result);
        assertEquals("key.example.action", plan.get(0).key.name);
    }

    @Test
    void perKeyPriorityOverridesModPriority() {
        Profile p = new Profile();
        p.mods.put("minecraft", disabled());
        ModSettings jei = new ModSettings();
        jei.priority = 10;
        jei.keyPriorities.put("key.jei.showRecipe", 95);
        ModSettings example = new ModSettings();
        example.priority = 90;
        p.mods.put("jei", jei);
        p.mods.put("example", example);
        p.keybinds.add(entry("key.jei.showRecipe", "jei", k("key.keyboard.r"), k("key.keyboard.g")));
        p.keybinds.add(entry("key.example.action", "example", k("key.keyboard.r"), k("key.keyboard.h")));
        List<InstalledKey> installed = Arrays.asList(
                ik("key.jei.showRecipe", "key.categories.jei", k("key.keyboard.u"), "UNIVERSAL"),
                ik("key.example.action", "key.categories.example", k("key.keyboard.x"), "UNIVERSAL"));
        List<Assignment> plan = KeyApplyPlanner.plan(p, "1.20.1", installed, MODS, FORGE, false);
        assertEquals(k("key.keyboard.r"), find(plan, "key.jei.showRecipe").result);
        assertEquals(k("key.keyboard.h"), find(plan, "key.example.action").result);
        assertEquals(95, jei.priorityOf("key.jei.showRecipe"));
        assertEquals(10, jei.priorityOf("key.jei.other"));
    }

    @Test
    void samePriorityKeysAreSetTogether() {
        Profile p = new Profile();
        p.keybinds.add(entry("key.jei.showRecipe", "jei", k("key.keyboard.r"), k("key.keyboard.g")));
        p.keybinds.add(entry("key.example.action", "example", k("key.keyboard.r"), k("key.keyboard.h")));
        List<InstalledKey> installed = Arrays.asList(
                ik("key.jei.showRecipe", "key.categories.jei", k("key.keyboard.u"), "UNIVERSAL"),
                ik("key.example.action", "key.categories.example", k("key.keyboard.x"), "UNIVERSAL"));
        List<Assignment> plan = KeyApplyPlanner.plan(p, "1.20.1", installed, MODS, FORGE, false);
        assertEquals(k("key.keyboard.r"), find(plan, "key.jei.showRecipe").result);
        assertEquals(k("key.keyboard.r"), find(plan, "key.example.action").result);
    }

    @Test
    void lowerPriorityStillYieldsToTheSetOfHigherPriority() {
        Profile p = new Profile();
        ModSettings high = new ModSettings();
        high.priority = 90;
        p.mods.put("example", high);
        p.keybinds.add(entry("key.jei.showRecipe", "jei", k("key.keyboard.r"), k("key.keyboard.g")));
        p.keybinds.add(entry("key.example.action", "example", k("key.keyboard.r")));
        List<InstalledKey> installed = Arrays.asList(
                ik("key.jei.showRecipe", "key.categories.jei", k("key.keyboard.u"), "UNIVERSAL"),
                ik("key.example.action", "key.categories.example", k("key.keyboard.x"), "UNIVERSAL"));
        List<Assignment> plan = KeyApplyPlanner.plan(p, "1.20.1", installed, MODS, FORGE, false);
        assertEquals(k("key.keyboard.r"), find(plan, "key.example.action").result);
        assertEquals(k("key.keyboard.g"), find(plan, "key.jei.showRecipe").result);
    }

    @Test
    void captureWritesTheEditedBackupKeys() {
        Profile base = new Profile();
        base.keybinds.add(entry("key.jei.showRecipe", "jei", k("key.keyboard.r"), k("key.keyboard.t")));
        List<InstalledKey> installed = Arrays.asList(
                ik("key.jei.showRecipe", "key.categories.jei", k("key.keyboard.u"), "UNIVERSAL"),
                ik("key.example.action", "key.categories.example", k("key.keyboard.x"), "UNIVERSAL"));
        java.util.Map<String, List<KeyCombo>> subs = new java.util.HashMap<String, List<KeyCombo>>();
        subs.put(ProfileCapture.subsKey("jei", "key.jei.showRecipe"),
                Arrays.asList(k("key.keyboard.g"), k("key.keyboard.h", "CONTROL")));
        ProfileCapture.Result r = ProfileCapture.capture(base, "p", null, Collections.<String>emptyList(),
                installed, MODS, "1.20.1", subs, null);
        KeyEntry jei = null;
        KeyEntry example = null;
        for (KeyEntry e : r.profile.keybinds) {
            if (e.mod.equals("jei")) {
                jei = e;
            } else if (e.mod.equals("example")) {
                example = e;
            }
        }
        assertEquals(Arrays.asList(k("key.keyboard.g"), k("key.keyboard.h", "CONTROL")), jei.subs);
        assertEquals(k("key.keyboard.u"), jei.main);
        assertTrue(example.subs.isEmpty());
    }

    @Test
    void captureKeepsBackupKeysWhenNothingIsOverridden() {
        Profile base = new Profile();
        base.keybinds.add(entry("key.jei.showRecipe", "jei", k("key.keyboard.r"), k("key.keyboard.t")));
        List<InstalledKey> installed = Collections.singletonList(
                ik("key.jei.showRecipe", "key.categories.jei", k("key.keyboard.u"), "UNIVERSAL"));
        ProfileCapture.Result r = ProfileCapture.capture(base, "p", null, Collections.<String>emptyList(),
                installed, MODS, "1.20.1");
        assertEquals(Collections.singletonList(k("key.keyboard.t")), r.profile.keybinds.get(0).subs);
    }

    @Test
    void differentContextsDoNotConflict() {
        Profile p = new Profile();
        p.mods.put("minecraft", disabled());
        p.keybinds.add(entry("key.jei.showRecipe", "jei", k("key.keyboard.r")));
        List<InstalledKey> installed = Arrays.asList(
                ik("key.jei.showRecipe", "key.categories.jei", k("key.keyboard.u"), "GUI"),
                ik("key.inventory", "key.categories.inventory", k("key.keyboard.r"), "IN_GAME"));
        Assignment a = find(KeyApplyPlanner.plan(p, "1.20.1", installed, MODS, FORGE, false), "key.jei.showRecipe");
        assertEquals(k("key.keyboard.r"), a.result);
    }

    @Test
    void modifierKeysAreSkippedByPoliciesThatDoNotSupportThem() {
        Profile p = new Profile();
        p.keybinds.add(entry("key.jei.showRecipe", "jei", k("key.keyboard.r", "CONTROL"), k("key.keyboard.g")));
        List<InstalledKey> installed = Collections.singletonList(
                ik("key.jei.showRecipe", "key.categories.jei", k("key.keyboard.u"), "UNIVERSAL"));
        Assignment forge = find(KeyApplyPlanner.plan(p, "1.20.1", installed, MODS, FORGE, false), "key.jei.showRecipe");
        assertEquals(k("key.keyboard.r", "CONTROL"), forge.result);
        Assignment plain = find(KeyApplyPlanner.plan(p, "1.20.1", installed, MODS, new ConflictPolicy.Plain(), false),
                "key.jei.showRecipe");
        assertEquals(k("key.keyboard.g"), plain.result);
        assertEquals(1, plain.index);
    }

    @Test
    void aliasMapsAnOldKeyIdToTheSharedEntry() {
        Profile p = new Profile();
        ModSettings jei = new ModSettings();
        jei.keyAliases.put("key.jei.show_recipe", "key.jei.showRecipe");
        p.mods.put("jei", jei);
        p.keybinds.add(entry("key.jei.showRecipe", "jei", k("key.keyboard.r")));
        List<InstalledKey> installed = Collections.singletonList(
                ik("key.jei.show_recipe", "key.categories.jei", k("key.keyboard.u"), "UNIVERSAL"));
        Assignment a = find(KeyApplyPlanner.plan(p, "1.12.2", installed, MODS, FORGE, false), "key.jei.show_recipe");
        assertEquals(k("key.keyboard.r"), a.result);
    }

    @Test
    void versionScopedEntryOverridesSharedEntryOnlyForThatVersion() {
        Profile p = new Profile();
        p.keybinds.add(entry("key.example.action", "example", k("key.keyboard.x")));
        KeyEntry scoped = entry("key.example.action", "example", k("key.keyboard.z"));
        scoped.mc = "1.12.2";
        p.keybinds.add(scoped);
        List<InstalledKey> installed = Collections.singletonList(
                ik("key.example.action", "key.categories.example", k("key.keyboard.u"), "UNIVERSAL"));
        assertEquals(k("key.keyboard.z"),
                find(KeyApplyPlanner.plan(p, "1.12.2", installed, MODS, FORGE, false), "key.example.action").result);
        assertEquals(k("key.keyboard.x"),
                find(KeyApplyPlanner.plan(p, "1.20.1", installed, MODS, FORGE, false), "key.example.action").result);
    }

    @Test
    void modWithSharingOffUsesOnlyEntriesOfTheCurrentVersion() {
        Profile p = new Profile();
        ModSettings example = new ModSettings();
        example.shareAcrossVersions = false;
        p.mods.put("example", example);
        p.keybinds.add(entry("key.example.action", "example", k("key.keyboard.x")));
        KeyEntry scoped = entry("key.example.action", "example", k("key.keyboard.z"));
        scoped.mc = "1.12.2";
        p.keybinds.add(scoped);
        List<InstalledKey> installed = Collections.singletonList(
                ik("key.example.action", "key.categories.example", k("key.keyboard.u"), "UNIVERSAL"));
        assertTrue(KeyApplyPlanner.plan(p, "1.20.1", installed, MODS, FORGE, false).isEmpty());
        assertEquals(k("key.keyboard.z"),
                find(KeyApplyPlanner.plan(p, "1.12.2", installed, MODS, FORGE, false), "key.example.action").result);
    }

    @Test
    void keysOfDisabledModsAreLeftAlone() {
        Profile p = new Profile();
        p.mods.put("jei", disabled());
        p.keybinds.add(entry("key.jei.showRecipe", "jei", k("key.keyboard.r")));
        List<InstalledKey> installed = Collections.singletonList(
                ik("key.jei.showRecipe", "key.categories.jei", k("key.keyboard.u"), "UNIVERSAL"));
        assertTrue(KeyApplyPlanner.plan(p, "1.20.1", installed, MODS, FORGE, false).isEmpty());
    }

    @Test
    void profileRoundTripsThroughJson() {
        Profile p = new Profile();
        p.id = "main";
        p.keybinds.add(entry("key.jei.showRecipe", "jei", k("key.keyboard.r"), k("key.keyboard.r", "control")));
        Profile back = ProfileIO.fromJson(ProfileIO.toJson(p));
        assertEquals("main", back.id);
        assertEquals(k("key.keyboard.r", "CONTROL"), back.keybinds.get(0).subs.get(0));
    }

    @Test
    void identityResolvesVanillaModAndUnknownKeys() {
        assertEquals("minecraft", KeyIdentity.modOf("key.jump", "key.categories.movement", MODS));
        assertEquals("minecraft", KeyIdentity.modOf("key.hotbar.1", "key.categories.inventory", MODS));
        assertEquals("jei", KeyIdentity.modOf("key.jei.showRecipe", "key.categories.jei", MODS));
        assertEquals("example", KeyIdentity.modOf("key.something", "key.categories.example", MODS));
        assertEquals("unknown", KeyIdentity.modOf("key.other", "Other Mod", MODS));
    }

    private static ModSettings disabled() {
        ModSettings s = new ModSettings();
        s.enabled = false;
        return s;
    }
}
