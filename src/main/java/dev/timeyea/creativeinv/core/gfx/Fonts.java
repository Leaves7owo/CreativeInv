package dev.timeyea.creativeinv.core.gfx;

import dev.timeyea.creativeinv.core.theme.Theme;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

public final class Fonts {
   public static MutableComponent heading(Component text) {
      return text.copy().withStyle(Theme.current().headingStyle());
   }

   public static MutableComponent heading(String text) {
      return heading(Component.literal(text));
   }

   private Fonts() {
   }
}
