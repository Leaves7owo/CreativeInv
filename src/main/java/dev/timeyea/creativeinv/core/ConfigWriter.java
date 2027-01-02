package dev.timeyea.creativeinv.core;

import java.io.IOException;
import java.nio.file.Path;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import org.jetbrains.annotations.Nullable;

/**
 * Single background writer for the client config files. All disk writes go through
 * one daemon thread so two config stores never race on the same file and the render
 * thread only pays for serialising the JSON.
 *
 * <p>Callers snapshot the JSON on their own thread before submitting; the callback
 * runs on the writer thread. {@link #awaitIdle()} blocks until every submitted write
 * (and its callback) has finished, which keeps reload and logout semantics exactly
 * as synchronous as before.</p>
 */
public final class ConfigWriter {
    public interface Callback {
        void onWritten(boolean ok, @Nullable IOException error);
    }

    private static final ExecutorService WRITER = Executors.newSingleThreadExecutor(task -> {
        Thread thread = new Thread(task, "creativeinv-config-writer");
        thread.setDaemon(true);
        return thread;
    });

    public static void submit(Path file, String json, Callback callback) {
        WRITER.execute(() -> {
            try {
                JsonFiles.writeAtomically(file, json);
                callback.onWritten(true, null);
            } catch (IOException e) {
                callback.onWritten(false, e);
            }
        });
    }

    /** Blocks until all previously submitted writes have completed. */
    public static void awaitIdle() {
        try {
            WRITER.submit(() -> {
            }).get(10, TimeUnit.SECONDS);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        } catch (Exception e) {
            ModContext.LOGGER.warn("Config writer did not finish in time", e);
        }
    }

    private ConfigWriter() {
    }
}
