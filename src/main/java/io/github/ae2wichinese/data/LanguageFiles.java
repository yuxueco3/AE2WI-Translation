package io.github.ae2wichinese.data;

import java.io.BufferedReader;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Enumeration;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;
import java.util.zip.ZipInputStream;

public final class LanguageFiles {
    private static final Pattern NUMBER_FORMAT = Pattern.compile("%(\\d+\\$)?[\\d.]*[df]");

    private LanguageFiles() {}

    public static Map<String, String> parse(InputStream input) throws IOException {
        Map<String, String> result = new LinkedHashMap<>();
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(input, StandardCharsets.UTF_8))) {
            String line;
            while ((line = reader.readLine()) != null) {
                if (line.startsWith("\uFEFF")) line = line.substring(1);
                if (line.isEmpty() || line.charAt(0) == '#') continue;
                int split = line.indexOf('=');
                if (split <= 0) continue;
                result.put(line.substring(0, split), normalize(line.substring(split + 1)));
            }
        }
        return result;
    }

    public static String normalize(String value) {
        return NUMBER_FORMAT.matcher(value).replaceAll("%$1s");
    }

    private static boolean matches(String path, String language) {
        String normalized = path.replace('\\', '/');
        String lower = normalized.toLowerCase(java.util.Locale.ROOT);
        return lower.endsWith("/lang/" + language.toLowerCase(java.util.Locale.ROOT) + ".lang")
            && (lower.startsWith("assets/") || lower.contains("/assets/")
                || lower.startsWith("config/txloader/load/") || lower.startsWith("config/txloader/forceload/")
                || lower.contains("/config/txloader/load/") || lower.contains("/config/txloader/forceload/"));
    }

    private static int phase(String path) {
        String lower = path.replace('\\', '/').toLowerCase(java.util.Locale.ROOT);
        return lower.contains("/forceload/") ? 2 : lower.contains("/load/") ? 1 : 0;
    }

    public static Map<String, String> read(Path source, String language, boolean external) throws IOException {
        Map<String, String> result = new LinkedHashMap<>();
        if (!Files.exists(source)) throw new IOException("Language source does not exist: " + source);
        if (Files.isDirectory(source)) {
            List<Path> files = new ArrayList<>();
            try (Stream<Path> stream = Files.walk(source)) {
                stream.filter(Files::isRegularFile).forEach(files::add);
            }
            files.sort(Comparator.comparingInt((Path p) -> phase(source.relativize(p).toString()))
                .thenComparing(p -> source.relativize(p).toString()));
            for (Path file : files) {
                String relative = source.relativize(file).toString();
                if (matches(relative, language)) result.putAll(parse(Files.newInputStream(file)));
                else if (external && isGregTech(file.getFileName().toString(), language)) result.putAll(readGregTech(file));
            }
        } else if (source.toString().endsWith(".jar") || source.toString().endsWith(".zip")) {
            try (ZipFile zip = new ZipFile(source.toFile())) {
                List<ZipEntry> entries = new ArrayList<>();
                Enumeration<? extends ZipEntry> all = zip.entries();
                while (all.hasMoreElements()) {
                    ZipEntry entry = all.nextElement();
                    String name = entry.getName();
                    if (!entry.isDirectory() && (matches(name, language)
                        || external && isGregTech(name.substring(name.lastIndexOf('/') + 1), language))) entries.add(entry);
                }
                entries.sort(Comparator.comparingInt((ZipEntry e) -> phase(e.getName())).thenComparing(ZipEntry::getName));
                for (ZipEntry entry : entries) {
                    String name = entry.getName();
                    if (matches(name, language)) result.putAll(parse(zip.getInputStream(entry)));
                    else result.putAll(readGregTech(zip.getInputStream(entry), source + "!" + name));
                }
            }
        } else throw new IOException("Expected extracted directory, JAR or ZIP (extract 7z first): " + source);
        return result;
    }

    public static Map<String, String> read(InputStream archive, String language, boolean external) throws IOException {
        Map<String, String> result = new LinkedHashMap<>();
        List<Map.Entry<String, byte[]>> entries = new ArrayList<>();
        try (ZipInputStream zip = new ZipInputStream(archive)) {
            ZipEntry entry;
            while ((entry = zip.getNextEntry()) != null) {
                String name = entry.getName();
                boolean languageFile = matches(name, language);
                boolean gregTechFile = external
                    && isGregTech(name.substring(name.lastIndexOf('/') + 1), language);
                if (!entry.isDirectory() && (languageFile || gregTechFile)) {
                    ByteArrayOutputStream bytes = new ByteArrayOutputStream();
                    byte[] buffer = new byte[8192];
                    int count;
                    while ((count = zip.read(buffer)) != -1) {
                        if ((long) bytes.size() + count > 10L * 1024 * 1024)
                            throw new IOException("Language archive entry exceeds 10 MiB: " + name);
                        bytes.write(buffer, 0, count);
                    }
                    entries.add(new java.util.AbstractMap.SimpleImmutableEntry<>(name, bytes.toByteArray()));
                }
                zip.closeEntry();
            }
        }
        entries.sort(Comparator.comparingInt((Map.Entry<String, byte[]> e) -> phase(e.getKey()))
            .thenComparing(Map.Entry::getKey));
        for (Map.Entry<String, byte[]> entry : entries) {
            String name = entry.getKey();
            ByteArrayInputStream bytes = new ByteArrayInputStream(entry.getValue());
            if (matches(name, language)) result.putAll(parse(bytes));
            else result.putAll(readGregTech(bytes, name));
        }
        return result;
    }

    private static boolean isGregTech(String name, String language) {
        return "zh_CN".equalsIgnoreCase(language)
            && ("GregTech.lang".equalsIgnoreCase(name) || "GregTech_zh_CN.lang".equalsIgnoreCase(name));
    }

    public static Map<String, String> readGregTech(Path path) throws IOException {
        return readGregTech(Files.newInputStream(path), path.toString());
    }

    private static Map<String, String> readGregTech(InputStream input, String source) throws IOException {
        // GT uses Forge string properties, not Java Properties. Keep imports strictly read-only.
        Map<String, String> values = new LinkedHashMap<>();
        List<String> categories = new ArrayList<>();
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(input, StandardCharsets.UTF_8))) {
            String line;
            int number = 0;
            while ((line = reader.readLine()) != null) {
                number++;
                if (line.startsWith("\uFEFF")) line = line.substring(1);
                String trimmed = line.trim();
                if (trimmed.isEmpty() || trimmed.startsWith("#") || trimmed.startsWith("~CONFIG_VERSION:")) continue;
                if (trimmed.endsWith("{") && !trimmed.contains("=")) {
                    categories.add(unquote(trimmed.substring(0, trimmed.length() - 1).trim()));
                    continue;
                }
                if ("}".equals(trimmed)) {
                    if (categories.isEmpty()) throw new IOException("Unexpected closing category at " + source + ":" + number);
                    categories.remove(categories.size() - 1);
                    continue;
                }
                if (categories.size() == 1 && "languagefile".equalsIgnoreCase(categories.get(0))) {
                    if (!trimmed.startsWith("S:")) throw new IOException("Expected Forge S: language property at " + source + ":" + number);
                    boolean quoted = false;
                    int split = -1;
                    for (int i = 2; i < trimmed.length(); i++) {
                        char character = trimmed.charAt(i);
                        if (character == '"') quoted = !quoted;
                        else if (character == '=' && !quoted) { split = i; break; }
                    }
                    if (split <= 2 || quoted) throw new IOException("Malformed GT language property at " + source + ":" + number);
                    String key = unquote(trimmed.substring(2, split).trim());
                    if (key.isEmpty()) throw new IOException("Empty GT language key at " + source + ":" + number);
                    // Leading indentation is discarded; value content after '=' is otherwise literal.
                    String indented = line.substring(line.indexOf(trimmed.charAt(0)));
                    values.put(key, normalize(indented.substring(split + 1)));
                }
            }
        }
        if (!categories.isEmpty()) throw new IOException("Unclosed GT language category: " + source);
        if (values.isEmpty()) throw new IOException("No languagefile entries: " + source);
        return values;
    }

    private static String unquote(String value) throws IOException {
        if (value.startsWith("\"") && value.endsWith("\"") && value.length() >= 2) return value.substring(1, value.length() - 1);
        if (value.indexOf('"') >= 0) throw new IOException("Malformed quoted Forge property: " + value);
        return value;
    }
}
