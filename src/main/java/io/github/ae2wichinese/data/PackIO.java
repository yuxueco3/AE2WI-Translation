package io.github.ae2wichinese.data;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonParseException;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Map;

public final class PackIO {
    private static final Gson GSON = new GsonBuilder().disableHtmlEscaping().create();
    private static final long MAX_BYTES = 128L * 1024 * 1024;

    private PackIO() {}

    public static NamePack read(Path path) throws IOException {
        if (Files.size(path) > MAX_BYTES) throw new IOException("Name pack exceeds 128 MiB: " + path);
        try (Reader reader = Files.newBufferedReader(path, StandardCharsets.UTF_8)) {
            JsonElement json = new JsonParser().parse(reader);
            if (!json.isJsonObject()) throw new IllegalArgumentException("Expected a name pack object");
            JsonObject object = json.getAsJsonObject();
            for (String key : new String[] {"format", "minecraft", "language", "mods", "translations", "names", "report"}) {
                if (!object.has(key) || object.get(key).isJsonNull()) throw new IllegalArgumentException("Missing name pack field: " + key);
            }
            for (String key : new String[] {"mods", "translations", "names", "report"}) {
                if (!object.get(key).isJsonObject()) throw new IllegalArgumentException("Expected name pack map: " + key);
                for (Map.Entry<String, JsonElement> entry : object.getAsJsonObject(key).entrySet()) {
                    JsonElement value = entry.getValue();
                    if (!value.isJsonPrimitive() || !value.getAsJsonPrimitive().isString())
                        throw new IllegalArgumentException("Expected string value in " + key + ": " + entry.getKey());
                }
            }
            NamePack pack = GSON.fromJson(object, NamePack.class);
            validate(pack);
            return pack;
        } catch (JsonParseException | IllegalArgumentException e) {
            throw new IOException("Invalid name pack: " + path + ": " + e.getMessage(), e);
        }
    }

    public static void validate(NamePack pack) {
        if (pack == null || pack.format != 1 || !"1.7.10".equals(pack.minecraft)
                || !"zh_CN".equals(pack.language)) throw new IllegalArgumentException("Unsupported name pack format/game/language");
        validateMap(pack.mods);
        validateMap(pack.translations);
        validateMap(pack.names);
        validateMap(pack.report);
    }

    private static void validateMap(Map<String, String> values) {
        if (values == null) throw new IllegalArgumentException("Missing name pack map");
        for (Map.Entry<String, String> entry : values.entrySet()) {
            if (entry.getKey() == null || entry.getKey().isEmpty() || entry.getValue() == null)
                throw new IllegalArgumentException("Null value or empty key in name pack");
        }
    }

    public static void write(Path destination, NamePack pack) throws IOException {
        validate(pack);
        Path directory = destination.toAbsolutePath().getParent();
        Files.createDirectories(directory);
        Path temporary = Files.createTempFile(directory, "ae2wi-", ".tmp");
        try {
            try (Writer writer = Files.newBufferedWriter(temporary, StandardCharsets.UTF_8)) {
                GSON.toJson(pack, writer);
            }
            NamePack checked = read(temporary);
            if (checked.names.size() != pack.names.size() || checked.translations.size() != pack.translations.size())
                throw new IOException("Name pack verification count mismatch");
            Files.move(temporary, destination, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
        } finally {
            Files.deleteIfExists(temporary);
        }
    }
}
