package dev.timeyea.creativeinv.menu.client.creative;

import dev.timeyea.creativeinv.core.gfx.Icon;
import dev.timeyea.creativeinv.core.gfx.Icons;
import dev.timeyea.creativeinv.core.gfx.UiDraw;
import dev.timeyea.creativeinv.core.theme.Palette;
import dev.timeyea.creativeinv.core.theme.Theme;
import dev.timeyea.creativeinv.core.widget.UiSounds;
import dev.timeyea.creativeinv.core.widget.popup.Popup;
import dev.timeyea.creativeinv.core.widget.popup.Popups;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.SharedConstants;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.Nullable;

/**
 * Modal, searchable picker for "insert after this mod" targets. It is deliberately independent
 * from the sidebar screen: the caller builds the options and receives the chosen one, while this
 * class owns geometry, filtering, keyboard/mouse input and scrolling.
 */
public final class ModOrderPicker implements Popup {
   public record Option(String group, Component label, boolean pinned) {
   }

   public record Section(Component label, List<Option> options) {
      public Section {
         options = List.copyOf(options);
      }
   }

   private record Row(@Nullable Option option, @Nullable Component header) {
      boolean isHeader() {
         return this.option == null;
      }

      int height() {
         return this.isHeader() ? 16 : 20;
      }
   }

   private static final int ROW_H = 20;
   private static final int HEADER_H = 16;
   private static final int MAX_QUERY = 64;

   private final Component title;
   private final List<Section> sections;
   private final Consumer<Option> onPick;
   private final List<Row> rows = new ArrayList<>();
   private final int x;
   private final int y;
   private final int w;
   private final int h;
   private final int searchX;
   private final int searchY;
   private final int searchW;
   private final int searchH;
   private final int listTop;
   private final int listBottom;
   private final int footerY;
   private String query = "";
   private int scroll;
   private int selected = -1;
   private int hovered = -1;

   public ModOrderPicker(Component title, List<Section> sections, Consumer<Option> onPick) {
      this.title = title;
      this.sections = List.copyOf(sections);
      this.onPick = onPick;
      this.rebuild();
      Minecraft mc = Minecraft.getInstance();
      int sw = mc.getWindow().getGuiScaledWidth();
      int sh = mc.getWindow().getGuiScaledHeight();
      this.w = Math.min(300, sw - 24);
      int maxH = Math.max(96, Math.min(340, sh - 24));
      this.h = Math.max(96, Math.min(maxH, 74 + this.contentHeight()));
      this.x = (sw - this.w) / 2;
      this.y = (sh - this.h) / 2;
      this.searchX = this.x + 10;
      this.searchY = this.y + 28;
      this.searchW = this.w - 20;
      this.searchH = 18;
      this.listTop = this.searchY + this.searchH + 6;
      this.footerY = this.y + this.h - 16;
      this.listBottom = this.footerY - 2;
      this.clampScroll();
      this.ensureVisible();
   }

   private void rebuild() {
      this.rows.clear();
      this.selected = -1;
      this.scroll = 0;
      for (Section section : this.sections) {
         List<Option> matched = new ArrayList<>();
         for (Option option : section.options()) {
            if (ModOrder.matches(option.label().getString(), option.group(), this.query)) {
               matched.add(option);
            }
         }
         if (matched.isEmpty()) {
            continue;
         }
         this.rows.add(new Row(null, section.label()));
         for (Option option : matched) {
            this.rows.add(new Row(option, null));
            if (this.selected < 0) {
               this.selected = this.rows.size() - 1;
            }
         }
      }
      this.clampScroll();
   }

   private void queryChanged() {
      this.rebuild();
      this.ensureVisible();
   }

   private int contentHeight() {
      int height = 0;
      for (Row row : this.rows) {
         height += row.height();
      }
      return height;
   }

   private int viewHeight() {
      return Math.max(0, this.listBottom - this.listTop);
   }

   private int maxScroll() {
      return Math.max(0, this.contentHeight() - this.viewHeight());
   }

   private void clampScroll() {
      this.scroll = Math.max(0, Math.min(this.maxScroll(), this.scroll));
   }

   private int rowTop(int index) {
      int y = 0;
      for (int i = 0; i < index && i < this.rows.size(); i++) {
         y += this.rows.get(i).height();
      }
      return y;
   }

