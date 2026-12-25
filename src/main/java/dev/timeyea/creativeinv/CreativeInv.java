package dev.timeyea.creativeinv;

import dev.timeyea.creativeinv.client.ClientSetup;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.loading.FMLEnvironment;

@Mod(CreativeInv.MODID)
public class CreativeInv {
    public static final String MODID = "creativeinv";

    public CreativeInv() {
        if (FMLEnvironment.dist == Dist.CLIENT) {
            ClientSetup.init();
        }
    }
}
