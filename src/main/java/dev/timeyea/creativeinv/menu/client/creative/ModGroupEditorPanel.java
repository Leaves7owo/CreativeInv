package dev.timeyea.creativeinv.menu.client.creative;

import dev.timeyea.creativeinv.core.gfx.Icon;
import dev.timeyea.creativeinv.core.gfx.Icons;
import dev.timeyea.creativeinv.core.gfx.ScrollbarGeometry;
import dev.timeyea.creativeinv.core.gfx.ScrollbarPainter;
import dev.timeyea.creativeinv.core.gfx.UiDraw;
import dev.timeyea.creativeinv.compat.ImBlockerFocus;
import dev.timeyea.creativeinv.core.theme.Colors;
import dev.timeyea.creativeinv.core.theme.Palette;
import dev.timeyea.creativeinv.core.theme.Theme;
import dev.timeyea.creativeinv.core.widget.UiSounds;
import dev.timeyea.creativeinv.core.widget.popup.Popup;
import dev.timeyea.creativeinv.core.widget.popup.Popups;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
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
 * Modal editor for one group (or, in creating mode, a not-yet-created group). Edits are staged on a
 * fork of the shared {@link ModGroupDraft}: Done merges the fork back in one undoable step, while
 * Esc or the close button discards the fork. Custom groups have a delete action; default
 * (namespace / ungrouped) groups have a reset action that returns foreign tabs to their home group
 * while keeping any custom name. Tabs that did not originate in the group show a remove button.
 */
public final class ModGroupEditorPanel implements Popup {
   private final String groupId;
   private final boolean creating;
   private final ModGroupDraft draft;
   private final ModGroupDraft work;
   private final ModManagePanel.Host host;
   private final Consumer<String> onRefresh;
   private @Nullable ModCatalog.Group snapshot;
   private boolean canResetTabs;
   private final GroupEditorLayout.Frame frame;
   private final int x;
   private final int y;
   private final int w;
   private final int h;
   private final int fieldY;
   private final int footerY;
   private final int rowX;
   private final int rowW;
   private final GroupNameField field;
   private final ImBlockerFocus.Handle ime;
   private boolean closed;
   private int viewStart;
   private int scroll;
   private boolean scrollDragging;
   private int scrollGrab;

   public ModGroupEditorPanel(ModGroupDraft draft, ModManagePanel.Host host, String groupId, Consumer<String> onRefresh) {
      this(draft, host, groupId, null, false, onRefresh);
   }

   /** Opens the editor for a new group that is only created in the draft when Done is clicked. */
   public ModGroupEditorPanel(ModGroupDraft draft, ModManagePanel.Host host, @Nullable List<String> tabs, Consumer<String> onRefresh) {
      this(draft, host, null, tabs == null ? List.of() : tabs, true, onRefresh);
   }

   private ModGroupEditorPanel(
         ModGroupDraft draft,
         ModManagePanel.Host host,
         @Nullable String groupId,
         @Nullable List<String> tabs,
         boolean creating,
         Consumer<String> onRefresh) {
      this.draft = draft;
      this.work = draft.fork();
      this.creating = creating;
      if (creating) {
         String fallbackName = Component.translatable("creativeinv.groupedit.default_name").getString();
         this.groupId = this.work.createGroup(fallbackName, tabs == null ? List.of() : tabs);
      } else {
         this.groupId = groupId == null ? "" : groupId;
      }
      this.host = host;
      this.onRefresh = onRefresh;
      Minecraft mc = Minecraft.getInstance();
      int sw = mc.getWindow().getGuiScaledWidth();
      int sh = mc.getWindow().getGuiScaledHeight();
      this.frame = GroupEditorLayout.frame(sw, sh);
      this.w = this.frame.w();
      this.h = this.frame.h();
      this.x = this.frame.x();
      this.y = this.frame.y();
      this.fieldY = this.frame.fieldY();
      this.footerY = this.frame.footerY();
      this.rowX = this.frame.rowX();
      this.rowW = this.frame.rowW();
      ModGroupDef def = this.def();
      this.snapshot = this.model().group(this.groupId);
      ModCatalog.Group group = this.group();
      if (def != null && def.name() != null) {
         this.field = new GroupNameField(def.name());
      } else if (group != null) {
         this.field = new GroupNameField(group.label().getString());
      } else {
         this.field = new GroupNameField(this.groupId);
      }
      this.ime = ImBlockerFocus.attach(new ImBlockerFocus.Target() {
         @Override
         public boolean isRenderable() {
            return !ModGroupEditorPanel.this.closed && Popups.top() == ModGroupEditorPanel.this;
         }

         @Override
         public double x() {
            return ModGroupEditorPanel.this.x + 10.0;
         }

         @Override
         public double y() {
            return ModGroupEditorPanel.this.fieldY;
         }

         @Override
         public double width() {
            return ModGroupEditorPanel.this.fieldW();
         }

         @Override
         public double height() {
            return 18.0;
         }

         @Override
         public double caretX() {
            return ModGroupEditorPanel.this.caretXInField();
         }

         @Override
         public double caretY() {
            return 5.0;
         }

         @Override
         public int fontHeight() {
            return Minecraft.getInstance().font.lineHeight;
         }
      });
      this.canResetTabs = this.computeCanResetTabs();
   }

