package dev.timeyea.creativeinv.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTimeoutPreemptively;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class ConfigWriterTest {
    @TempDir
    Path dir;

    @Test
    void submitWritesTheFileAndReportsSuccess() throws Exception {
        Path file = dir.resolve("nested/creativeinv-client.json");
        CountDownLatch done = new CountDownLatch(1);
        AtomicReference<Boolean> ok = new AtomicReference<>();
        AtomicReference<IOException> error = new AtomicReference<>();
        ConfigWriter.submit(file, "{\"schema\":1}", (success, failure) -> {
            ok.set(success);
            error.set(failure);
            done.countDown();
        });
        assertTrue(done.await(5, TimeUnit.SECONDS));
        ConfigWriter.awaitIdle();
        assertEquals("{\"schema\":1}", Files.readString(file));
        assertEquals(Boolean.TRUE, ok.get());
        assertNull(error.get());
    }

    @Test
    void submissionsRunInOrderSoTheLatestWins() throws Exception {
        Path file = dir.resolve("creativeinv-client.json");
        CountDownLatch done = new CountDownLatch(2);
        ConfigWriter.submit(file, "{\"v\":1}", (success, failure) -> done.countDown());
        ConfigWriter.submit(file, "{\"v\":2}", (success, failure) -> done.countDown());
        assertTrue(done.await(5, TimeUnit.SECONDS));
        ConfigWriter.awaitIdle();
        assertEquals("{\"v\":2}", Files.readString(file));
    }

    @Test
    void failureIsReportedThroughTheCallback() throws Exception {
        Path blocker = dir.resolve("blocker");
        Files.writeString(blocker, "not a directory");
        Path file = blocker.resolve("creativeinv-client.json");
        CountDownLatch done = new CountDownLatch(1);
        AtomicReference<Boolean> ok = new AtomicReference<>();
        AtomicReference<IOException> error = new AtomicReference<>();
        ConfigWriter.submit(file, "{}", (success, failure) -> {
            ok.set(success);
            error.set(failure);
            done.countDown();
        });
        assertTrue(done.await(5, TimeUnit.SECONDS));
        ConfigWriter.awaitIdle();
        assertEquals(Boolean.FALSE, ok.get());
        assertNotNull(error.get());
        assertFalse(Files.isRegularFile(file));
    }

    @Test
    void awaitIdleReturnsWhenNothingIsPending() {
        assertTimeoutPreemptively(Duration.ofSeconds(10), ConfigWriter::awaitIdle);
    }
}