   private void ensureVisible() {
      if (this.selected < 0 || this.selected >= this.rows.size()) {
         return;
      }
      int top = this.rowTop(this.selected);
      int bottom = top + this.rows.get(this.selected).height();
      if (top < this.scroll) {
         this.scroll = top;
      } else if (bottom > this.scroll + this.viewHeight()) {
         this.scroll = bottom - this.viewHeight();
      }
      this.clampScroll();
   }

   @Nullable
   private Option optionAt(double mouseX, double mouseY) {
      if (mouseX < this.searchX || mouseX > this.searchX + this.searchW) {
         return null;
      }
      if (mouseY < this.listTop || mouseY >= this.listBottom) {
         return null;
      }
      int rel = (int)(mouseY - this.listTop) + this.scroll;
      int y = 0;
      for (Row row : this.rows) {
         int rh = row.height();
         if (rel >= y && rel < y + rh) {
            return row.option();
         }
         y += rh;
      }
      return null;
   }

   private int rowAt(double mouseY) {
      if (mouseY < this.listTop || mouseY >= this.listBottom) {
         return -1;
      }
      int rel = (int)(mouseY - this.listTop) + this.scroll;
      int y = 0;
      for (int i = 0; i < this.rows.size(); i++) {
         int rh = this.rows.get(i).height();
         if (rel >= y && rel < y + rh) {
            return i;
         }
         y += rh;
      }
      return -1;
   }

   private void moveSelection(int direction) {
      if (this.rows.isEmpty()) {
         return;
      }
      int i = this.selected;
      for (int n = 0; n < this.rows.size(); n++) {
         i = Math.floorMod(i + direction, this.rows.size());
         if (!this.rows.get(i).isHeader()) {
            this.selected = i;
            this.ensureVisible();
            return;
         }
      }
   }

   private void activate(Option option) {
      UiSounds.click();
      Popups.close(this);
      if (this.onPick != null) {
         this.onPick.accept(option);
      }
   }

   @Override
   public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
      Theme t = Theme.current();
      Palette p = t.palette();
      Font font = UiDraw.font();
      if (t.isVanilla()) {
         g.fill(this.x, this.y, this.x + this.w, this.y + this.h, p.bg());
         UiDraw.outline(g, this.x, this.y, this.w, this.h, p.borderStrong(), 0);
      } else {
         UiDraw.popupPlate(g, this.x, this.y, this.w, this.h, p.surface(), p.borderStrong(), 0.6F, 1.0F);
      }

      g.drawString(font, UiDraw.truncate(this.title, this.w - 20), this.x + 10, this.y + 8, p.text(), t.textShadow());
      UiDraw.rect(g, this.searchX, this.searchY, this.searchW, this.searchH, p.bg());
      UiDraw.outline(g, this.searchX, this.searchY, this.searchW, this.searchH, p.accent(), 2);
      Icons.draw(g, Icon.SEARCH, this.searchX + 4, this.searchY + 5, 8, p.textDim());
      int textX = this.searchX + 16;
      int room = this.searchW - 20;
      Component placeholder = Component.translatable("creativeinv.menu.creative.order.pick.search");
      String text = this.query.isEmpty() ? placeholder.getString() : this.query;
      g.drawString(font, UiDraw.truncate(Component.literal(text), room), textX, this.searchY + 5,
            this.query.isEmpty() ? p.textDim() : p.text(), t.textShadow());
      if (!this.query.isEmpty() && (System.currentTimeMillis() / 500L) % 2L == 0L) {
         int cutWidth = font.width(UiDraw.truncate(Component.literal(this.query), room));
         int cursorX = Math.min(textX + cutWidth, this.searchX + this.searchW - 4);
         UiDraw.rect(g, cursorX, this.searchY + 4, 1, this.searchH - 8, p.text());
      }

