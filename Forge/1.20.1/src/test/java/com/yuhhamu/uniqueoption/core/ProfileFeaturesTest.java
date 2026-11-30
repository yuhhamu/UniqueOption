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
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ProfileFeaturesTest {
    private static final Set<String> MODS = new HashSet<String>(Arrays.asList("minecraft", "jei"));

    private static InstalledKey key(String name, String category, String combo, String context) {
        return new InstalledKey(name, category, KeyCombo.of(combo), context);
    }

    @Test
    void catalogChecksValueFormats() {
        assertNull(OptionsCatalog.check("fov", "0.75"));
        assertEquals("range", OptionsCatalog.check("fov", "70"));
        assertEquals("type", OptionsCatalog.check("autoJump", "yes"));
        assertNull(OptionsCatalog.check("guiScale", "2"));
        assertEquals("type", OptionsCatalog.check("guiScale", "2.5"));
        assertNull(OptionsCatalog.check("renderClouds", "\"true\""));
        assertEquals("type", OptionsCatalog.check("renderClouds", "true"));
        assertNull(OptionsCatalog.check("soundCategory_music", "1.0"));
        assertEquals("range", OptionsCatalog.check("soundCategory_music", "1.5"));
        assertNull(OptionsCatalog.check("someModOption", "anything"));
    }

    @Test
    void groupsCoverEveryKnownKind() {
        assertEquals("video", OptionsCatalog.groupOf("renderDistance"));
        assertEquals("sound", OptionsCatalog.groupOf("soundCategory_master"));
        assertEquals("chat", OptionsCatalog.groupOf("chatScale"));
        assertEquals("skin", OptionsCatalog.groupOf("modelPart_hat"));
        assertEquals("controls", OptionsCatalog.groupOf("mouseSensitivity"));
        assertEquals("other", OptionsCatalog.groupOf("unknownThing"));
        assertTrue(OptionsCatalog.GROUPS.contains(OptionsCatalog.groupOf("fov")));
    }

    @Test
    void mergeRejectsMalformedValuesAndKeepsTheFile() {
        List<String> lines = Arrays.asList("fov:0.5", "guiScale:2");
        java.util.Map<String, String> values = new java.util.LinkedHashMap<String, String>();
        values.put("fov", "70");
        values.put("guiScale", "3");
        OptionsMerger.Result r = OptionsMerger.merge(lines, values, Collections.<String>emptyList());
        assertEquals(Arrays.asList("fov:0.5", "guiScale:3"), r.lines);
        assertEquals(1, r.changed);
        assertEquals(Collections.singletonList("fov range"), r.rejected);
    }

    @Test
    void excludedToggleWorks() {
        OptionsSection s = new OptionsSection();
        s.setExcluded("fov", true);
        s.setExcluded("fov", true);
        assertTrue(s.isExcluded("fov"));
        assertEquals(1, s.excluded.size());
        s.setExcluded("fov", false);
        assertFalse(s.isExcluded("fov"));
    }

    @Test
    void nextFreeIdSkipsUsedOnes() {
        assertEquals("profile-1", ProfileIds.nextFree(Collections.<String>emptyList()));
        assertEquals("profile-3", ProfileIds.nextFree(Arrays.asList("profile-1", "profile-2", "main")));
        assertTrue(ProfileIds.isValid("profile-1"));
        assertFalse(ProfileIds.isValid("Bad Name"));
        assertFalse(ProfileIds.isValid(null));
    }

    @Test
    void captureBuildsANewProfileFromTheCurrentState() {
        List<String> lines = Arrays.asList("version:3465", "fov:0.75", "lastServer:", "autoJump:maybe",
                "key_key.jump:key.keyboard.g");
        List<InstalledKey> installed = Arrays.asList(
                key("key.jump", "key.categories.movement", "key.keyboard.g", "IN_GAME"),
                key("key.jei.showRecipe", "key.categories.jei", "key.keyboard.r", "UNIVERSAL"));
        ProfileCapture.Result r = ProfileCapture.capture(null, "profile-1", null, lines, installed, MODS, "1.20.1");
        assertEquals(1, r.options);
        assertEquals("0.75", r.profile.options.values.get("fov"));
        assertFalse(r.profile.options.values.containsKey("autoJump"));
        assertEquals(2, r.keys);
        assertEquals("minecraft", r.profile.keybinds.get(0).mod);
        assertEquals("jei", r.profile.keybinds.get(1).mod);
        assertEquals("profile-1", r.profile.name);
        assertNull(r.profile.keybinds.get(0).mc);
    }

    @Test
    void updateKeepsSubKeysExcludedItemsAndOtherVersions() {
        Profile base = new Profile();
        base.id = "main";
        base.name = "Main";
        base.options.values.put("fov", "0.5");
        base.options.excluded.add("fov");
        base.options.values.put("guiScale", "2");
        KeyEntry jump = new KeyEntry("key.jump", "minecraft", KeyCombo.of("key.keyboard.g"),
                new ArrayList<KeyCombo>(Collections.singletonList(KeyCombo.of("key.keyboard.h"))));
        KeyEntry old = new KeyEntry("key.jump", "minecraft", KeyCombo.of("key.keyboard.z"), null);
        old.mc = "1.12.2";
        base.keybinds.add(jump);
        base.keybinds.add(old);

        List<String> lines = Arrays.asList("fov:0.9", "guiScale:3");
        List<InstalledKey> installed = Collections.singletonList(
                key("key.jump", "key.categories.movement", "key.keyboard.space", "IN_GAME"));
        ProfileCapture.Result r = ProfileCapture.capture(base, "main", null, lines, installed, MODS, "1.20.1");

        assertEquals("0.5", r.profile.options.values.get("fov"));
        assertEquals("3", r.profile.options.values.get("guiScale"));
        assertEquals("Main", r.profile.name);
        assertEquals(2, r.profile.keybinds.size());
        assertEquals(KeyCombo.of("key.keyboard.space"), r.profile.keybinds.get(0).main);
        assertEquals(1, r.profile.keybinds.get(0).subs.size());
        assertEquals(KeyCombo.of("key.keyboard.z"), r.profile.keybinds.get(1).main);
        assertEquals("g", ProfileDiff.show(base.keybinds.get(0).main));
    }

    @Test
    void diffListsOnlyWhatWouldChange() {
        Profile p = new Profile();
        p.options.values.put("fov", "0.75");
        p.options.values.put("guiScale", "2");
        p.options.values.put("gamma", "0.5");
        p.options.excluded.add("gamma");
        p.keybinds.add(new KeyEntry("key.jump", "minecraft", KeyCombo.of("key.keyboard.g"),
                Collections.<KeyCombo>emptyList()));
        p.keybinds.add(new KeyEntry("key.inventory", "minecraft", KeyCombo.of("key.keyboard.e"),
                Collections.<KeyCombo>emptyList()));
        List<InstalledKey> installed = Arrays.asList(
                key("key.jump", "key.categories.movement", "key.keyboard.space", "IN_GAME"),
                key("key.inventory", "key.categories.inventory", "key.keyboard.e", "IN_GAME"));
        List<ProfileDiff.Item> items = ProfileDiff.compute(p, "1.20.1", Arrays.asList("fov:0.5", "guiScale:2", "gamma:1.0"),
                installed, MODS, new ConflictPolicy.Forge());
        assertEquals(2, items.size());
        assertFalse(items.get(0).key);
        assertEquals("fov", items.get(0).name);
        assertEquals("0.5", items.get(0).current);
        assertEquals("0.75", items.get(0).target);
        assertTrue(items.get(1).key);
        assertEquals("key.jump", items.get(1).name);
        assertEquals("space", items.get(1).current);
        assertEquals("g", items.get(1).target);
    }
}
