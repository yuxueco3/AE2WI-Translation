package io.github.ae2wichinese.data;

import java.util.Collections;
import java.util.Map;

public final class TranslationScope implements AutoCloseable {
    private static final ThreadLocal<Map<String, String>> CURRENT = new ThreadLocal<>();
    private final Map<String, String> previous;

    public TranslationScope(Map<String, String> dictionary) {
        previous = CURRENT.get();
        CURRENT.set(dictionary);
    }

    public static String lookup(String key) {
        Map<String, String> dictionary = CURRENT.get();
        return dictionary == null ? null : dictionary.get(key);
    }

    public static Map<String, String> current() {
        Map<String, String> dictionary = CURRENT.get();
        return dictionary == null ? Collections.emptyMap() : dictionary;
    }

    @Override
    public void close() {
        if (previous == null) CURRENT.remove();
        else CURRENT.set(previous);
    }
}
