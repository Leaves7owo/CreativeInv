package dev.timeyea.creativeinv.menu.client.creative;

import dev.timeyea.creativeinv.core.theme.Palette;
import dev.timeyea.creativeinv.core.theme.Theme;
import org.jetbrains.annotations.Nullable;

/** Theme-derived colours cached for one render pass; Theme instances are replaced on reload. */
record Look(boolean vanilla, boolean shadow, int text, int muted, int dim, int rule) {
   @Nullable
   private static Theme cachedTheme;
   @Nullable
   private static Palette cachedPalette;
   @Nullable
   private static Look cached;

   static Look current() {
      Theme t = Theme.current();
      Palette p = t.palette();
      if (cached != null && cachedTheme == t && cachedPalette == p) {
         return cached;
      }

      cachedTheme = t;
      cachedPalette = p;
      cached = new Look(t.isVanilla(), t.textShadow(), p.text(), p.textMuted(), p.textDim(), p.border());
      return cached;
   }
}
