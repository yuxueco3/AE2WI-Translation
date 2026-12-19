package io.github.ae2wichinese.web;

import java.io.IOException;
import java.io.InputStream;
import java.util.Collections;
import io.github.ae2wichinese.mixin.LateLoader;
import org.apache.commons.io.IOUtils;
import org.junit.Test;
import static org.junit.Assert.*;

public class WebTranslationsTest {
    @Test
    public void preservesOriginalResourcesOutsideSupportedPaths() throws Exception {
        String path = "/assets/ae2wichinese/web/zh-CN.json";
        try (InputStream original = getClass().getResourceAsStream(path);
                InputStream actual = WebTranslations.open(getClass(), path)) {
            assertArrayEquals(IOUtils.toByteArray(original), IOUtils.toByteArray(actual));
        }
        assertNull(WebTranslations.open(getClass(), "/assets/web/missing.js"));
        assertFalse(new LateLoader().getMixins(Collections.emptySet()).contains("WebHandlerMixin"));
        assertTrue(new LateLoader().getMixins(Collections.singleton("ae2webintegration")).contains("WebHandlerMixin"));
    }

    @Test
    public void rejectsUnexpectedUpstreamLayout() throws Exception {
        String path = "/assets/web/app/preferences.js";
        for (String source : new String[] { "changed upstream", "language: navigator.language.toLowerCase().startsWith('pl') ? 'pl' : 'en',\n"
                + "language: navigator.language.toLowerCase().startsWith('pl') ? 'pl' : 'en'," }) {
            try {
                WebTranslations.transform(path, source);
                fail("Unexpected layout accepted");
            } catch (IOException expected) {
                assertTrue(expected.getMessage().contains(path));
            }
        }
    }

    @Test
    public void addsPinyinSearchOnlyToResourceNameMatching() throws Exception {
        String path = "/assets/web/app/resource-helpers.js";
        String source = "return terms.every((term) => (term.startsWith('@') ? mod.includes(term.slice(1)) : text.includes(term)));";
        String transformed = WebTranslations.transform(path, source);
        assertTrue(transformed.startsWith("import { pinyin } from './ae2wi-pinyin-pro.js';"));
        assertTrue(transformed.contains("forms.full.includes(term) || forms.initials.includes(term)"));
        try {
            WebTranslations.transform(path, "unexpected upstream search implementation");
            fail("Unexpected resource search layout accepted");
        } catch (IOException expected) {
            assertTrue(expected.getMessage().contains(path));
        }
    }

    @Test
    public void transformsLoginStatusWithoutChangingCommandsOrCredentials() throws Exception {
        String source = "const message = 'Invalid password. Please try again.';\n"
            + "const appearance = `Switch to ${appearance === 'light' ? 'dark' : 'light'} mode`;\n"
            + "command.value = `/ae2webintegration auth ${token}`;\nusername.value = 'Admin';";
        String result = WebTranslations.transform("/assets/web/login.js", source);
        assertTrue(result.contains("translateLoginText('Invalid password. Please try again.')"));
        assertTrue(result.contains("command.value = `/ae2webintegration auth ${token}`;"));
        assertTrue(result.contains("username.value = 'Admin';"));
    }
}
