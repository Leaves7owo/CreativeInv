package dev.timeyea.creativeinv.menu.client.creative;

import dev.timeyea.creativeinv.core.gfx.Icon;
import dev.timeyea.creativeinv.core.gfx.Icons;
import dev.timeyea.creativeinv.core.gfx.ScrollbarGeometry;
import dev.timeyea.creativeinv.core.gfx.ScrollbarPainter;
import dev.timeyea.creativeinv.core.gfx.UiDraw;
import dev.timeyea.creativeinv.core.theme.Colors;
import dev.timeyea.creativeinv.core.theme.Palette;
import dev.timeyea.creativeinv.core.theme.Theme;
import dev.timeyea.creativeinv.core.widget.UiSounds;
import dev.timeyea.creativeinv.core.widget.popup.Popup;
import dev.timeyea.creativeinv.core.widget.popup.Popups;
import java.util.List;
import net.minecraft.SharedConstants;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

/**
 * Modal editor for one group. Every group name is editable, but name edits and "restore default
 * name" stay local until Done is clicked (closing with Esc discards them). Custom groups have a
 * delete action; default (namespace / ungrouped) groups have a reset action that returns foreign
 * tabs to their home group while keeping any custom name. Tabs that did not originate in the group
 * show a remove button. All persistent mutations go through {@link CreativeGroupsConfig} and are
 * reported through the two callbacks.
 */
public final class ModGroupEditorPanel implements Popup {
   private final String groupId;
   private final ModManagePanel.Host host;
   private final Runnable onRefresh;
   private final int x;
   private final int y;
   private final int w;
   private final int h;
   private final int fieldY;
   private final int footerY;
   private final int rowX;
   private final int rowW;
   private final GroupNameField field;
   private int viewStart;
   private int scroll;
   private boolean scrollDragging;
   private int scrollGrab;

   public ModGroupEditorPanel(String groupId, ModManagePanel.Host host, Runnable onRefresh) {
      this.groupId = groupId;
      this.host = host;
      this.onRefresh = onRefresh;
      Minecraft mc = Minecraft.getInstance();
      int sw = mc.getWindow().getGuiScaledWidth();
      int sh = mc.getWindow().getGuiScaledHeight();
      this.w = Math.min(300, Math.max(200, sw - 24));
      this.h = Math.min(250, Math.max(190, sh - 24));
      this.x = (sw - this.w) / 2;
      this.y = (sh - this.h) / 2;
      this.fieldY = this.y + 36;
      this.footerY = this.y + this.h - 24;
      this.rowX = this.x + 6;
      this.rowW = this.w - 12;
      ModGroupDef def = this.def();
      ModCatalog.Group group = this.group();
      if (def != null && def.name() != null) {
         this.field = new GroupNameField(def.name());
      } else if (group != null) {
         this.field = new GroupNameField(group.label().getString());
      } else {
         this.field = new GroupNameField(this.groupId);
      }
   }

   private @Nullable ModGroupDef def() {
      return ModGroupDefs.find(CreativeGroupsConfig.defs(), this.groupId);
   }

   private @Nullable ModCatalog.Group group() {
      return this.host.model().group(this.groupId);
   }

   private boolean isCustom() {
      ModCatalog.Group group = this.group();
      return group != null ? group.custom() : this.groupId.startsWith(ModGroupDef.CUSTOM_PREFIX);
   }

   /** Custom groups own no tab natively; default groups show the remove button only on foreign tabs. */
   private boolean isForeign(ModCatalog.Tab tab) {
      if (this.isCustom()) {
         return true;
      }
      return tab.homeGroup() != null && !tab.homeGroup().equals(this.groupId);
   }

   private int closeX() {
      return this.x + this.w - 18;
   }

   /** Default groups always show their natural name and, when typed text differs, a restore button. */
   private boolean showsDefaultHint() {
      return !this.isCustom();
   }

   private boolean nameDiffersFromDefault() {
      return !this.field.text().trim().equals(this.defaultNameText());
   }

   private int hintY() {
      return this.fieldY + 21;
   }

   private int membersTitleY() {
      return this.y + (this.showsDefaultHint() ? 74 : 62);
   }

