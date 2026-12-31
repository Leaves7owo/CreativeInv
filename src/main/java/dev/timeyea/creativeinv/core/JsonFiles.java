package dev.timeyea.creativeinv.core;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;

/**
 * Small JSON persistence helpers shared by the client config files. Writes go through
 * a sibling temp file so an interrupted save cannot truncate the previous valid file.
 */
public final class JsonFiles {
    private JsonFiles() {
    }

    public static void writeAtomically(Path file, String json) throws IOException {
        Path parent = file.getParent();
        if (parent != null) {
            Files.createDirectories(parent);
        }
        Path temp = file.resolveSibling(file.getFileName().toString() + ".tmp");
        try {
            Files.writeString(temp, json, StandardCharsets.UTF_8);
            try {
                Files.move(temp, file, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
            } catch (AtomicMoveNotSupportedException e) {
                Files.move(temp, file, StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (IOException e) {
            try {
                Files.deleteIfExists(temp);
            } catch (IOException ignored) {
            }
            throw e;
        }
    }

    /** Keeps a copy of an unreadable config before the caller resets it to defaults. */
    public static void backupCorrupt(Path file) {
        if (!Files.isRegularFile(file)) {
            return;
        }
        Path backup = file.resolveSibling(file.getFileName().toString() + ".corrupt");
        try {
            Files.copy(file, backup, StandardCopyOption.REPLACE_EXISTING);
            ModContext.LOGGER.warn("Backed up unreadable config {} to {}", file, backup);
        } catch (IOException e) {
            ModContext.LOGGER.warn("Could not back up unreadable config {}", file, e);
        }
    }
}