   private double caretXInField() {
      Font font = Minecraft.getInstance().font;
      String text = this.field.text();
      int cursor = Math.max(0, Math.min(this.field.cursor(), text.length()));
      int from = Math.min(this.viewStart, cursor);
      double caret = 5.0 + font.width(text.substring(from, cursor));
      return Math.max(0.0, Math.min(caret, this.fieldW() - 4.0));
   }

   private @Nullable ModGroupDef def() {
      return this.work.find(this.groupId);
   }

   private ModCatalog.Model model() {
      return ModManagePanel.modelOf(this.work, this.host);
   }

   private List<String> groupTabIds() {
      ModCatalog.Group group = this.snapshot != null ? this.snapshot : this.model().group(this.groupId);
      List<String> out = new ArrayList<>();
      if (group != null) {
         for (ModCatalog.Tab tab : group.tabs()) {
            if (tab.id() != null) {
               out.add(tab.id());
            }
         }
      }
      return out;
   }

   private boolean computeCanResetTabs() {
      return this.work.canResetGroupTabs(this.groupId, this.groupTabIds(), ModManagePanel.registryIds(this.host));
   }

   private @Nullable ModCatalog.Group group() {
      if (this.snapshot == null) {
         this.snapshot = this.model().group(this.groupId);
      }
      return this.snapshot;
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
      return GroupEditorLayout.closeX(this.frame);
   }

   /** Default groups always show their natural name and, when typed text differs, a restore button. */
   private boolean showsDefaultHint() {
      return !this.creating && !this.isCustom();
   }

   private boolean nameDiffersFromDefault() {
      return !this.field.text().trim().equals(this.defaultNameText());
   }

   private int hintY() {
      return GroupEditorLayout.hintY(this.frame);
   }

   private int membersTitleY() {
      return GroupEditorLayout.membersTitleY(this.frame, this.showsDefaultHint());
   }

   private int membersTop() {
      return GroupEditorLayout.membersTop(this.frame, this.showsDefaultHint());
   }

   private String defaultNameText() {
      if (this.creating) {
         return Component.translatable("creativeinv.groupedit.default_name").getString();
      }
      ModCatalog.Group group = this.group();
      if (group != null) {
         return group.defaultLabel().getString();
      }
      return ModGroupDef.UNGROUPED_ID.equals(this.groupId)
            ? Component.translatable("creativeinv.modmanage.ungrouped").getString()
            : this.groupId;
   }

   private int fieldW() {
      return GroupEditorLayout.fieldWidth(this.frame, this.restoreRect());
   }

   private int restoreWidth() {
      return Math.max(40, UiDraw.font().width(Component.translatable("creativeinv.groupedit.restore_name")) + 12);
   }

   private @Nullable Rect restoreRect() {
      return GroupEditorLayout.restoreRect(this.frame, this.showsDefaultHint(), this.nameDiffersFromDefault(),
            this.restoreWidth());
   }

   private Rect deleteRect() {
      Component label = Component.translatable(this.isCustom()
            ? "creativeinv.groupedit.delete"
            : "creativeinv.groupedit.reset");
      return GroupEditorLayout.footerButton(this.frame, buttonWidth(label));
   }