   private int membersTop() {
      return this.membersTitleY() + 12;
   }

   private String defaultNameText() {
      ModCatalog.Group group = this.group();
      if (group != null) {
         return group.defaultLabel().getString();
      }
      return ModGroupDef.UNGROUPED_ID.equals(this.groupId)
            ? Component.translatable("creativeinv.modmanage.ungrouped").getString()
            : this.groupId;
   }

   private int fieldW() {
      Rect restore = this.restoreRect();
      int right = restore == null ? this.x + this.w - 10 : restore.x() - 4;
      return Math.max(30, right - (this.x + 10));
   }

   private int restoreWidth() {
      return Math.max(40, UiDraw.font().width(Component.translatable("creativeinv.groupedit.restore_name")) + 12);
   }

   private @Nullable Rect restoreRect() {
      if (!this.showsDefaultHint() || !this.nameDiffersFromDefault()) {
         return null;
      }
      return new Rect(this.x + this.w - 10 - this.restoreWidth(), this.fieldY, this.restoreWidth(), 18);
   }

   private Rect deleteRect() {
      Component label = Component.translatable(this.isCustom()
            ? "creativeinv.groupedit.delete"
            : "creativeinv.groupedit.reset");
      return buttonRect(this.x + 10, this.footerY + 2, label, 16);
   }

   /** Sits between the delete/reset button and Done; shrinks instead of overlapping at narrow widths. */
   private Rect resetTabsRect() {
      Component label = Component.translatable("creativeinv.groupedit.reset_tabs");
      int natural = Math.max(30, UiDraw.font().width(label) + 10);
      Rect delete = this.deleteRect();
      Rect done = this.doneRect();
      int left = delete.x() + delete.w() + 4;
      int width = Math.min(natural, Math.max(0, done.x() - 4 - left));
      return new Rect(left, this.footerY + 2, width, 16);
   }

   private Rect doneRect() {
      int width = Math.max(34, UiDraw.font().width(Component.translatable("creativeinv.groupedit.done")) + 14);
      return new Rect(this.x + this.w - 10 - width, this.footerY + 2, width, 16);
   }

   private Rect memberRowRect(int y) {
      return new Rect(this.rowX, y, this.rowW, 18);
   }

   private Rect memberRemoveRect(int y) {
      return new Rect(this.x + this.w - 20, y + 2, 14, 14);
   }

   private static Rect buttonRect(int bx, int by, Component label, int bh) {
      int bw = Math.max(34, UiDraw.font().width(label) + 14);
      return new Rect(bx, by, bw, bh);
   }

   private int visibleMemberRows() {
      return Math.max(1, (this.footerY - 4 - this.membersTop()) / 18);
   }

   private int maxScroll(int memberCount) {
      return Math.max(0, memberCount - this.visibleMemberRows());
   }

   private int memberViewHeight() {
      return this.visibleMemberRows() * 18;
   }

   private int memberScrollCenterX() {
      return this.x + this.w - 4;
   }

   private int memberScrollTrackTop() {
      return this.membersTop() + ScrollbarPainter.TRACK_INSET;
   }

   private int memberScrollTrackSize() {
      return Math.max(0, this.memberViewHeight() - ScrollbarPainter.TRACK_INSET * 2);
   }

   private ScrollbarGeometry.Thumb memberScrollThumb(int memberCount) {
      return ScrollbarGeometry.thumbInTrack(this.memberScrollTrackTop(), this.memberScrollTrackSize(),
            this.memberViewHeight(), memberCount * 18, this.scroll * 18, ScrollbarPainter.MIN_THUMB);
   }

   private boolean memberScrollbarAt(double mouseX, double mouseY, int memberCount) {
      return memberCount > this.visibleMemberRows()
            && ScrollbarGeometry.hitTrack((int)Math.floor(mouseX), (int)Math.floor(mouseY),
                  this.memberScrollCenterX(), this.memberScrollTrackTop(), this.memberScrollTrackSize(),
                  ScrollbarPainter.THUMB_WIDTH / 2);
   }

