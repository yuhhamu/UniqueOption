package com.yuhhamu.uniqueoption.core;

import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class OptionsAndFirstSeenTest {
    @Test
    void mergeReplacesAddsAndKeepsOthers() {
        List<String> lines = Arrays.asList("version:3465", "fov:0.5", "key_key.jump:key.keyboard.space", "guiScale:2");
        Map<String, String> values = new LinkedHashMap<String, String>();
        values.put("fov", "0.75");
        values.put("guiScale", "2");
        values.put("renderDistance", "16");
        values.put("version", "1");
        values.put("key_key.jump", "key.keyboard.g");
        OptionsMerger.Result r = OptionsMerger.merge(lines, values, Collections.<String>emptyList());
        assertEquals(Arrays.asList("version:3465", "fov:0.75", "key_key.jump:key.keyboard.space", "guiScale:2",
                "renderDistance:16"), r.lines);
        assertEquals(2, r.changed);
    }

    @Test
    void excludedItemsAreNotTouched() {
        List<String> lines = Arrays.asList("fov:0.5");
        Map<String, String> values = new LinkedHashMap<String, String>();
        values.put("fov", "0.75");
        OptionsMerger.Result r = OptionsMerger.merge(lines, values, Collections.singletonList("fov"));
        assertEquals(lines, r.lines);
        assertEquals(0, r.changed);
    }

    @Test
    void environmentItemsAreNeverManaged() {
        assertFalse(OptionsMerger.isManaged("lastServer"));
        assertFalse(OptionsMerger.isManaged("key_key.jump"));
        assertTrue(OptionsMerger.isManaged("fov"));
    }

    @Test
    void seenKeysAreDroppedFromTheProfile() {
        Set<String> mods = new HashSet<String>(Arrays.asList("minecraft", "jei"));
        Profile p = new Profile();
        p.keybinds.add(new KeyEntry("key.jump", "minecraft", KeyCombo.of("key.keyboard.g"),
                Collections.<KeyCombo>emptyList()));
        p.keybinds.add(new KeyEntry("key.jei.showRecipe", "jei", KeyCombo.of("key.keyboard.r"),
                Collections.<KeyCombo>emptyList()));
        List<InstalledKey> installed = Arrays.asList(
                new InstalledKey("key.jump", "key.categories.movement", KeyCombo.of("key.keyboard.space"), "IN_GAME"),
                new InstalledKey("key.jei.showRecipe", "key.categories.jei", KeyCombo.of("key.keyboard.u"), "UNIVERSAL"));
        Profile q = FirstSeen.unseenOnly(p, installed, mods, Collections.singletonList("key.jump"));
        assertEquals(1, q.keybinds.size());
        assertEquals("key.jei.showRecipe", q.keybinds.get(0).id);
    }

    @Test
    void aliasOfSeenKeyIsAlsoDropped() {
        Set<String> mods = new HashSet<String>(Arrays.asList("minecraft", "jei"));
        Profile p = new Profile();
        ModSettings jei = new ModSettings();
        jei.keyAliases.put("key.jei.show_recipe", "key.jei.showRecipe");
        p.mods.put("jei", jei);
        p.keybinds.add(new KeyEntry("key.jei.showRecipe", "jei", KeyCombo.of("key.keyboard.r"),
                Collections.<KeyCombo>emptyList()));
        List<InstalledKey> installed = Collections.singletonList(
                new InstalledKey("key.jei.show_recipe", "key.categories.jei", KeyCombo.of("key.keyboard.u"), "UNIVERSAL"));
        Profile q = FirstSeen.unseenOnly(p, installed, mods, Collections.singletonList("key.jei.show_recipe"));
        assertTrue(q.keybinds.isEmpty());
    }

    @Test
    void optionsSectionSurvivesJsonAndMissingSection() {
        Profile p = ProfileIO.fromJson("{\"id\":\"a\",\"keybinds\":[]}");
        assertTrue(p.options.values.isEmpty());
        p.options.values.put("fov", "0.75");
        assertEquals("0.75", ProfileIO.fromJson(ProfileIO.toJson(p)).options.values.get("fov"));
    }
}