   /** Sits between the delete/reset button and Done; shrinks instead of overlapping at narrow widths. */
   private Rect resetTabsRect() {
      Component label = Component.translatable("creativeinv.groupedit.reset_tabs");
      int natural = Math.max(30, UiDraw.font().width(label) + 10);
      Rect delete = this.deleteRect();
      Rect done = this.doneRect();
      return GroupEditorLayout.resetTabsRect(this.frame, delete, done, natural);
   }

   private Rect doneRect() {
      int width = Math.max(34, UiDraw.font().width(Component.translatable("creativeinv.groupedit.done")) + 14);
      return GroupEditorLayout.footerButtonRight(this.frame, width);
   }

   private Rect memberRowRect(int y) {
      return GroupEditorLayout.memberRow(this.frame, y);
   }

   private Rect memberRemoveRect(int y) {
      return GroupEditorLayout.memberRemove(this.frame, y);
   }

   private static int buttonWidth(Component label) {
      return Math.max(34, UiDraw.font().width(label) + 14);
   }

   private int visibleMemberRows() {
      return GroupEditorLayout.visibleMemberRows(this.frame, this.showsDefaultHint());
   }

   private int maxScroll(int memberCount) {
      return GroupEditorLayout.maxScroll(memberCount, this.visibleMemberRows());
   }

   private int memberViewHeight() {
      return GroupEditorLayout.memberViewHeight(this.visibleMemberRows());
   }