   private void beginMemberScrollDrag(double mouseY) {
      int y = (int)Math.floor(mouseY);
      ScrollbarGeometry.Thumb thumb = this.memberScrollThumb(this.memberTabs().size());
      if (y >= thumb.y() && y < thumb.y() + thumb.size()) {
         this.scrollGrab = y - thumb.y();
      } else {
         this.scrollGrab = thumb.size() / 2;
      }
      this.scrollDragging = true;
      this.updateMemberScrollDrag(mouseY);
   }

   private void updateMemberScrollDrag(double mouseY) {
      int count = this.memberTabs().size();
      if (count <= this.visibleMemberRows()) {
         this.scrollDragging = false;
         return;
      }
      int scrollPx = ScrollbarGeometry.scrollForPointerInTrack(this.memberScrollTrackTop(),
            this.memberScrollTrackSize(), this.memberViewHeight(), count * 18, ScrollbarPainter.MIN_THUMB,
            (int)Math.floor(mouseY), this.scrollGrab);
      int row = (int)Math.round(scrollPx / 18.0);
      this.scroll = Math.max(0, Math.min(this.maxScroll(count), row));
   }

   private List<ModCatalog.Tab> memberTabs() {
      ModCatalog.Group group = this.group();
      return group == null ? List.of() : group.tabs();
   }

   /** Applies pending name edits. Called only by Done; closing the popup discards them. */
   private void commitName() {
      String trimmed = this.field.text().trim();
      if (trimmed.isEmpty()) {
         return;
      }
      ModCatalog.Group group = this.group();
      ModGroupDef def = this.def();
      if (this.isCustom()) {
         String shown = group == null ? "" : group.label().getString();
         if (!trimmed.equals(shown)) {
            CreativeGroupsConfig.rename(this.groupId, trimmed);
            this.afterChange();
         }
         return;
      }
      String natural = this.defaultNameText();
      if (trimmed.equals(natural)) {
         if (def != null && def.name() != null) {
            CreativeGroupsConfig.revertName(this.groupId);
            this.afterChange();
         }
         return;
      }
      String shown = group == null ? null : group.label().getString();
      if (!trimmed.equals(shown)) {
         CreativeGroupsConfig.rename(this.groupId, trimmed);
         this.afterChange();
      }
   }

   /** Previews the default name; the override is removed only when Done is clicked. */
   private void restoreName() {
      this.field.setValue(this.defaultNameText());
      this.viewStart = 0;
      UiSounds.click();
   }

   private void finish() {
      if (this.field.text().trim().isEmpty()) {
         UiSounds.click();
         return;
      }
      this.commitName();
      UiSounds.click();
      Popups.close(this);
   }

   private void afterChange() {
      this.host.groupsChanged();
      this.onRefresh.run();
   }

   private void delete() {
      if (!this.isCustom()) {
         this.resetGroup();
         return;
      }
      if (this.def() == null) {
         return;
      }
      CreativeGroupsConfig.deleteGroup(this.groupId);
      this.afterChange();
      UiSounds.click();
      Popups.close(this);
   }

   /** Default groups cannot be deleted; reset drops explicit tabs and keeps a name override. */
   private void resetGroup() {
      ModGroupDef def = this.def();
      if (this.isCustom() || def == null || def.tabs().isEmpty()) {
         return;
      }
      CreativeGroupsConfig.resetGroup(this.groupId);
      this.afterChange();
      UiSounds.click();
      this.scroll = 0;
   }

   private int previousIndex(String text, int index) {
      if (index <= 0) {
         return 0;
      }
      int prev = index - 1;
      if (prev > 0 && Character.isLowSurrogate(text.charAt(prev)) && Character.isHighSurrogate(text.charAt(prev - 1))) {
         prev--;
      }
      return prev;
   }

   private int nextIndex(String text, int index) {
      if (index >= text.length()) {
         return text.length();
      }
      int next = index + 1;
      if (next < text.length() && Character.isHighSurrogate(text.charAt(index)) && Character.isLowSurrogate(text.charAt(next))) {
         next++;
      }
      return next;
   }