      int hoverNow = this.rowAt(mouseY);
      this.hovered = hoverNow >= 0 && !this.rows.get(hoverNow).isHeader() ? hoverNow : -1;
      int viewH = this.viewHeight();
      if (this.rows.isEmpty()) {
         g.drawString(font, UiDraw.truncate(Component.translatable("creativeinv.menu.creative.order.pick.empty"), this.w - 20),
               this.x + 10, this.listTop + 8, p.textMuted(), t.textShadow());
      } else {
         UiDraw.scissor(g, this.x + 4, this.listTop, this.w - 8, viewH);
         int yy = this.listTop - this.scroll;
         for (int i = 0; i < this.rows.size(); i++) {
            Row row = this.rows.get(i);
            int rh = row.height();
            if (yy + rh > this.listTop && yy < this.listBottom) {
               if (row.isHeader()) {
                  g.drawString(font, UiDraw.truncate(row.header(), this.w - 20), this.x + 10, yy + 3,
                        p.textDim(), t.textShadow());
                  UiDraw.hline(g, this.x + 8, yy + rh - 1, this.w - 16, p.border());
               } else {
                  Option option = row.option();
                  boolean high = i == this.hovered || i == this.selected;
                  if (high) {
                     UiDraw.pixelRound(g, this.x + 6, yy, this.w - 12, 18,
                           i == this.hovered ? p.surfaceHover() : p.surfaceActive(), t.radius() > 0 ? 2 : 0);
                  }
                  Icons.draw(g, Icon.CHEVRON_RIGHT, this.x + 10, yy + 5, 8,
                        i == this.hovered ? p.text() : p.textMuted());
                  int labelRoom = this.w - 44;
                  var label = UiDraw.truncate(option.label(), labelRoom);
                  int labelW = font.width(label);
                  int nsRoom = labelRoom - labelW - 8;
                  if (nsRoom >= 24) {
                     var ns = UiDraw.truncate(Component.literal(option.group()), nsRoom);
                     g.drawString(font, ns, this.x + this.w - 12 - font.width(ns), yy + 5, p.textDim(), t.textShadow());
                  }
                  g.drawString(font, label, this.x + 24, yy + 5,
                        i == this.hovered ? p.text() : p.textMuted(), t.textShadow());
               }
            }
            yy += rh;
         }
         UiDraw.unscissor(g);
         int max = this.maxScroll();
         if (max > 0) {
            int barH = Math.max(8, viewH * viewH / Math.max(1, this.contentHeight()));
            int barY = this.listTop + Math.round((viewH - barH) * ((float)this.scroll / max));
            UiDraw.rect(g, this.x + this.w - 7, barY, 2, barH, p.borderStrong());
         }
      }

      g.drawString(font, UiDraw.truncate(Component.translatable("creativeinv.menu.creative.order.pick.hint"), this.w - 20),
            this.x + 10, this.footerY, p.textDim(), t.textShadow());
   }

   @Override
   public boolean mouseClicked(double mouseX, double mouseY, int button) {
      if (button != 0) {
         return true;
      }
      Option option = this.optionAt(mouseX, mouseY);
      if (option != null) {
         this.activate(option);
      }
      return true;
   }

   @Override
   public boolean mouseScrolled(double mouseX, double mouseY, double scrollY) {
      this.scroll = Math.max(0, Math.min(this.maxScroll(), this.scroll - (int)(scrollY * ROW_H)));
      return true;
   }

   @Override
   public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
      if (keyCode == 256) {
         return false;
      }
      if (keyCode == 259) {
         if (!this.query.isEmpty()) {
            int cp = this.query.codePointBefore(this.query.length());
            this.query = this.query.substring(0, this.query.length() - Character.charCount(cp));
            this.queryChanged();
         }
         return true;
      }
      if (keyCode == 265 || keyCode == 264) {
         this.moveSelection(keyCode == 264 ? 1 : -1);
         return true;
      }
      if (keyCode == 257 || keyCode == 335) {
         if (this.selected >= 0 && this.selected < this.rows.size()) {
            Option option = this.rows.get(this.selected).option();
            if (option != null) {
               this.activate(option);
            }
         }
         return true;
      }
      return false;
   }

   @Override
   public boolean charTyped(char character, int modifiers) {
      if (this.query.length() >= MAX_QUERY || !SharedConstants.isAllowedChatCharacter(character)) {
         return false;
      }
      this.query = this.query + character;
      this.queryChanged();
      return true;
   }

   @Override
   public boolean contains(double mouseX, double mouseY) {
      return mouseX >= this.x && mouseX < this.x + this.w && mouseY >= this.y && mouseY < this.y + this.h;
   }

   @Override
   public boolean isModal() {
      return true;
   }
}
