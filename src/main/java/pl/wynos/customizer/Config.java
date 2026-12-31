package pl.wynos.customizer;

import com.google.gson.Gson;
import net.fabricmc.loader.api.FabricLoader;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import java.util.zip.*;

public class Config {
    public static final Gson GSON = new Gson();
    public static final int MAX_PROFILES = 30;
    private static final String PREFIX = "CCAI1:";
    public static Data data = new Data();

    public static class Data {
        public Settings current = new Settings();
        public LinkedHashMap<String, Settings> profiles = new LinkedHashMap<>();
    }

    private static Path file() { return FabricLoader.getInstance().getConfigDir().resolve("customizer.json"); }

    public static void load() {
        try {
            if (Files.exists(file())) data = GSON.fromJson(Files.readString(file()), Data.class);
            if (data == null || data.current == null) data = new Data();
            if (data.profiles == null) data.profiles = new LinkedHashMap<>();
        } catch (Exception e) {
            data = new Data();
            try { Files.copy(file(), file().resolveSibling("customizer.broken.json"), StandardCopyOption.REPLACE_EXISTING); }
            catch (IOException ignored) { }
        }
        data.current.fix();
        data.profiles.values().forEach(Settings::fix);
    }

    public static void save() {
        try { Files.writeString(file(), GSON.toJson(data)); }
        catch (IOException e) { e.printStackTrace(); }
    }

    static String pack(byte[] bytes) {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        try (DeflaterOutputStream d = new DeflaterOutputStream(out)) { d.write(bytes); }
        catch (IOException e) { throw new UncheckedIOException(e); }
        return Base64.getEncoder().encodeToString(out.toByteArray());
    }

    static byte[] unpack(String text) throws IOException {
        try (InputStream in = new InflaterInputStream(new ByteArrayInputStream(Base64.getDecoder().decode(text)))) {
            return in.readNBytes(1_000_000);
        }
    }

    public static String export(Settings s) { return PREFIX + pack(GSON.toJson(s).getBytes(StandardCharsets.UTF_8)); }

    /** Returns null for an invalid code. */
    public static Settings importCode(String code) {
        try {
            code = code.trim();
            if (!code.startsWith(PREFIX)) return null;
            String json = new String(unpack(code.substring(PREFIX.length())), StandardCharsets.UTF_8);
            Settings s = GSON.fromJson(json, Settings.class);
            return s == null ? null : s.fix();
        } catch (Exception e) { return null; }
    }
}
