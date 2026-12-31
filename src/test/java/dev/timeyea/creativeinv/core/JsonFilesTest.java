package dev.timeyea.creativeinv.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class JsonFilesTest {
    @TempDir
    Path dir;

    @Test
    void writeAtomicallyCreatesDirectoriesAndReplacesTheTarget() throws IOException {
        Path file = dir.resolve("nested/creativeinv-client.json");
        JsonFiles.writeAtomically(file, "{\"v\":1}");
        assertEquals("{\"v\":1}", Files.readString(file));

        JsonFiles.writeAtomically(file, "{\"v\":2}");
        assertEquals("{\"v\":2}", Files.readString(file));
        assertFalse(Files.exists(file.resolveSibling("creativeinv-client.json.tmp")));
    }

    @Test
    void backupCorruptKeepsTheUnreadableContent() throws IOException {
        Path file = dir.resolve("creativeinv-groups.json");
        Files.writeString(file, "{broken");

        JsonFiles.backupCorrupt(file);

        Path backup = dir.resolve("creativeinv-groups.json.corrupt");
        assertTrue(Files.isRegularFile(backup));
        assertEquals("{broken", Files.readString(backup));
    }

    @Test
    void backupCorruptIgnoresMissingFiles() {
        Path file = dir.resolve("missing.json");

        JsonFiles.backupCorrupt(file);

        assertFalse(Files.exists(dir.resolve("missing.json.corrupt")));
    }
}
