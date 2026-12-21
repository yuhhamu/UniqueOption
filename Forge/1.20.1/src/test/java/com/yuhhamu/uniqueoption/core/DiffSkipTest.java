package com.yuhhamu.uniqueoption.core;

import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DiffSkipTest {
    private static final Set<String> MODS = new HashSet<String>(Arrays.asList("minecraft", "a", "b"));
    private static final KeyCombo C = KeyCombo.of("key.keyboard.c");
    private static final KeyCombo G = KeyCombo.of("key.keyboard.g");
    private static final KeyCombo X = KeyCombo.of("key.keyboard.x");

    private final List<InstalledKey> installed = Arrays.asList(
            new InstalledKey("key.a.one", "key.categories.a", C, KeyScene.IN_GAME),
            new InstalledKey("key.b.two", "key.categories.b", X, KeyScene.IN_GAME));
    private final List<String> lines = Arrays.asList("fov:0.5", "guiScale:2");

    private static Profile profile() {
        Profile p = new Profile();
        p.options.values.put("fov", "0.75");
        p.options.values.put("guiScale", "3");
        p.keybinds.add(new KeyEntry("key.a.one", "a", G, Collections.<KeyCombo>emptyList()));
        p.keybinds.add(new KeyEntry("key.b.two", "b", C, Collections.<KeyCombo>emptyList()));
        return p;
    }

    private List<ProfileDiff.Item> diff(DiffSkip skip) {
        return ProfileDiff.compute(profile(), "1.20.1", lines, installed, MODS, new ConflictPolicy.Forge(), skip);
    }

    @Test
    void untickedItemsStayInTheListInTheSamePlace() {
        DiffSkip skip = new DiffSkip();
        skip.toggle(false, "guiScale");
        skip.toggle(true, "key.b.two");
        List<ProfileDiff.Item> items = diff(skip);
        assertEquals(4, items.size());
        assertTrue(items.get(0).selected);
        assertFalse(items.get(1).selected);
        assertEquals("key.a.one", items.get(2).name);
        assertTrue(items.get(2).selected);
        assertEquals("key.b.two", items.get(3).name);
        assertFalse(items.get(3).selected);
        assertEquals(C, items.get(3).targetCombo);
    }

    @Test
    void untickedKeyKeepsItsKeyAndTheOthersAvoidIt() {
        DiffSkip skip = new DiffSkip();
        skip.toggle(true, "key.a.one");
        List<ProfileDiff.Item> items = diff(skip);
        assertEquals(3, items.size());
        assertEquals("key.a.one", items.get(2).name);
        skip.toggle(true, "key.a.one");
        assertEquals(C, diff(skip).get(3).targetCombo);
    }

    @Test
    void untickedItemsAreNotWrittenToTheProfile() {
        DiffSkip skip = new DiffSkip();
        skip.toggle(false, "fov");
        skip.toggle(true, "key.a.one");
        Profile saved = ProfileCapture.capture(profile(), "p", null, skip.linesToSave(lines),
                skip.keysToSave(installed), MODS, "1.20.1").profile;
        assertEquals("0.75", saved.options.values.get("fov"));
        assertEquals("2", saved.options.values.get("guiScale"));
        assertEquals(G, saved.keybinds.get(0).main);
        assertEquals(X, saved.keybinds.get(1).main);
    }

    @Test
    void keysFollowTheModPriorityUntilTheyGetTheirOwn() {
        ModSettings s = new ModSettings();
        s.priority = 2;
        assertEquals(2, s.priorityOf("k"));
        s.changeKeyPriority("k", 1);
        s.priority = 5;
        assertEquals(3, s.priorityOf("k"));
        s.changeKeyPriority("k", 2);
        s.priority = 7;
        assertEquals(7, s.priorityOf("k"));
    }
}