   /** Keeps the cursor inside the visible field slice; called every frame before drawing. */
   private void ensureView(Font font, int room) {
      String text = this.field.text();
      int cursor = this.field.cursor();
      if (this.viewStart > cursor || this.viewStart > text.length()) {
         this.viewStart = cursor;
      }
      while (this.viewStart > 0) {
         int prev = this.previousIndex(text, this.viewStart);
         if (font.width(text.substring(prev, cursor)) > room) {
            break;
         }
         this.viewStart = prev;
      }
      while (this.viewStart < cursor && font.width(text.substring(this.viewStart, cursor)) > room) {
         this.viewStart = this.nextIndex(text, this.viewStart);
      }
      while (this.viewStart > cursor) {
         this.viewStart = this.previousIndex(text, this.viewStart);
      }
      if (this.viewStart > text.length()) {
         this.viewStart = text.length();
      }
   }

   private int indexAt(Font font, double mouseX) {
      String text = this.field.text();
      int index = this.viewStart;
      double cursorX = this.x + 15;
      while (index < text.length()) {
         int next = this.nextIndex(text, index);
         int width = font.width(text.substring(index, next));
         if (mouseX < cursorX + width / 2.0) {
            break;
         }
         cursorX += width;
         index = next;
      }
      return index;
   }

   private String filterClipboard(String value) {
      StringBuilder out = new StringBuilder();
      for (int i = 0; i < value.length(); ) {
         int cp = value.codePointAt(i);
         i += Character.charCount(cp);
         if (cp <= Character.MAX_VALUE && SharedConstants.isAllowedChatCharacter((char)cp)) {
            out.appendCodePoint(cp);
         }
      }
      return out.toString();
   }

   @Override
   public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
      Theme t = Theme.current();
      Palette p = t.palette();
      Font font = UiDraw.font();
      boolean shadow = t.textShadow();
      if (t.isVanilla()) {
         g.fill(this.x, this.y, this.x + this.w, this.y + this.h, p.bg());
         UiDraw.outline(g, this.x, this.y, this.w, this.h, p.borderStrong(), 0);
      } else {
         UiDraw.popupPlate(g, this.x, this.y, this.w, this.h, p.surface(), p.borderStrong(), 0.7F, 1.0F);
      }
      UiDraw.panelTexture(g, this.x, this.y, this.w, this.h, 1.0F);
      ModCatalog.Group group = this.group();
      ModGroupDef def = this.def();
      ModCatalog.Tab sourceTip = null;
      g.drawString(font, UiDraw.truncate(Component.translatable("creativeinv.groupedit.title"), this.w - 40),
            this.x + 10, this.y + 8, p.text(), shadow);
      boolean closeHover = new Rect(this.closeX(), this.y + 6, 12, 12).hit(mouseX, mouseY);
      if (closeHover) {
         plate(g, t, p, this.closeX(), this.y + 6, 12, 12);
      }
      Icons.draw(g, Icon.CLOSE, this.closeX() + 2, this.y + 8, 8, closeHover ? p.text() : p.textMuted());
      UiDraw.hline(g, this.x + 8, this.y + 23, this.w - 16, p.border());

