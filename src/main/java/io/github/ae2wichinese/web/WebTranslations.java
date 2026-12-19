package io.github.ae2wichinese.web;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public final class WebTranslations {
    private static final String ROOT = "/assets/ae2wichinese/web/";
    private static final Map<String, byte[]> CACHE = new ConcurrentHashMap<>();
    private static final String IMPORT = "import ae2wiChinese from './ae2wi-zh-cn.js';\n";

    private WebTranslations() {}

    public static InputStream open(Class<?> owner, String path) throws IOException {
        if (!supported(path)) return owner.getResourceAsStream(path);
        byte[] bytes = CACHE.get(path);
        if (bytes == null) {
            synchronized (CACHE) {
                bytes = CACHE.get(path);
                if (bytes == null) {
                    String result;
                    if ("/assets/web/app/ae2wi-zh-cn.js".equals(path)) {
                        result = "export default " + resource("zh-CN.json") + ";\n";
                    } else if ("/assets/web/app/ae2wi-pinyin-pro.js".equals(path)) {
                        result = resource("pinyin-pro.js");
                    } else if ("/assets/web/app/ae2wi-login.js".equals(path)) {
                        result = resource("login.js");
                    } else if ("/assets/web/app/ae2wi-theme.js".equals(path)) {
                        result = resource("theme.js");
                    } else {
                        try (InputStream input = owner.getResourceAsStream(path)) {
                            if (input == null) throw new IOException("Missing upstream web resource: " + path);
                            result = transform(path, read(input));
                        }
                    }
                    bytes = result.getBytes(StandardCharsets.UTF_8);
                    CACHE.put(path, bytes);
                }
            }
        }
        return new ByteArrayInputStream(bytes);
    }

    private static boolean supported(String path) {
        return "/assets/web/app/ae2wi-zh-cn.js".equals(path)
            || "/assets/web/app/ae2wi-pinyin-pro.js".equals(path)
            || "/assets/web/app/ae2wi-login.js".equals(path)
            || "/assets/web/app/ae2wi-theme.js".equals(path)
            || "/assets/web/app/i18n.js".equals(path)
            || "/assets/web/app/preferences.js".equals(path)
            || "/assets/web/app/resource-helpers.js".equals(path)
            || "/assets/web/app/theme-dialog.js".equals(path)
            || "/assets/web/themes/default/translations.js".equals(path)
            || "/assets/web/themes/default/web-settings.js".equals(path)
            || "/assets/web/login.js".equals(path);
    }

    static String transform(String path, String source) throws IOException {
        switch (path) {
            case "/assets/web/app/i18n.js":
                source = replace(source, "function createTranslator(language, dictionaries) {",
                    "function createTranslator(language, dictionaries) {\n    if (/^zh(?:-|$)/i.test(language)) language = 'zh-CN';", path);
                return IMPORT + source + "\ntranslations['zh-CN'] = ae2wiChinese.common;\n";
            case "/assets/web/app/preferences.js":
                return replace(source, "language: navigator.language.toLowerCase().startsWith('pl') ? 'pl' : 'en',",
                    "language: /^zh(?:-|$)/i.test(navigator.language) ? 'zh-CN' : navigator.language.toLowerCase().startsWith('pl') ? 'pl' : 'en',", path);
            case "/assets/web/app/resource-helpers.js":
                source = replace(source,
                    "return terms.every((term) => (term.startsWith('@') ? mod.includes(term.slice(1)) : text.includes(term)));",
                    "return terms.every((term) => {\n"
                        + "        if (term.startsWith('@')) return mod.includes(term.slice(1));\n"
                        + "        if (text.includes(term)) return true;\n"
                        + "        if (!/^[a-z\\u00fcv]+$/i.test(term) || !/\\p{Script=Han}/u.test(name)) return false;\n"
                        + "        const forms = pinyinForms(name);\n"
                        + "        return forms.full.includes(term) || forms.initials.includes(term);\n"
                        + "    });", path);
                return "import { pinyin } from './ae2wi-pinyin-pro.js';\n"
                    + "const pinyinCache = new Map();\n"
                    + "function pinyinForms(name) {\n"
                    + "    let forms = pinyinCache.get(name);\n"
                    + "    if (!forms) {\n"
                    + "        forms = {\n"
                    + "            full: pinyin(name, { toneType: 'none', v: true, separator: '' }).toLowerCase(),\n"
                    + "            initials: pinyin(name, { toneType: 'none', v: true, pattern: 'first', separator: '' }).toLowerCase()\n"
                    + "        };\n"
                    + "        if (pinyinCache.size >= 20000) pinyinCache.clear();\n"
                    + "        pinyinCache.set(name, forms);\n"
                    + "    }\n"
                    + "    return forms;\n"
                    + "}\n" + source;
            case "/assets/web/themes/default/translations.js":
                return "import ae2wiChinese from '../../app/ae2wi-zh-cn.js';\n" + source
                    + "\ntranslations['zh-CN'] = ae2wiChinese.theme;\n";
            case "/assets/web/themes/default/web-settings.js":
                return replace(source, "<option value=\"en\">English</option>",
                    "<option value=\"zh-CN\">简体中文</option><option value=\"en\">English</option>", path);
            case "/assets/web/app/theme-dialog.js":
                source = replace(source, "return language().startsWith('pl') ? messages.pl : messages.en;",
                    "return /^zh(?:-|$)/i.test(language()) ? ae2wiChinese.dialog : language().startsWith('pl') ? messages.pl : messages.en;", path);
                source = replace(source, "find('#error').textContent = error;",
                    "find('#error').textContent = localizeThemeMessage(error, language());", path);
                source = replace(source, "find('#warning').textContent = state.warning;",
                    "find('#warning').textContent = localizeThemeMessage(state.warning, language());", path);
                source = replace(source, "const defaultName = state.choices.find((entry) => entry.key === state.serverDefault)?.name;",
                    "const choiceName = (entry) => entry?.source === 'builtin' ? localizeThemeMessage(entry.name, language()) : entry?.name;\n"
                    + "        const defaultName = choiceName(state.choices.find((entry) => entry.key === state.serverDefault));", path);
                source = replace(source, "${entry.name} — ${words[entry.source]}", "${choiceName(entry)} — ${words[entry.source]}", path);
                source = replace(source, "${active?.name ?? state.active}", "${choiceName(active) ?? state.active}", path);
                return IMPORT + "import { localizeThemeMessage } from './ae2wi-theme.js';\n" + source;
            case "/assets/web/login.js":
                JsonObject messages = new JsonParser().parse(resource("zh-CN.json")).getAsJsonObject().getAsJsonObject("login");
                for (Map.Entry<String, com.google.gson.JsonElement> entry : messages.entrySet()) {
                    String english = entry.getKey();
                    String quoted = "'" + english.replace("\\", "\\\\").replace("'", "\\'") + "'";
                    source = source.replace(quoted, "translateLoginText(" + quoted + ")");
                }
                source = replace(source, "`Switch to ${appearance === 'light' ? 'dark' : 'light'} mode`",
                    "translateLoginText(`Switch to ${appearance === 'light' ? 'dark' : 'light'} mode`)", path);
                return "import { translateLoginText, localizeLogin } from './app/ae2wi-login.js';\nlocalizeLogin();\n" + source;
            default:
                throw new IOException("Unsupported web translation resource: " + path);
        }
    }

    private static String replace(String source, String expected, String replacement, String path) throws IOException {
        int first = source.indexOf(expected);
        if (first < 0 || source.indexOf(expected, first + expected.length()) >= 0)
            throw new IOException("Unsupported upstream web resource layout: " + path);
        return source.substring(0, first) + replacement + source.substring(first + expected.length());
    }

    private static String resource(String name) throws IOException {
        try (InputStream input = WebTranslations.class.getResourceAsStream(ROOT + name)) {
            if (input == null) throw new IOException("Missing Chinese web resource: " + name);
            return read(input);
        }
    }

    private static String read(InputStream input) throws IOException {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        byte[] buffer = new byte[8192];
        int count;
        while ((count = input.read(buffer)) != -1) bytes.write(buffer, 0, count);
        return new String(bytes.toByteArray(), StandardCharsets.UTF_8);
    }
}
