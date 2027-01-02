package dev.timeyea.creativeinv.core;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

/**
 * Opt-in client performance logging. Enable with {@code -Dcreativeinv.perf.debug=true} or the
 * {@code CREATIVEINV_PERF_DEBUG=1} environment variable; off by default so the hot paths pay only
 * a single static boolean check.
 */
public final class Perf {
   private static final Logger LOGGER = LogManager.getLogger("creativeinv/perf");
   private static final boolean ENABLED = detect();

   private Perf() {
   }

   private static boolean detect() {
      String property = System.getProperty("creativeinv.perf.debug");
      if (property != null) {
         return !property.equalsIgnoreCase("false") && !property.equals("0");
      }
      String env = System.getenv("CREATIVEINV_PERF_DEBUG");
      return env != null && (env.equalsIgnoreCase("true") || env.equals("1"));
   }

   public static boolean enabled() {
      return ENABLED;
   }

   public static long now() {
      return System.nanoTime();
   }

   public static double msSince(long startNanos) {
      return (System.nanoTime() - startNanos) / 1_000_000.0;
   }

   public static void log(String message, Object... args) {
      if (ENABLED) {
         LOGGER.info("[creativeinv/perf] " + message, args);
      }
   }
}