      g.drawString(font, Component.translatable("creativeinv.groupedit.name"), this.x + 10, this.y + 27, p.textMuted(), shadow);
      int fieldX = this.x + 10;
      int fieldW = this.fieldW();
      int fieldH = 18;
      UiDraw.rect(g, fieldX, this.fieldY, fieldW, fieldH, p.bg());
      UiDraw.outline(g, fieldX, this.fieldY, fieldW, fieldH, p.accent(), 2);
      int textX = fieldX + 5;
      int textY = this.fieldY + 5;
      int room = Math.max(10, fieldW - 10);
      this.ensureView(font, room);
      String text = this.field.text();
      int selectionStart = this.field.selectionStart();
      int selectionEnd = this.field.selectionEnd();
      int visibleSelectionStart = Math.max(selectionStart, this.viewStart);
      int visibleSelectionEnd = Math.min(selectionEnd, text.length());
      UiDraw.scissor(g, fieldX + 2, this.fieldY + 1, fieldW - 4, fieldH - 2);
      if (selectionStart < selectionEnd && visibleSelectionStart < visibleSelectionEnd) {
         int x1 = textX + font.width(text.substring(this.viewStart, visibleSelectionStart));
         int x2 = textX + font.width(text.substring(this.viewStart, visibleSelectionEnd));
         UiDraw.rect(g, x1, this.fieldY + 4, Math.max(0, x2 - x1), 10, Colors.withAlpha(p.accent(), 96));
      }
      String shown = text.substring(Math.min(this.viewStart, text.length()));
      g.drawString(font, shown, textX, textY, p.text(), shadow);
      if ((Util.getMillis() / 500L) % 2L == 0L) {
         int cursorX = textX + font.width(text.substring(Math.min(this.viewStart, this.field.cursor()), this.field.cursor()));
         cursorX = Math.min(cursorX, fieldX + fieldW - 4);
         UiDraw.rect(g, cursorX, this.fieldY + 4, 1, 10, p.text());
      }
      UiDraw.unscissor(g);
      Rect restore = this.restoreRect();
      if (restore != null) {
         drawButton(g, font, restore, Component.translatable("creativeinv.groupedit.restore_name"),
               restore.hit(mouseX, mouseY), true, p, t);
      }
      if (this.showsDefaultHint()) {
         Component hint = Component.translatable("creativeinv.groupedit.default_name_hint",
               Component.literal(this.defaultNameText()));
         g.drawString(font, UiDraw.truncate(hint, this.w - 20), this.x + 10, this.hintY(), p.textDim(), shadow);
      }

      List<ModCatalog.Tab> members = this.memberTabs();
      Component membersTitle = Component.translatable("creativeinv.groupedit.members", members.size());
      g.drawString(font, UiDraw.truncate(membersTitle, this.w - 20), this.x + 10, this.membersTitleY(), p.textMuted(), shadow);
      int rows = this.visibleMemberRows();
      this.scroll = Math.max(0, Math.min(this.maxScroll(members.size()), this.scroll));
      if (members.isEmpty()) {
         g.drawString(font, UiDraw.truncate(Component.translatable("creativeinv.groupedit.empty"), this.w - 20),
               this.x + 12, this.membersTop() + 4, p.textDim(), shadow);
      } else {
         UiDraw.scissor(g, this.rowX, this.membersTop(), this.rowW, rows * 18);
         for (int i = 0; i < members.size(); i++) {
            int row = i - this.scroll;
            if (row < 0 || row >= rows) {
               continue;
            }
            int ry = this.membersTop() + row * 18;
            Rect rr = this.memberRowRect(ry);
            boolean hover = rr.hit(mouseX, mouseY);
            if (hover) {
               plate(g, t, p, rr.x(), rr.y(), rr.w(), rr.h());
            }
            ModCatalog.Tab tab = members.get(i);
            ItemStack stack = tab.tab().getIconItem();
            if (stack != null && !stack.isEmpty()) {
               g.renderItem(stack, rr.x() + 2, ry + 1);
            }
            Rect remove = this.memberRemoveRect(ry);
            boolean foreign = this.isForeign(tab);
            boolean marked = !this.isCustom() && ModTabOrigin.movedIn(group, tab);
            if (marked) {
               Icons.draw(g, Icon.REPLY, rr.x() + 22, UiDraw.textY(ry, 18) + 1, 8, p.textDim());
            }
            int textStart = rr.x() + 22 + (marked ? 11 : 0);
            int labelRight = foreign ? remove.x() - 4 : rr.x() + rr.w() - 4;
            g.drawString(font, UiDraw.truncate(tab.label(), Math.max(10, labelRight - textStart)),
                  textStart, UiDraw.textY(ry, 18), hover ? p.text() : p.textMuted(), shadow);
            if (marked && rr.hit(mouseX, mouseY)) {
               sourceTip = tab;
            }
            if (foreign) {
               if (remove.hit(mouseX, mouseY)) {
                  plate(g, t, p, remove.x(), remove.y(), remove.w(), remove.h());
               }
               Icons.draw(g, Icon.CLOSE, remove.x() + 4, remove.y() + 4, 6, remove.hit(mouseX, mouseY) ? p.text() : p.textDim());
            }
         }
         UiDraw.unscissor(g);
         if (members.size() > rows) {
            ScrollbarGeometry.Thumb thumb = this.memberScrollThumb(members.size());
            ScrollbarPainter.draw(g, t, p, this.memberScrollCenterX(), thumb.y(), thumb.size(),
                  this.scrollDragging || this.memberScrollbarAt(mouseX, mouseY, members.size()),
                  this.scrollDragging);
         }
      }

