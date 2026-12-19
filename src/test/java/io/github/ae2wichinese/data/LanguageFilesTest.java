package io.github.ae2wichinese.data;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;
import java.util.zip.ZipEntry;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;
import static org.junit.Assert.*;

public class LanguageFilesTest {
    @Rule public TemporaryFolder temporary = new TemporaryFolder();

    @Test
    public void preservesEqualsAndLegacyNumericFormatting() throws Exception {
        Map<String, String> parsed = LanguageFiles.parse(new ByteArrayInputStream(
            ("\uFEFF# ignored\na=b=c\ncount=%2$04d %.2f\n").getBytes(StandardCharsets.UTF_8)));
        assertEquals("b=c", parsed.get("a"));
        assertEquals("%2$s %s", parsed.get("count"));
    }

    @Test
    public void loadsCaseVariantsAndForcedTxloaderAfterNormalResources() throws Exception {
        Path source = temporary.getRoot().toPath().resolve("translation.zip");
        try (ZipOutputStream zip = new ZipOutputStream(Files.newOutputStream(source))) {
            entry(zip, "release/config/txloader/forceload/override/lang/zh_CN.lang", "name=forced");
            entry(zip, "config/txloader/load/base/lang/zh_CN.lang", "name=normal");
            entry(zip, "assets/base/lang/zh_cn.lang", "name=embedded\nextra=extra");
        }
        Map<String, String> loaded = LanguageFiles.read(source, "zh_CN", true);
        assertEquals("forced", loaded.get("name"));
        assertEquals("extra", loaded.get("extra"));
    }

    @Test
    public void readsEmbeddedBundleAndGregTechConfigWithoutExtracting() throws Exception {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try (ZipOutputStream zip = new ZipOutputStream(bytes)) {
            entry(zip, "assets/base/lang/zh_CN.lang", "name=base");
            entry(zip, "config/txloader/load/base/lang/zh_CN.lang", "name=loaded");
            entry(zip, "config/txloader/forceload/base/lang/zh_CN.lang", "name=forced");
            entry(zip, "GregTech.lang", "# config\nlanguagefile {\n S:Material.iron=铁\n}\n");
        }
        Map<String, String> loaded = LanguageFiles.read(new ByteArrayInputStream(bytes.toByteArray()), "zh_CN", true);
        assertEquals("forced", loaded.get("name"));
        assertEquals("铁", loaded.get("Material.iron"));
    }

    private void entry(ZipOutputStream zip, String name, String content) throws Exception {
        zip.putNextEntry(new ZipEntry(name));
        zip.write(content.getBytes(StandardCharsets.UTF_8));
        zip.closeEntry();
    }

    @Test
    public void readsQuotedForgeKeysAndPreservesLiteralValuesWithoutChangingSource() throws Exception {
        Path path = temporary.getRoot().toPath().resolve("GregTech_zh_CN.lang");
        byte[] content = ("# Configuration file\nlanguagefile {\n S:\"key=a,b\"=value=literal  \n S:count=%02d\n}\n")
            .getBytes(StandardCharsets.UTF_8);
        Files.write(path, content);
        Map<String, String> values = LanguageFiles.readGregTech(path);
        assertEquals("value=literal  ", values.get("key=a,b"));
        assertEquals("%s", values.get("count"));
        assertArrayEquals(content, Files.readAllBytes(path));
    }

    @Test
    public void rejectsTruncatedForgeConfigWithoutRenamingIt() throws Exception {
        Path path = temporary.getRoot().toPath().resolve("GregTech.lang");
        byte[] content = "languagefile {\n S:name=value\n".getBytes(StandardCharsets.UTF_8);
        Files.write(path, content);
        try {
            LanguageFiles.readGregTech(path);
            fail("Truncated Forge file accepted");
        } catch (java.io.IOException expected) {
            assertTrue(expected.getMessage().contains("Unclosed"));
            assertArrayEquals(content, Files.readAllBytes(path));
        }
    }
}
