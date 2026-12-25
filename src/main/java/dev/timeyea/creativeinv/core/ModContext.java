package dev.timeyea.creativeinv.core;

import dev.timeyea.creativeinv.core.config.CoreConfig;
import net.minecraft.resources.ResourceLocation;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Core entry point holding this mod's id, logger and fixed theme defaults. */
public final class ModContext {
    public static final String MOD_ID = "creativeinv";
    public static final Logger LOGGER = LoggerFactory.getLogger("CreativeInv");
    private static final CoreConfig CONFIG = new CoreConfig();

    private ModContext() {
    }

    public static CoreConfig config() {
        return CONFIG;
    }

    public static ResourceLocation id(String path) {
        return new ResourceLocation(MOD_ID, path);
    }
}