      UiDraw.hline(g, this.x + 8, this.footerY - 1, this.w - 16, p.border());
      Rect delete = this.deleteRect();
      boolean deleteEnabled = this.isCustom() ? def != null : def != null && !def.tabs().isEmpty();
      drawButton(g, font, delete, Component.translatable(this.isCustom()
                  ? "creativeinv.groupedit.delete"
                  : "creativeinv.groupedit.reset"),
            delete.hit(mouseX, mouseY), deleteEnabled, p, t);
      Rect resetTabs = this.resetTabsRect();
      drawButton(g, font, resetTabs, Component.translatable("creativeinv.groupedit.reset_tabs"),
            resetTabs.hit(mouseX, mouseY), this.host.canResetGroupTabOrder(this.groupId), p, t);
      Rect done = this.doneRect();
      drawButton(g, font, done, Component.translatable("creativeinv.groupedit.done"),
            done.hit(mouseX, mouseY), true, p, t);
      if (sourceTip != null) {
         g.renderTooltip(font,
               Component.translatable("creativeinv.modmanage.moved_from", this.groupDisplayName(sourceTip.homeGroup())),
               mouseX, mouseY);
      }
   }

   private Component groupDisplayName(@Nullable String groupId) {
      if (groupId == null) {
         return Component.empty();
      }
      ModCatalog.Group origin = this.host.model().group(groupId);
      return origin != null ? origin.label() : Component.literal(groupId);
   }

   private static void plate(GuiGraphics g, Theme t, Palette p, int x, int y, int w, int h) {
      if (t.isVanilla()) {
         g.fill(x, y, x + w, y + h, p.surfaceHover());
      } else {
         UiDraw.pixelRound(g, x, y, w, h, p.surfaceHover(), Math.max(0, t.radius()));
      }
   }

   private static void drawButton(
         GuiGraphics g, Font font, Rect rect, Component label, boolean hovered, boolean enabled, Palette p, Theme t) {
      int fill = !enabled ? p.surface() : hovered ? p.surfaceHover() : p.surface();
      if (t.isVanilla()) {
         g.fill(rect.x(), rect.y(), rect.x() + rect.w(), rect.y() + rect.h(), fill);
         UiDraw.outline(g, rect.x(), rect.y(), rect.w(), rect.h(), p.borderStrong(), 0);
      } else {
         UiDraw.pixelRound(g, rect.x(), rect.y(), rect.w(), rect.h(), fill, Math.max(0, t.radius()));
         UiDraw.outline(g, rect.x(), rect.y(), rect.w(), rect.h(), p.border(), Math.max(0, t.radius()));
      }
      int color = !enabled ? p.textDim() : hovered ? p.text() : p.textMuted();
      FormattedCharSequence shown = UiDraw.truncate(label, Math.max(4, rect.w() - 8));
      g.drawString(font, shown, rect.x() + (rect.w() - font.width(shown)) / 2, UiDraw.textY(rect.y(), rect.h()),
            color, t.textShadow());
   }

   @Override
   public boolean mouseClicked(double mouseX, double mouseY, int button) {
      if (button != 0) {
         return true;
      }
      if (new Rect(this.closeX(), this.y + 6, 12, 12).hit(mouseX, mouseY)) {
         UiSounds.click();
         Popups.close(this);
         return true;
      }
      Rect restore = this.restoreRect();
      if (restore != null && restore.hit(mouseX, mouseY)) {
         this.restoreName();
         return true;
      }
      if (this.deleteRect().hit(mouseX, mouseY)) {
         this.delete();
         return true;
      }
      Rect resetTabs = this.resetTabsRect();
      if (resetTabs.w() > 0 && resetTabs.hit(mouseX, mouseY)) {
         if (this.host.canResetGroupTabOrder(this.groupId)
               && this.host.resetGroupTabOrder(this.groupId)) {
            UiSounds.tick();
            this.afterChange();
         }
         return true;
      }
      if (this.doneRect().hit(mouseX, mouseY)) {
         this.finish();
         return true;
      }
      if (mouseX >= this.x + 10 && mouseX < this.x + 10 + this.fieldW()
            && mouseY >= this.fieldY && mouseY < this.fieldY + 18) {
         this.field.setCursor(this.indexAt(UiDraw.font(), mouseX));
         return true;
      }
      List<ModCatalog.Tab> members = this.memberTabs();
      int rows = this.visibleMemberRows();
      this.scroll = Math.max(0, Math.min(this.maxScroll(members.size()), this.scroll));
      if (this.memberScrollbarAt(mouseX, mouseY, members.size())) {
         this.beginMemberScrollDrag(mouseY);
         return true;
      }
      for (int row = 0; row < rows; row++) {
         int i = this.scroll + row;
         if (i >= members.size()) {
            break;
         }
         int ry = this.membersTop() + row * 18;
         if (this.memberRemoveRect(ry).hit(mouseX, mouseY)) {
            ModCatalog.Tab tab = members.get(i);
            if (tab.id() != null && this.isForeign(tab)) {
               CreativeGroupsConfig.removeTab(this.groupId, tab.id());
               this.afterChange();
               UiSounds.click();
            }
            return true;
         }
      }
      return true;
   }

   @Override
   public boolean mouseScrolled(double mouseX, double mouseY, double scrollY) {
      int max = this.maxScroll(this.memberTabs().size());
      this.scroll = Math.max(0, Math.min(max, this.scroll - (int)Math.signum(scrollY)));
      return true;
   }

   @Override
   public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY) {
      if (button == 0 && this.scrollDragging) {
         this.updateMemberScrollDrag(mouseY);
         return true;
      }
      return false;
   }

   @Override
   public boolean mouseReleased(double mouseX, double mouseY, int button) {
      if (button == 0 && this.scrollDragging) {
         this.scrollDragging = false;
         this.scrollGrab = 0;
         return true;
      }
      return false;
   }

   @Override
   public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
      boolean ctrl = Screen.hasControlDown();
      boolean shift = Screen.hasShiftDown();
      Minecraft mc = Minecraft.getInstance();
      if (ctrl) {
         switch (keyCode) {
            case 65 -> {
               this.field.selectAll();
               return true;
            }
            case 67 -> {
               mc.keyboardHandler.setClipboard(this.field.selectedText());
               return true;
            }
            case 88 -> {
               String selected = this.field.selectedText();
               if (!selected.isEmpty()) {
                  mc.keyboardHandler.setClipboard(selected);
                  this.field.deleteSelection();
               }
               return true;
            }
            case 86 -> {
               String filtered = this.filterClipboard(mc.keyboardHandler.getClipboard());
               if (!filtered.isEmpty()) {
                  this.field.insert(filtered, GroupNameField.MAX_LENGTH);
               }
               return true;
            }
            default -> {
            }
         }
      }
      switch (keyCode) {
         case 257, 335 -> {
            this.finish();
            return true;
         }
         case 259 -> {
            this.field.backspace();
            return true;
         }
         case 261 -> {
            this.field.deleteForward();
            return true;
         }
         case 263 -> {
            this.field.moveLeft(shift);
            return true;
         }
         case 262 -> {
            this.field.moveRight(shift);
            return true;
         }
         case 268 -> {
            this.field.home(shift);
            return true;
         }
         case 269 -> {
            this.field.end(shift);
            return true;
         }
         default -> {
            return false;
         }
      }
   }

   @Override
   public boolean charTyped(char character, int modifiers) {
      if (!SharedConstants.isAllowedChatCharacter(character)) {
         return false;
      }
      this.field.insert(String.valueOf(character), GroupNameField.MAX_LENGTH);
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

   private record Rect(int x, int y, int w, int h) {
      boolean hit(double mx, double my) {
         return mx >= this.x && mx < this.x + this.w && my >= this.y && my < this.y + this.h;
      }
   }
}
