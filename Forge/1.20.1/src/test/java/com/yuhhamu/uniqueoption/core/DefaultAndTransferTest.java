package com.yuhhamu.uniqueoption.core;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DefaultAndTransferTest {
    private static Profile profile(String id, boolean def) {
        Profile p = new Profile();
        p.id = id;
        p.name = id;
        p.defaultProfile = def;
        return p;
    }

    private static Map<String, Profile> map(Profile... ps) {
        Map<String, Profile> m = new LinkedHashMap<String, Profile>();
        for (Profile p : ps) {
            m.put(p.id, p);
        }
        return m;
    }

    @Test
    void flagDecidesTheDefault() {
        assertEquals("profile-2", DefaultProfile.resolve(map(profile("profile-1", false), profile("profile-2", true))));
        assertNull(DefaultProfile.resolve(map(profile("profile-1", false))));
        assertNull(DefaultProfile.resolve(map()));
    }

    @Test
    void nameDoesNotMatterWhenAFlagExists() {
        assertEquals("profile-1", DefaultProfile.resolve(map(profile("main", false), profile("profile-1", true))));
    }

    @Test
    void legacyMainIsTheDefaultOnlyWithoutAnyFlag() {
        assertEquals("main", DefaultProfile.resolve(map(profile("main", false), profile("profile-1", false))));
    }

    @Test
    void assignKeepsOnlyOneFlag() {
        Map<String, Profile> m = map(profile("a", true), profile("b", false), profile("c", true));
        List<String> changed = DefaultProfile.assign(m, "b");
        assertEquals(Arrays.asList("a", "b", "c"), changed);
        assertFalse(m.get("a").defaultProfile);
        assertTrue(m.get("b").defaultProfile);
        assertFalse(m.get("c").defaultProfile);
        assertEquals(0, DefaultProfile.assign(m, "b").size());
        DefaultProfile.assign(m, null);
        assertNull(DefaultProfile.resolve(m));
    }

    @Test
    void captureKeepsTheFlag() {
        Profile base = profile("p", true);
        ProfileCapture.Result r = ProfileCapture.capture(base, "p", null, new ArrayList<String>(),
                new ArrayList<InstalledKey>(), new java.util.HashSet<String>(), "1.20.1");
        assertTrue(r.profile.defaultProfile);
        ProfileCapture.Result fresh = ProfileCapture.capture(null, "q", null, new ArrayList<String>(),
                new ArrayList<InstalledKey>(), new java.util.HashSet<String>(), "1.20.1");
        assertFalse(fresh.profile.defaultProfile);
    }

    @Test
    void oldFilesWithoutTheFlagStillRead() {
        Profile p = ProfileIO.fromJson("{\"schema\":1,\"id\":\"x\",\"name\":\"x\",\"keybinds\":[]}");
        assertFalse(p.defaultProfile);
    }

    @Test
    void newerSchemaIsRefused() {
        assertThrows(ProfileIO.UnsupportedSchemaException.class,
                () -> ProfileIO.fromJson("{\"schema\":2,\"id\":\"x\"}"));
    }

    @Test
    void unknownFieldsDoNotBreakReading() {
        Profile p = ProfileIO.fromJson("{\"schema\":1,\"id\":\"x\",\"future\":{\"a\":1}}");
        assertEquals("x", p.id);
    }

    @Test
    void bundleRoundTripsAndClearsTheFlag() {
        Profile a = profile("profile-1", true);
        a.mods.put("minecraft", new ModSettings());
        a.mods.get("minecraft").keyPriorities.put("key.forward", 3);
        Profile b = profile("profile-2", false);
        ProfileBundle.Parsed parsed = ProfileBundle.parse(ProfileBundle.toJson(Arrays.asList(a, b)));
        assertEquals(2, parsed.profiles.size());
        assertEquals(0, parsed.newer);
        assertFalse(parsed.profiles.get(0).defaultProfile);
        assertEquals(3, parsed.profiles.get(0).mods.get("minecraft").priorityOf("key.forward"));
        assertTrue(a.defaultProfile);
    }

    @Test
    void singleProfileFileIsAccepted() {
        Profile a = profile("profile-1", true);
        ProfileBundle.Parsed parsed = ProfileBundle.parse(ProfileIO.toJson(a));
        assertEquals(1, parsed.profiles.size());
        assertEquals("profile-1", parsed.profiles.get(0).id);
    }

    @Test
    void newerBundleAndNewerProfilesAreCountedNotRead() {
        ProfileBundle.Parsed whole = ProfileBundle.parse("{\"format\":\"uniqueoption\",\"schema\":9,\"profiles\":[{},{}]}");
        assertEquals(2, whole.newer);
        assertEquals(0, whole.profiles.size());
        ProfileBundle.Parsed mixed = ProfileBundle.parse(
                "{\"format\":\"uniqueoption\",\"schema\":1,\"profiles\":[{\"schema\":1,\"id\":\"a\",\"keybinds\":[]},{\"schema\":5,\"id\":\"b\"}]}");
        assertEquals(1, mixed.profiles.size());
        assertEquals(1, mixed.newer);
    }

    @Test
    void notAProfileFileIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> ProfileBundle.parse("not json"));
        assertThrows(IllegalArgumentException.class, () -> ProfileBundle.parse("[1,2]"));
        assertThrows(IllegalArgumentException.class, () -> ProfileBundle.parse("{\"hello\":1}"));
    }

    @Test
    void importNeverOverwritesAndKeepsNames() {
        Profile a = profile("profile-1", true);
        a.name = "配信用";
        Profile b = profile("my-set", false);
        Profile c = new Profile();
        c.id = "Bad Id!";
        List<ProfileImport.Planned> planned = ProfileImport.plan(Arrays.asList(a, b, c),
                Arrays.asList("profile-1", "profile-2"));
        assertEquals("profile-3", planned.get(0).id);
        assertEquals("配信用", planned.get(0).profile.name);
        assertFalse(planned.get(0).profile.defaultProfile);
        assertEquals("my-set", planned.get(1).id);
        assertEquals("profile-4", planned.get(2).id);
        assertEquals("Bad Id!", planned.get(2).profile.name);
    }
}
