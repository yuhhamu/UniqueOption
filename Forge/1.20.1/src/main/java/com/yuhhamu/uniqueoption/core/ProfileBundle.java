package com.yuhhamu.uniqueoption.core;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.util.ArrayList;
import java.util.List;

public final class ProfileBundle {
    public static final String FORMAT = "uniqueoption";
    public static final int SCHEMA = 1;
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    private ProfileBundle() {
    }

    public static final class Parsed {
        public final List<Profile> profiles = new ArrayList<Profile>();
        public int newer;

        public int skipped;
    }

    public static String toJson(List<Profile> profiles) {
        JsonObject root = new JsonObject();
        root.addProperty("format", FORMAT);
        root.addProperty("schema", SCHEMA);
        JsonArray array = new JsonArray();
        for (Profile p : profiles) {
            JsonObject o = GSON.toJsonTree(p).getAsJsonObject();
            o.addProperty("defaultProfile", false);
            array.add(o);
        }
        root.add("profiles", array);
        return GSON.toJson(root);
    }

    public static Parsed parse(String json) {
        JsonElement tree;
        try {
            tree = JsonParser.parseString(json);
        } catch (RuntimeException e) {
            throw new IllegalArgumentException("not json", e);
        }
        if (tree == null || !tree.isJsonObject()) {
            throw new IllegalArgumentException("not a profile file");
        }
        JsonObject root = tree.getAsJsonObject();
        Parsed result = new Parsed();
        if (root.has("profiles") && root.get("profiles").isJsonArray()) {
            if (root.has("schema") && root.get("schema").isJsonPrimitive() && root.get("schema").getAsInt() > SCHEMA) {
                result.newer = root.getAsJsonArray("profiles").size();
                return result;
            }
            for (JsonElement e : root.getAsJsonArray("profiles")) {
                add(result, e);
            }
            return result;
        }
        if (root.has("keybinds") || root.has("options") || root.has("mods")) {
            add(result, root);
            return result;
        }
        throw new IllegalArgumentException("not a profile file");
    }

    private static void add(Parsed result, JsonElement e) {
        try {
            result.profiles.add(ProfileIO.fromJson(GSON.toJson(e)));
        } catch (ProfileIO.UnsupportedSchemaException ex) {
            result.newer++;
        } catch (RuntimeException ex) {
            result.skipped++;
        }
    }
}
