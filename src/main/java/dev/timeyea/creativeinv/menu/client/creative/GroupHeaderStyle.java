package dev.timeyea.creativeinv.menu.client.creative;

import dev.timeyea.creativeinv.core.gfx.UiDraw;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;

/**
 * Shared presentation style for group names in headers.
 *
 * <p>The bold weight is applied only when drawing; stored group names and search input stay
 * untouched so editing, filtering and the config schema never depend on visual formatting.</p>
 */
public final class GroupHeaderStyle {
   private GroupHeaderStyle() {
   }

   public static Component display(Component label) {
      return label.copy().withStyle(ChatFormatting.BOLD);
   }

   public static FormattedCharSequence fit(Component label, int room) {
      return UiDraw.truncate(display(label), room);
   }
}