   private int memberScrollCenterX() {
      return GroupEditorLayout.memberScrollCenterX(this.frame);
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

   /** Writes pending name edits into the working fork. Only Done merges the fork into the draft. */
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
            this.work.rename(this.groupId, trimmed);
         }
         return;
      }
      String natural = this.defaultNameText();
      if (trimmed.equals(natural)) {
         if (def != null && def.name() != null) {
            this.work.revertName(this.groupId);
         }
         return;
      }
      String shown = group == null ? null : group.label().getString();
      if (!trimmed.equals(shown)) {
         this.work.rename(this.groupId, trimmed);
      }
   }

   /** True when the name field holds an edit that differs from the stored name and has not been committed. */
   private boolean unsavedName() {
      String trimmed = this.field.text().trim();
      if (trimmed.isEmpty()) {
         return false;
      }
      ModCatalog.Group group = this.group();
      return group != null && !trimmed.equals(group.label().getString());
   }

   /** Previews the default name in the field; Done writes the name back into the draft. */
   private void restoreName() {
      this.field.setValue(this.defaultNameText());
      this.viewStart = 0;
      this.ime.caretMoved();
      UiSounds.click();
   }

   private void finish() {
      if (this.field.text().trim().isEmpty()) {
         UiSounds.click();
         return;
      }
      this.commitName();
      boolean changed = this.draft.adopt(this.work);
      UiSounds.click();
      if (changed) {
         this.onRefresh.accept(this.creating ? this.groupId : null);
      }
      Popups.close(this);
   }

   private void afterChange() {
      this.snapshot = this.model().group(this.groupId);
      this.canResetTabs = this.computeCanResetTabs();
   }

   private void delete() {
      if (this.creating) {
         return;
      }
      if (!this.isCustom()) {
         this.resetGroup();
         return;
      }
      if (this.def() == null) {
         return;
      }
      this.draft.deleteGroup(this.groupId);
      this.onRefresh.accept(null);
      UiSounds.click();
      Popups.close(this);
   }

   /** Default groups cannot be deleted; reset drops explicit tabs and keeps a name override. */
   private void resetGroup() {
      if (this.creating) {
         return;
      }
      ModGroupDef def = this.def();
      if (this.isCustom() || def == null || def.tabs().isEmpty()) {
         return;
      }
      this.work.resetGroup(this.groupId);
      this.afterChange();
      UiSounds.click();
      this.scroll = 0;
   }

   private int previousIndex(String text, int index) {
      return TextCursors.previousIndex(text, index);
   }

   private int nextIndex(String text, int index) {
      return TextCursors.nextIndex(text, index);
   }

   /** Keeps the cursor inside the visible field slice; called every frame before drawing. */
   private void ensureView(Font font, int room) {
      int previous = this.viewStart;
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
      if (this.viewStart != previous) {
         this.ime.caretMoved();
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
      return TextCursors.filterCodePoints(value,
            cp -> cp <= Character.MAX_VALUE && SharedConstants.isAllowedChatCharacter((char)cp));
   }

   @Override
   public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
      this.ime.sync(!this.closed && Popups.top() == this);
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
      g.drawString(font, UiDraw.truncate(Component.translatable(this.creating
                  ? "creativeinv.groupedit.new_title" : "creativeinv.groupedit.title"), this.w - 40),
            this.x + 10, this.y + 8, p.text(), shadow);
      boolean closeHover = new Rect(this.closeX(), this.y + 6, 12, 12).hit(mouseX, mouseY);
      if (closeHover) {
         plate(g, t, p, this.closeX(), this.y + 6, 12, 12);
      }
      Icons.draw(g, Icon.CLOSE, this.closeX() + 2, this.y + 8, 8, closeHover ? p.text() : p.textMuted());
      UiDraw.hline(g, this.x + 8, this.y + 23, this.w - 16, p.border());

      Component nameLabel = Component.translatable("creativeinv.groupedit.name");
      g.drawString(font, nameLabel, this.x + 10, this.y + 27, p.textMuted(), shadow);
      if (this.unsavedName()) {
         int noteW = this.w - 20 - font.width(nameLabel) - 6;
         if (noteW > 12) {
            FormattedCharSequence note = UiDraw.truncate(
                  Component.translatable("creativeinv.groupedit.unsaved_hint"), noteW);
            g.drawString(font, note, this.x + this.w - 10 - font.width(note), this.y + 27, p.textDim(), shadow);
         }
      }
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
      if (!this.creating) {
         Rect delete = this.deleteRect();
         boolean deleteEnabled = this.isCustom() ? def != null : def != null && !def.tabs().isEmpty();
         drawButton(g, font, delete, Component.translatable(this.isCustom()
                     ? "creativeinv.groupedit.delete"
                     : "creativeinv.groupedit.reset"),
               delete.hit(mouseX, mouseY), deleteEnabled, p, t);
         Rect resetTabs = this.resetTabsRect();
         drawButton(g, font, resetTabs, Component.translatable("creativeinv.groupedit.reset_tabs"),
               resetTabs.hit(mouseX, mouseY), this.canResetTabs, p, t);
      }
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
      ModCatalog.Group origin = this.model().group(groupId);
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
      if (!this.creating && this.deleteRect().hit(mouseX, mouseY)) {
         this.delete();
         return true;
      }
      Rect resetTabs = this.resetTabsRect();
      if (!this.creating && resetTabs.w() > 0 && resetTabs.hit(mouseX, mouseY)) {
         if (this.canResetTabs
               && this.work.resetGroupTabs(this.groupId, this.groupTabIds(),
                     ModManagePanel.registryIds(this.host))) {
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
         this.ime.caretMoved();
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
               this.work.removeTab(this.groupId, tab.id());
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
      String beforeText = this.field.text();
      int beforeCursor = this.field.cursor();
      int beforeSelStart = this.field.selectionStart();
      int beforeSelEnd = this.field.selectionEnd();
      boolean handled = this.handleKeyPressed(keyCode, scanCode, modifiers);
      if (handled && (!this.field.text().equals(beforeText)
            || this.field.cursor() != beforeCursor
            || this.field.selectionStart() != beforeSelStart
            || this.field.selectionEnd() != beforeSelEnd)) {
         this.ime.caretMoved();
      }
      return handled;
   }

   private boolean handleKeyPressed(int keyCode, int scanCode, int modifiers) {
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
      String beforeText = this.field.text();
      int beforeCursor = this.field.cursor();
      this.field.insert(String.valueOf(character), GroupNameField.MAX_LENGTH);
      if (!this.field.text().equals(beforeText) || this.field.cursor() != beforeCursor) {
         this.ime.caretMoved();
      }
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

   @Override
   public void onClose() {
      this.closed = true;
      this.ime.blur();
   }

}
