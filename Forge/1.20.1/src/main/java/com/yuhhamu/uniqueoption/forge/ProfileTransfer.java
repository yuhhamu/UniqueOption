package com.yuhhamu.uniqueoption.forge;

import com.yuhhamu.uniqueoption.core.Profile;
import com.yuhhamu.uniqueoption.core.ProfileBundle;
import com.yuhhamu.uniqueoption.core.ProfileImport;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

/** プロファイルの書き出しと取り込み。専用フォルダの exports/ と imports/ を使う。 */
public final class ProfileTransfer {
    private ProfileTransfer() {
    }

    /** 取り込みの結果。 */
    public static final class Result {
        public int imported;
        /** 読めなかった、または形が合わなかった数。 */
        public int failed;
        /** このバージョンより新しい形式で、取り込めなかった数。 */
        public int newer;
        /** 取り込む対象のファイルが1つも無かった。 */
        public boolean noFiles;
    }

    public static Path exportDir() {
        return StorageDirs.globalDir().resolve("exports");
    }

    public static Path importDir() {
        return StorageDirs.globalDir().resolve("imports");
    }

    /** すべてのプロファイルを、1つのファイルへ書き出す。書いたファイルを返す。 */
    public static Path exportAll() throws IOException {
        List<Profile> list = new ArrayList<>();
        for (String id : ProfileStore.ids()) {
            try {
                list.add(ProfileStore.read(id));
            } catch (IOException | RuntimeException ignored) {
                // 読めないものは書き出さない
            }
        }
        if (list.isEmpty()) {
            throw new IOException("no profiles");
        }
        return write(list, "uniqueoption-" + stamp());
    }

    /** 1つのプロファイルを書き出す。ファイル名はプロファイルのid。 */
    public static Path exportOne(String id) throws IOException {
        List<Profile> list = new ArrayList<>();
        list.add(ProfileStore.read(id));
        return write(list, "uniqueoption-" + id + "-" + stamp());
    }

    private static String stamp() {
        return LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss"));
    }

    private static Path write(List<Profile> profiles, String baseName) throws IOException {
        Files.createDirectories(exportDir());
        Path file = exportDir().resolve(baseName + ".json");
        int n = 2;
        while (Files.exists(file)) {
            file = exportDir().resolve(baseName + "-" + n + ".json");
            n++;
        }
        Files.write(file, ProfileBundle.toJson(profiles).getBytes(StandardCharsets.UTF_8));
        return file;
    }

    /** imports/ にあるJSONをすべて取り込む。取り込めたファイルは imports/imported/ へ移す。 */
    public static Result importFolder() {
        List<Path> files = new ArrayList<>();
        Path dir = importDir();
        if (Files.isDirectory(dir)) {
            try (Stream<Path> s = Files.list(dir)) {
                s.filter(p -> Files.isRegularFile(p) && p.getFileName().toString().toLowerCase().endsWith(".json"))
                        .sorted().forEach(files::add);
            } catch (IOException ignored) {
                // 読めないときは、ファイルが無いものとして扱う
            }
        }
        return importFiles(files, true);
    }

    /** 指定のファイルを取り込む。画面へのドロップからも使う。 */
    public static Result importFiles(List<Path> files, boolean moveDone) {
        Result r = new Result();
        if (files.isEmpty()) {
            r.noFiles = true;
            return r;
        }
        for (Path file : files) {
            try {
                String text = new String(Files.readAllBytes(file), StandardCharsets.UTF_8);
                ProfileBundle.Parsed parsed = ProfileBundle.parse(text);
                r.newer += parsed.newer;
                r.failed += parsed.skipped;
                boolean noDefault = ProfileStore.defaultId() == null;
                List<ProfileImport.Planned> planned = ProfileImport.plan(parsed.profiles, ProfileStore.ids());
                for (ProfileImport.Planned p : planned) {
                    ProfileStore.write(p.id, p.profile);
                    r.imported++;
                    if (noDefault) {
                        // 既定が無いときの最初の1つは、起動時に適用する
                        ProfileStore.setDefault(p.id);
                        noDefault = false;
                    }
                }
                if (moveDone && !planned.isEmpty()) {
                    Path done = importDir().resolve("imported");
                    Files.createDirectories(done);
                    Files.move(file, done.resolve(file.getFileName().toString()), StandardCopyOption.REPLACE_EXISTING);
                }
            } catch (IOException | RuntimeException e) {
                r.failed++;
            }
        }
        return r;
    }
}
