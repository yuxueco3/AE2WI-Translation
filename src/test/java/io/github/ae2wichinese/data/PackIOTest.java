package io.github.ae2wichinese.data;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;
import static org.junit.Assert.*;

public class PackIOTest {
    @Rule public TemporaryFolder temporary = new TemporaryFolder();

    @Test
    public void roundTripAndInvalidReplacementPreservePreviousPack() throws Exception {
        Path path = temporary.getRoot().toPath().resolve("names.json");
        NamePack pack = new NamePack();
        pack.translations.put("tile.stone.name", "\u77f3\u5934");
        pack.names.put("item|minecraft:stone|0|none", "\u77f3\u5934");
        PackIO.write(path, pack);
        assertEquals(pack.names, PackIO.read(path).names);
        byte[] previous = Files.readAllBytes(path);
        pack.format = 99;
        try {
            PackIO.write(path, pack);
            fail("Unsupported format accepted");
        } catch (IllegalArgumentException expected) {
            assertArrayEquals(previous, Files.readAllBytes(path));
        }
    }

    @Test
    public void rejectsNullEntriesAndMalformedFile() throws Exception {
        Path path = temporary.getRoot().toPath().resolve("broken.json");
        Files.write(path, ("{\"format\":1,\"minecraft\":\"1.7.10\",\"language\":\"zh_CN\",\"mods\":{},"
            + "\"translations\":{\"bad\":null},\"names\":{},\"report\":{}}").getBytes(StandardCharsets.UTF_8));
        try {
            PackIO.read(path);
            fail("Null translation accepted");
        } catch (java.io.IOException expected) {
            assertTrue(expected.getMessage().contains("Expected string"));
        }
    }

    @Test
    public void rejectsMissingMetadataRatherThanApplyingDefaults() throws Exception {
        Path path = temporary.getRoot().toPath().resolve("incomplete.json");
        Files.write(path, "{}".getBytes(StandardCharsets.UTF_8));
        try {
            PackIO.read(path);
            fail("Missing metadata accepted");
        } catch (java.io.IOException expected) {
            assertTrue(expected.getMessage().contains("Missing name pack field"));
        }
    }
}
