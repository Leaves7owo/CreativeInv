package dev.timeyea.creativeinv.menu.client.creative;

import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import org.jetbrains.annotations.Nullable;

/** One row in the custom sidebar: a group caption or a tab row. */
record SidebarEntry(@Nullable CreativeModeTab tab, @Nullable Component caption, @Nullable String group, boolean modRow) {
   int height() {
      return this.tab == null ? 14 : 20;
   }
}
