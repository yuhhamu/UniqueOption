package com.yuhhamu.uniqueoption.core;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

/** プロファイルのJSON読み書き。GsonはMinecraftが同梱するものを使う。 */
public final class ProfileIO {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    private ProfileIO() {
    }

    public static Profile fromJson(String json) {
        Profile p = GSON.fromJson(json, Profile.class);
        if (p == null) {
            throw new IllegalArgumentException("empty profile");
        }
        if (p.schema > Profile.CURRENT_SCHEMA) {
            throw new UnsupportedSchemaException(p.schema);
        }
        if (p.options == null) {
            p.options = new OptionsSection();
        }
        if (p.mods == null) {
            p.mods = new java.util.LinkedHashMap<String, ModSettings>();
        }
        if (p.keybinds == null) {
            p.keybinds = new java.util.ArrayList<KeyEntry>();
        }
        return p;
    }

    /** このバージョンより新しい形式のプロファイル。読み込まず、上書きもしない。 */
    public static final class UnsupportedSchemaException extends IllegalArgumentException {
        public final int schema;

        public UnsupportedSchemaException(int schema) {
            super("unsupported profile schema " + schema);
            this.schema = schema;
        }
    }

    public static String toJson(Profile p) {
        return GSON.toJson(p);
    }

    public static Profile read(Path file) throws IOException {
        return fromJson(new String(Files.readAllBytes(file), StandardCharsets.UTF_8));
    }

    public static void write(Profile p, Path file) throws IOException {
        if (file.getParent() != null) {
            Files.createDirectories(file.getParent());
        }
        Files.write(file, toJson(p).getBytes(StandardCharsets.UTF_8));
    }
}
