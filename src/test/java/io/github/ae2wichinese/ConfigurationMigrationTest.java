package io.github.ae2wichinese;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;
import static org.junit.Assert.*;

public class ConfigurationMigrationTest {
    @Rule public TemporaryFolder temporary = new TemporaryFolder();

    @Test
    public void preparesNewConfigurationDirectory() throws Exception {
        Path root = temporary.getRoot().toPath();
        Path target = ChineseMod.prepareConfiguration(root);
        assertEquals(root.resolve("ae2wichinese").resolve("ae2wichinese.cfg"), target);
        assertTrue(Files.isDirectory(target.getParent()));
        assertFalse(Files.exists(target));
    }

    @Test
    public void movesLegacyConfigurationWithoutChangingContents() throws Exception {
        Path root = temporary.getRoot().toPath();
        Path legacy = root.resolve("ae2wichinese.cfg");
        byte[] contents = "sources {\n    S:clientPack=names-zh_CN.json\n}\n".getBytes(StandardCharsets.UTF_8);
        Files.write(legacy, contents);
        Path target = ChineseMod.prepareConfiguration(root);
        assertArrayEquals(contents, Files.readAllBytes(target));
        assertFalse(Files.exists(legacy));
        assertEquals(target, ChineseMod.prepareConfiguration(root));
        assertArrayEquals(contents, Files.readAllBytes(target));
    }

    @Test
    public void preservesBothConfigurationsWhenTargetAlreadyExists() throws Exception {
        Path root = temporary.getRoot().toPath();
        Path legacy = root.resolve("ae2wichinese.cfg");
        Path target = ChineseMod.prepareConfiguration(root);
        byte[] oldContents = "legacy".getBytes(StandardCharsets.UTF_8);
        byte[] newContents = "current".getBytes(StandardCharsets.UTF_8);
        Files.write(legacy, oldContents);
        Files.write(target, newContents);
        assertEquals(target, ChineseMod.prepareConfiguration(root));
        assertArrayEquals(oldContents, Files.readAllBytes(legacy));
        assertArrayEquals(newContents, Files.readAllBytes(target));
    }
}
