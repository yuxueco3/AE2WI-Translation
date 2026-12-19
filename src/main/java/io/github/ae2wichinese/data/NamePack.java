package io.github.ae2wichinese.data;

import java.util.LinkedHashMap;
import java.util.Map;

public final class NamePack {
    public int format = 1;
    public String minecraft = "1.7.10";
    public String language = "zh_CN";
    public Map<String, String> mods = new LinkedHashMap<>();
    public Map<String, String> translations = new LinkedHashMap<>();
    public Map<String, String> names = new LinkedHashMap<>();
    public Map<String, String> report = new LinkedHashMap<>();
}
