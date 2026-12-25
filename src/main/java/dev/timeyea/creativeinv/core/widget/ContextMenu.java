package dev.timeyea.creativeinv.core.widget;

import dev.timeyea.creativeinv.core.widget.popup.MenuPopup;
import dev.timeyea.creativeinv.core.widget.popup.Popups;
import java.util.List;

public final class ContextMenu {
   public static MenuPopup open(double mouseX, double mouseY, List<MenuPopup.Item> items) {
      MenuPopup p = new MenuPopup((int)mouseX, (int)mouseY, items);
      Popups.open(p);
      return p;
   }

   private ContextMenu() {
   }
}
