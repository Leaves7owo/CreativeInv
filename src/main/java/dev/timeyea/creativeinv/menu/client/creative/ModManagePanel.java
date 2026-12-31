package dev.timeyea.creativeinv.menu.client.creative;

import dev.timeyea.creativeinv.core.gfx.DragFeedback;
import dev.timeyea.creativeinv.core.gfx.Icon;
import dev.timeyea.creativeinv.core.gfx.Icons;
import dev.timeyea.creativeinv.core.gfx.ScrollbarGeometry;
import dev.timeyea.creativeinv.core.gfx.ScrollbarPainter;
import dev.timeyea.creativeinv.core.gfx.UiDraw;
import dev.timeyea.creativeinv.compat.ImBlockerFocus;
import dev.timeyea.creativeinv.core.theme.Palette;
import dev.timeyea.creativeinv.core.theme.Theme;
import dev.timeyea.creativeinv.core.widget.UiSounds;
import dev.timeyea.creativeinv.core.widget.popup.Popup;
import dev.timeyea.creativeinv.core.widget.popup.Popups;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.SharedConstants;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

/**
 * Modal mod-management panel opened from the sidebar context menu. The panel owns only rows,
 * selection, drag state and view metrics; the screen supplies an immutable
 * {@link ModCatalog.Model} and receives edits through {@link Host}. Groups are a flat list and
 * tabs can be moved freely between groups.
 */
public final class ModManagePanel implements Popup {
   public interface Host {
      ModCatalog.Model model();

      void moveGroups(ModGroupLayout.Layout layout);

      void moveTabs(List<String> tabIds, String targetGroupId, @Nullable String targetTabId, boolean after);

      boolean canResetAllTabOrder();

      boolean resetAllTabOrder();

      boolean canResetGroupTabOrder(String groupId);

      boolean resetGroupTabOrder(String groupId);

      boolean canResetGroupOrder();

      boolean resetGroupOrder();

      void groupsChanged();
   }

   private enum RowKind {
      GROUP,
      TAB
   }

   private record Row(RowKind kind, ModCatalog.Group group, @Nullable ModCatalog.Tab tab) {
      int height() {
         return this.kind == RowKind.GROUP ? 22 : 18;
      }
   }

   /**
    * A group drag carries {@code groups}; a tab drag carries {@code tabs} in display order. For a
    * tab drag {@code tab} is the row that started the drag (used for the ghost when only one tab is
    * moving).
    */
   private record Drag(
         boolean tabDrag,
         String groupId,
         @Nullable ModCatalog.Tab tab,
         List<String> tabs,
         List<String> groups) {
   }

   private record GroupDrop(@Nullable String target, boolean after, int lineY, ModGroupLayout.Layout next) {
   }

   private record TabDrop(
         @Nullable String targetGroup,
         @Nullable String targetTab,
         boolean after,
         boolean newGroup,
         int lineY) {
   }

   private static final int MAX_QUERY = 64;
   private final Component title;
   private final Host host;
   @Nullable
   private final String initialGroup;
   private final ModManageLayout.Frame frame;
   private final int x;
   private final int y;
   private final int w;
   private final int h;
   private final int searchX;
   private final int searchY;
   private final int searchW;
   private final int searchH;
   private final int toolbarY;
   private final int listTop;
   private final int listBottom;
   private final int footerY;
   private ModCatalog.Model model;
   private final List<Row> rows = new ArrayList<>();
   private final List<ModCatalog.Group> visibleGroups = new ArrayList<>();
   private final Set<String> expanded = new LinkedHashSet<>();
   private final Set<String> selected = new LinkedHashSet<>();
   private boolean selecting;
   private boolean canResetTabs;
   private boolean canResetGroups;
   private String query = "";
   private final ImBlockerFocus.Handle ime;
   private boolean closed;
   private int scroll;
   private int[] rowTops = new int[]{0};
   private boolean scrollDragging;
   private int scrollGrab;
   @Nullable
   private Drag drag;
   @Nullable
   private GroupDrop drop;
   @Nullable
   private TabDrop tabDrop;

   public ModManagePanel(Component title, Host host, @Nullable String initialGroup) {
      this.title = title;
      this.host = host;
      this.initialGroup = initialGroup;
      CreativeGroupsConfig.beginUndoSession();
      Minecraft mc = Minecraft.getInstance();
      int sw = mc.getWindow().getGuiScaledWidth();
      int sh = mc.getWindow().getGuiScaledHeight();
      this.frame = ModManageLayout.frame(sw, sh);
      this.w = this.frame.w();
      this.h = this.frame.h();
      this.x = this.frame.x();
      this.y = this.frame.y();
      this.searchX = this.frame.searchX();
      this.searchY = this.frame.searchY();
      this.searchW = this.frame.searchW();
      this.searchH = this.frame.searchH();
      this.toolbarY = this.frame.toolbarY();
      this.listTop = this.frame.listTop();
      this.footerY = this.frame.footerY();
      this.listBottom = this.frame.listBottom();
      if (initialGroup != null) {
         this.expanded.add(initialGroup);
      }
      this.model = host.model();
      this.rebuild();
      this.revealInitialGroup();
      this.updateResetFlags();
      this.ime = ImBlockerFocus.attach(new ImBlockerFocus.Target() {
         @Override
         public boolean isRenderable() {
            return !ModManagePanel.this.closed && Popups.top() == ModManagePanel.this;
         }

         @Override
         public double x() {
            return ModManagePanel.this.searchX;
         }

         @Override
         public double y() {
            return ModManagePanel.this.searchY;
         }

         @Override
         public double width() {
            return ModManagePanel.this.searchW;
         }

         @Override
         public double height() {
            return ModManagePanel.this.searchH;
         }

         @Override
         public double caretX() {
            Font font = Minecraft.getInstance().font;
            double caret = 16.0 + font.width(ModManagePanel.this.query);
            return Math.max(0.0, Math.min(caret, ModManagePanel.this.searchW - 4.0));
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
   }

   private void rebuild() {
      this.rows.clear();
      this.visibleGroups.clear();
      String q = this.query.trim();
      for (ModCatalog.Group group : this.model.groups()) {
         if (!q.isEmpty() && !ModPanelFilter.matchesGroup(group, q)) {
            continue;
         }
         this.rows.add(new Row(RowKind.GROUP, group, null));
         this.visibleGroups.add(group);
         if (this.showTabs(group, q)) {
            for (ModCatalog.Tab tab : this.visibleTabs(group, q)) {
               this.rows.add(new Row(RowKind.TAB, group, tab));
            }
         }
      }
      int[] heights = new int[this.rows.size()];
      for (int i = 0; i < this.rows.size(); i++) {
         heights[i] = this.rows.get(i).height();
      }
      this.rowTops = ModManageLayout.rowTops(heights);
      this.clampScroll();
   }

   private boolean showTabs(ModCatalog.Group group, String q) {
      if (!group.hasTabs()) {
         return false;
      }
      if (q.isEmpty() || ModPanelFilter.matchesGroupName(group, q)) {
         return this.expanded.contains(group.id());
      }
      return !ModPanelFilter.matchingTabs(group, q).isEmpty();
   }

   private List<ModCatalog.Tab> visibleTabs(ModCatalog.Group group, String q) {
      if (q.isEmpty() || ModPanelFilter.matchesGroupName(group, q)) {
         return group.tabs();
      }
      return ModPanelFilter.matchingTabs(group, q);
   }

   private boolean chevronVisible(ModCatalog.Group group, String q) {
      return group.hasTabs() && (q.isEmpty() || ModPanelFilter.matchesGroupName(group, q));
   }

   private void refreshModel() {
      this.model = this.host.model();
      Set<String> knownTabs = new LinkedHashSet<>();
      for (ModCatalog.Group group : this.model.groups()) {
         for (ModCatalog.Tab tab : group.tabs()) {
            if (tab.id() != null) {
               knownTabs.add(tab.id());
            }
         }
      }
      this.selected.retainAll(knownTabs);
      this.expanded.retainAll(this.model.knownGroups());
      this.rebuild();
      this.updateResetFlags();
   }

   private void updateResetFlags() {
      this.canResetTabs = this.host.canResetAllTabOrder();
      this.canResetGroups = this.host.canResetGroupOrder();
   }

   private void afterGroupChange() {
      this.refreshModel();
   }

   private void revealInitialGroup() {
      if (this.initialGroup != null) {
         this.scrollToGroup(this.initialGroup);
      }
   }

   private void scrollToGroup(String groupId) {
      int idx = this.groupRowIndex(groupId);
      if (idx < 0) {
         return;
      }
      int top = this.rowTop(idx);
      int bottom = top + this.rows.get(idx).height();
      int view = this.viewHeight();
      if (top < this.scroll) {
         this.scroll = top;
      } else if (bottom > this.scroll + view) {
         this.scroll = bottom - view;
      }
      this.clampScroll();
   }

   private int viewHeight() {
      return ModManageLayout.viewHeight(this.listTop, this.listBottom);
   }

   private int contentHeight() {
      return ModManageLayout.contentHeight(this.rowTops);
   }

   private int maxScroll() {
      return Math.max(0, this.contentHeight() - this.viewHeight());
   }

   private void clampScroll() {
      this.scroll = Math.max(0, Math.min(this.maxScroll(), this.scroll));
   }

   private int scrollCenterX() {
      return this.x + this.w - 4;
   }

   private int scrollTrackTop() {
      return this.listTop + ScrollbarPainter.TRACK_INSET;
   }

   private int scrollTrackSize() {
      return Math.max(0, this.viewHeight() - ScrollbarPainter.TRACK_INSET * 2);
   }

   private ScrollbarGeometry.Thumb scrollThumb() {
      return ScrollbarGeometry.thumbInTrack(this.scrollTrackTop(), this.scrollTrackSize(), this.viewHeight(),
            this.contentHeight(), this.scroll, ScrollbarPainter.MIN_THUMB);
   }

   private boolean scrollbarAt(double mouseX, double mouseY) {
      return this.maxScroll() > 0
            && ScrollbarGeometry.hitTrack((int)Math.floor(mouseX), (int)Math.floor(mouseY),
                  this.scrollCenterX(), this.scrollTrackTop(), this.scrollTrackSize(),
                  ScrollbarPainter.THUMB_WIDTH / 2);
   }

   private void beginScrollDrag(double mouseY) {
      int y = (int)Math.floor(mouseY);
      ScrollbarGeometry.Thumb thumb = this.scrollThumb();
      if (y >= thumb.y() && y < thumb.y() + thumb.size()) {
         this.scrollGrab = y - thumb.y();
      } else {
         this.scrollGrab = thumb.size() / 2;
      }
      this.scrollDragging = true;
      this.updateScrollDrag(mouseY);
   }

   private void updateScrollDrag(double mouseY) {
      if (this.maxScroll() <= 0) {
         this.scrollDragging = false;
         return;
      }
      int scroll = ScrollbarGeometry.scrollForPointerInTrack(this.scrollTrackTop(), this.scrollTrackSize(),
            this.viewHeight(), this.contentHeight(), ScrollbarPainter.MIN_THUMB,
            (int)Math.floor(mouseY), this.scrollGrab);
      this.scroll = Math.max(0, Math.min(this.maxScroll(), scroll));
   }

   private int rowTop(int index) {
      return ModManageLayout.rowTop(this.rowTops, index);
   }

   private int rowIndexAt(double mouseY) {
      return ModManageLayout.rowIndexAt(this.listTop, this.listBottom, this.scroll, this.rowTops, mouseY);
   }

   private int rowScreenY(int index) {
      return ModManageLayout.rowScreenY(this.listTop, this.scroll, this.rowTop(index));
   }

   private static int clampInt(int value, int min, int max) {
      return Math.max(min, Math.min(max, value));
   }

   private int lineY(int contentY) {
      return ModManageLayout.lineY(this.listTop, this.listBottom, this.scroll, contentY);
   }

   private int clampContentLine(int contentY) {
      return ModManageLayout.clampContentLine(contentY, this.contentHeight());
   }

   @Nullable
   private ModCatalog.Group findGroup(@Nullable String id) {
      return this.model.group(id);
   }

   private int groupRowIndex(String groupId) {
      for (int i = 0; i < this.rows.size(); i++) {
         Row row = this.rows.get(i);
         if (row.kind() == RowKind.GROUP && groupId.equals(row.group().id())) {
            return i;
         }
      }
      return -1;
   }

   /** Content-relative y just below the last row of a group (its tab rows included). */
   private int groupBlockBottomContent(int groupRowIndex) {
      if (groupRowIndex < 0 || groupRowIndex >= this.rows.size()) {
         return 0;
      }
      Row base = this.rows.get(groupRowIndex);
      String id = base.group().id();
      int y = this.rowTop(groupRowIndex) + base.height();
      for (int i = groupRowIndex + 1; i < this.rows.size(); i++) {
         Row row = this.rows.get(i);
         if (row.kind() != RowKind.TAB || !id.equals(row.group().id())) {
            break;
         }
         y += row.height();
      }
      return y;
   }

   private List<String> tabIds(ModCatalog.Group group) {
      List<String> out = new ArrayList<>();
      for (ModCatalog.Tab tab : group.tabs()) {
         if (tab.id() != null) {
            out.add(tab.id());
         }
      }
      return out;
   }

   @Nullable
   private ModCatalog.Tab findTab(String tabId) {
      for (ModCatalog.Group group : this.model.groups()) {
         for (ModCatalog.Tab tab : group.tabs()) {
            if (tabId.equals(tab.id())) {
               return tab;
            }
         }
      }
      return null;
   }

   private List<String> orderedSelectedTabs() {
      List<String> out = new ArrayList<>();
      for (Row row : this.rows) {
         if (row.kind() != RowKind.TAB || row.tab() == null) {
            continue;
         }
         ModCatalog.Tab tab = row.tab();
         if (tab.movable() && tab.id() != null && this.selected.contains(tab.id())) {
            out.add(tab.id());
         }
      }
      return out;
   }

   private Rect checkboxRect(int rowY, int rowH) {
      return new Rect(this.x + 8, rowY + (rowH - 12) / 2, 12, 12);
   }

   private Rect chevronRect(int rowY, int rowH) {
      return new Rect(this.x + 8, rowY + (rowH - 12) / 2, 12, 12);
   }

   private Rect handleRect(int rowY, int rowH) {
      return new Rect(this.x + this.w - 20, rowY + (rowH - 12) / 2, 12, 12);
   }

   private Rect closeRect() {
      return new Rect(this.x + this.w - 18, this.y + 6, 12, 12);
   }

   private Rect buttonRect(int bx, int by, Component label) {
      int bw = Math.max(32, UiDraw.font().width(label) + 14);
      return new Rect(bx, by, bw, 16);
   }

   private Rect batchRect() {
      return this.buttonRect(this.x + 10, this.toolbarY, Component.translatable("creativeinv.modmanage.batch"));
   }

   private Rect doneRect() {
      return this.buttonRect(this.x + 10, this.toolbarY, Component.translatable("creativeinv.modmanage.done"));
   }

   private Rect selectAllRect() {
      Rect done = this.doneRect();
      return this.buttonRect(done.x() + done.w() + 4, this.toolbarY,
            Component.translatable("creativeinv.modmanage.select_all"));
   }

   private Rect clearRect() {
      Rect all = this.selectAllRect();
      return this.buttonRect(all.x() + all.w() + 4, this.toolbarY, Component.translatable("creativeinv.modmanage.clear"));
   }

   /** The new-group button stays in the toolbar in both modes so tabs can always be dropped on it. */
   private Rect newRect() {
      Rect last = this.selecting ? this.clearRect() : this.batchRect();
      return this.buttonRect(last.x() + last.w() + 4, this.toolbarY,
            Component.translatable("creativeinv.modmanage.new_group"));
   }

   private Rect resetGroupsRect() {
      Component label = Component.translatable("creativeinv.modmanage.reset_groups");
      int bw = Math.max(32, UiDraw.font().width(label) + 14);
      return new Rect(this.x + this.w - 10 - bw, this.footerY + 3, bw, 16);
   }

   private Rect resetTabsRect() {
      Component label = Component.translatable("creativeinv.modmanage.reset_tabs");
      int bw = Math.max(32, UiDraw.font().width(label) + 14);
      Rect groups = this.resetGroupsRect();
      return new Rect(groups.x() - 4 - bw, this.footerY + 3, bw, 16);
   }

   private Rect undoRect() {
      Component label = Component.translatable("creativeinv.modmanage.undo");
      int bw = Math.max(32, UiDraw.font().width(label) + 14);
      Rect tabs = this.resetTabsRect();
      return new Rect(tabs.x() - 4 - bw, this.footerY + 3, bw, 16);
   }

   private Rect editRect(int rowY, int rowH) {
      Rect handle = this.handleRect(rowY, rowH);
      return new Rect(handle.x() - 16, rowY + (rowH - 12) / 2, 12, 12);
   }

   private void toggleExpanded(String groupId) {
      if (!this.expanded.remove(groupId)) {
         this.expanded.add(groupId);
      }
      this.rebuild();
   }

   private void beginGroupDrag(ModCatalog.Group group) {
      if (group.ungrouped()) {
         return;
      }
      this.drag = new Drag(false, group.id(), null, List.of(), List.of(group.id()));
      this.drop = null;
      this.tabDrop = null;
   }

   private void beginTabDrag(ModCatalog.Group group, ModCatalog.Tab tab) {
      if (!tab.movable() || tab.id() == null) {
         return;
      }
      List<String> movingTabs;
      if (this.selecting && this.selected.contains(tab.id())) {
         movingTabs = this.orderedSelectedTabs();
      } else {
         this.selected.clear();
         movingTabs = List.of(tab.id());
      }
      if (movingTabs.isEmpty()) {
         return;
      }
      this.drag = new Drag(true, group.id(), tab, List.copyOf(movingTabs), List.of());
      this.drop = null;
      this.tabDrop = null;
   }

   private @Nullable GroupDrop groupDropAt(double mouseX, double mouseY, Drag active) {
      if (this.viewHeight() <= 0 || this.rows.isEmpty() || mouseX < this.x || mouseX > this.x + this.w
            || mouseY < this.listTop || mouseY > this.listBottom) {
         return null;
      }
      int index = this.rowIndexAt(mouseY);
      String target;
      boolean after;
      int line;
      if (index < 0) {
         int rel = (int)(mouseY - this.listTop) + this.scroll;
         if (rel < this.contentHeight()) {
            return null;
         }
         target = null;
         after = true;
         line = this.contentHeight();
      } else {
         Row row = this.rows.get(index);
         if (row.kind() == RowKind.TAB) {
            int groupIndex = this.groupRowIndex(row.group().id());
            if (groupIndex < 0) {
               return null;
            }
            int top = this.rowTop(groupIndex);
            int bottom = this.groupBlockBottomContent(groupIndex);
            double midScreen = this.listTop - this.scroll + (top + bottom) / 2.0;
            target = row.group().id();
            after = mouseY >= midScreen;
            line = after ? bottom : top;
         } else {
            int sy = this.rowScreenY(index);
            target = row.group().id();
            after = mouseY >= sy + row.height() / 2.0;
            line = after && !row.group().ungrouped() ? this.groupBlockBottomContent(index) : this.rowTop(index);
         }
      }
      ModGroupLayout.Layout next = ModGroupLayout.movedMany(this.model.layout(), active.groups(), target, after);
      if (next.equals(this.model.layout())) {
         return null;
      }
      return new GroupDrop(target, after, this.clampContentLine(line), next);
   }

   private @Nullable TabDrop tabDropAt(double mouseX, double mouseY, Drag active) {
      if (this.newRect().hit(mouseX, mouseY)) {
         return new TabDrop(null, null, false, true, 0);
      }
      if (this.viewHeight() <= 0 || this.rows.isEmpty() || mouseX < this.x || mouseX > this.x + this.w
            || mouseY < this.listTop || mouseY > this.listBottom) {
         return null;
      }
      int index = this.rowIndexAt(mouseY);
      if (index < 0) {
         return null;
      }
      Row row = this.rows.get(index);
      String targetGroup;
      @Nullable
      String targetTab = null;
      boolean after;
      int line;
      if (row.kind() == RowKind.GROUP) {
         targetGroup = row.group().id();
         int sy = this.rowScreenY(index);
         boolean start = mouseY < sy + row.height() / 2.0;
         after = !start;
         line = after ? this.groupBlockBottomContent(index) : this.rowTop(index);
      } else {
         ModCatalog.Tab tab = row.tab();
         if (tab == null || tab.id() == null || active.tabs().contains(tab.id())) {
            return null;
         }
         targetGroup = row.group().id();
         targetTab = tab.id();
         int sy = this.rowScreenY(index);
         after = mouseY >= sy + row.height() / 2.0;
         line = after ? this.rowTop(index) + row.height() : this.rowTop(index);
      }
      ModCatalog.Group target = this.findGroup(targetGroup);
      if (target == null) {
         return null;
      }
      List<String> existing = this.tabIds(target);
      List<String> moving = active.tabs();
      List<String> desired = new ArrayList<>(existing);
      desired.removeAll(moving);
      int at;
      if (targetTab == null) {
         at = after ? desired.size() : 0;
      } else {
         int targetIndex = desired.indexOf(targetTab);
         if (targetIndex < 0) {
            return null;
         }
         at = targetIndex + (after ? 1 : 0);
      }
      desired.addAll(at, moving);
      if (desired.equals(existing)) {
         return null;
      }
      return new TabDrop(targetGroup, targetTab, after, false, this.clampContentLine(line));
   }

   private void updateDrop(double mouseX, double mouseY) {
      if (this.drag == null) {
         this.drop = null;
         this.tabDrop = null;
         return;
      }
      if (this.drag.tabDrag()) {
         this.tabDrop = this.tabDropAt(mouseX, mouseY, this.drag);
         this.drop = null;
      } else {
         this.drop = this.groupDropAt(mouseX, mouseY, this.drag);
         this.tabDrop = null;
      }
   }

   private void exitSelection() {
      this.selecting = false;
      this.selected.clear();
      this.drag = null;
      this.drop = null;
      this.tabDrop = null;
      this.rebuild();
   }

   private void reset() {
      this.selecting = false;
      this.selected.clear();
      this.expanded.clear();
      this.drag = null;
      this.drop = null;
      this.tabDrop = null;
      this.scroll = 0;
      if (this.host.resetGroupOrder()) {
         UiSounds.tick();
      }
      this.refreshModel();
   }

   private void createGroup(@Nullable List<String> tabs, boolean openEditor) {
      this.query = "";
      this.drag = null;
      this.drop = null;
      this.tabDrop = null;
      String defaultName = Component.translatable("creativeinv.groupedit.default_name").getString();
      String key = CreativeGroupsConfig.createGroup(defaultName, tabs == null ? List.of() : tabs);
      this.host.groupsChanged();
      this.expanded.add(key);
      this.refreshModel();
      this.scrollToGroup(key);
      if (openEditor) {
         this.ime.blur();
         Popups.open(new ModGroupEditorPanel(key, this.host, this::afterGroupChange));
      }
   }

   private void drawCheckbox(GuiGraphics g, Rect cb, boolean checked, Palette p, Theme t) {
      if (checked) {
         UiDraw.pixelRound(g, cb.x(), cb.y(), cb.w(), cb.h(), p.accent(), t.isVanilla() ? 0 : 2);
         Icons.draw(g, Icon.CHECK, cb.x() + 2, cb.y() + 2, 8, p.accentText());
      } else if (t.isVanilla()) {
         g.fill(cb.x(), cb.y(), cb.x() + cb.w(), cb.y() + cb.h(), p.bg());
         UiDraw.outline(g, cb.x(), cb.y(), cb.w(), cb.h(), p.borderStrong(), 0);
      } else {
         UiDraw.pixelRound(g, cb.x(), cb.y(), cb.w(), cb.h(), p.bg(), 2);
         UiDraw.outline(g, cb.x(), cb.y(), cb.w(), cb.h(), p.borderStrong(), 2);
      }
   }

   private void drawButton(
         GuiGraphics g, Font font, Rect rect, Component label, boolean hovered, boolean enabled, Palette p, Theme t) {
      int fill = !enabled ? p.surface() : hovered ? p.surfaceHover() : p.surface();
      if (t.isVanilla()) {
         g.fill(rect.x(), rect.y(), rect.x() + rect.w(), rect.y() + rect.h(), fill);
         UiDraw.outline(g, rect.x(), rect.y(), rect.w(), rect.h(), p.borderStrong(), 0);
      } else {
         UiDraw.pixelRound(g, rect.x(), rect.y(), rect.w(), rect.h(), fill, Math.max(0, t.radius()));
         UiDraw.outline(g, rect.x(), rect.y(), rect.w(), rect.h(), p.border(), Math.max(0, t.radius()));
      }
      FormattedCharSequence shown = UiDraw.truncate(label, Math.max(4, rect.w() - 8));
      int color = !enabled ? p.textDim() : hovered ? p.text() : p.textMuted();
      g.drawString(font, shown, rect.x() + (rect.w() - font.width(shown)) / 2, UiDraw.textY(rect.y(), rect.h()),
            color, t.textShadow());
   }

   private void drawRow(
         GuiGraphics g,
         Font font,
         Palette p,
         Theme t,
         Row row,
         int index,
         int sy,
         int hovered,
         double mouseX,
         double mouseY) {
      boolean shadow = t.textShadow();
      boolean hover = index == hovered;
      int rowH = row.height();
      ModCatalog.Group group = row.group();
      int rx = this.x + 6;
      int ry = sy + 1;
      int rw = this.w - 12;
      int rh = rowH - 2;
      if (row.kind() == RowKind.GROUP) {
         boolean source = this.drag != null && !this.drag.tabDrag() && this.drag.groups().contains(group.id());
         if (hover || source) {
            int fill = source ? DragFeedback.sourceFill(p) : p.surfaceHover();
            this.drawRowPlate(g, t, p, rx, ry, rw, rh, fill);
         }
         if (source) {
            DragFeedback.drawSource(g, t, p, rx, ry, rw, rh);
         }
         String q = this.query.trim();
         boolean chevronShown = this.chevronVisible(group, q);
         if (chevronShown) {
            Rect chevron = this.chevronRect(sy, rowH);
            boolean open = this.showTabs(group, q);
            Icons.draw(g, open ? Icon.CHEVRON_DOWN : Icon.CHEVRON_RIGHT, chevron.x() + 2, chevron.y() + 2, 8,
                  chevron.hit(mouseX, mouseY) ? p.text() : p.textMuted());
         }
         int labelX = this.x + (chevronShown ? 22 : 10);
         Rect handle = this.handleRect(sy, rowH);
         Rect edit = this.editRect(sy, rowH);
         boolean draggable = !group.ungrouped();
         int labelRoom = Math.max(10, edit.x() - labelX - 4);
         g.drawString(font, GroupHeaderStyle.fit(group.label(), labelRoom), labelX, UiDraw.textY(sy, rowH),
               source ? p.accentInk() : hover ? p.text() : p.textMuted(), shadow);
         Icons.draw(g, Icon.EDIT, edit.x() + 2, edit.y() + 2, 8,
               edit.hit(mouseX, mouseY) || hover ? p.text() : p.textDim());
         if (draggable) {
            Icons.draw(g, Icon.DRAG, handle.x() + 2, handle.y() + 2, 8,
                  source ? p.accentInk() : handle.hit(mouseX, mouseY) || hover ? p.text() : p.textDim());
         }
         return;
      }

      ModCatalog.Tab tab = row.tab();
      if (tab == null) {
         return;
      }
      boolean source = this.drag != null && this.drag.tabDrag() && tab.id() != null
            && this.drag.tabs().contains(tab.id());
      boolean checked = this.selecting && tab.id() != null && this.selected.contains(tab.id());
      if (hover || source || checked) {
         int fill = source ? DragFeedback.sourceFill(p) : checked ? p.surfaceActive() : p.surfaceHover();
         this.drawRowPlate(g, t, p, rx, ry, rw, rh, fill);
      }
      if (source) {
         DragFeedback.drawSource(g, t, p, rx, ry, rw, rh);
      }
      if (this.selecting && tab.movable() && tab.id() != null) {
         this.drawCheckbox(g, this.checkboxRect(sy, rowH), checked, p, t);
      }
      int iconX = this.x + (this.selecting ? 24 : 22);
      g.renderItem(tab.tab().getIconItem(), iconX, sy + (rowH - 16) / 2);
      int labelX = iconX + 20;
      if (ModTabOrigin.movedIn(group, tab)) {
         Icons.draw(g, Icon.REPLY, labelX, UiDraw.textY(sy, rowH) + 1, 8, p.textDim());
         labelX += 11;
      }
      Rect handle = this.handleRect(sy, rowH);
      int labelRoom = Math.max(10, (tab.movable() ? handle.x() : this.x + this.w - 10) - labelX - 4);
      g.drawString(font, UiDraw.truncate(tab.label(), labelRoom), labelX, UiDraw.textY(sy, rowH),
            source ? p.accentInk() : hover || checked ? p.text() : p.textMuted(), shadow);
      if (tab.movable()) {
         Icons.draw(g, Icon.DRAG, handle.x() + 2, handle.y() + 2, 8,
               source ? p.accentInk() : handle.hit(mouseX, mouseY) ? p.text() : p.textDim());
      }
   }

   private void drawRowPlate(GuiGraphics g, Theme t, Palette p, int x, int y, int w, int h, int fill) {
      if (t.isVanilla()) {
         g.fill(x, y, x + w, y + h, fill);
      } else {
         UiDraw.pixelRound(g, x, y, w, h, fill, Math.max(0, t.radius()));
      }
   }

   private void drawDragGhost(GuiGraphics g, Font font, Theme t, Palette p, int mouseX, int mouseY) {
      if (this.drag == null) {
         return;
      }
      Component label;
      ItemStack icon = ItemStack.EMPTY;
      boolean showIcon = this.drag.tabDrag();
      if (showIcon) {
         ModCatalog.Tab first = this.drag.tabs().isEmpty() ? null : this.findTab(this.drag.tabs().get(0));
         if (first == null) {
            return;
         }
         int count = this.drag.tabs().size();
         label = count > 1
               ? Component.translatable("creativeinv.modmanage.drag_many", first.label(), count)
               : first.label();
         icon = first.tab().getIconItem();
      } else {
         ModCatalog.Group group = this.findGroup(this.drag.groupId());
         if (group == null) {
            return;
         }
         label = GroupHeaderStyle.display(group.label());
      }
      DragFeedback.drawGhost(g, font, t, p, label, icon, showIcon, mouseX, mouseY);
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
         UiDraw.popupPlate(g, this.x, this.y, this.w, this.h, p.surface(), p.borderStrong(), 0.6F, 1.0F);
      }
      UiDraw.panelTexture(g, this.x, this.y, this.w, this.h, 1.0F);
      g.drawString(font, UiDraw.truncate(this.title, this.w - 40), this.x + 10, this.y + 8, p.text(), shadow);
      Rect close = this.closeRect();
      boolean closeHover = close.hit(mouseX, mouseY);
      if (closeHover) {
         if (t.isVanilla()) {
            g.fill(close.x(), close.y(), close.x() + close.w(), close.y() + close.h(), p.surfaceHover());
         } else {
            UiDraw.pixelRound(g, close.x(), close.y(), close.w(), close.h(), p.surfaceHover(), Math.max(0, t.radius()));
         }
      }
      Icons.draw(g, Icon.CLOSE, close.x() + 2, close.y() + 2, 8, closeHover ? p.text() : p.textMuted());
      UiDraw.hline(g, this.x + 8, this.y + 23, this.w - 16, p.border());

      UiDraw.rect(g, this.searchX, this.searchY, this.searchW, this.searchH, p.bg());
      UiDraw.outline(g, this.searchX, this.searchY, this.searchW, this.searchH, p.accent(), 2);
      Icons.draw(g, Icon.SEARCH, this.searchX + 4, this.searchY + 5, 8, p.textDim());
      int textX = this.searchX + 16;
      int textRoom = this.searchW - 20;
      if (this.query.isEmpty()) {
         g.drawString(font, UiDraw.truncate(Component.translatable("creativeinv.modmanage.search"), textRoom),
               textX, this.searchY + 5, p.textDim(), shadow);
      } else {
         FormattedCharSequence shown = UiDraw.truncate(Component.literal(this.query), textRoom);
         g.drawString(font, shown, textX, this.searchY + 5, p.text(), shadow);
         if ((Util.getMillis() / 500L) % 2L == 0L) {
            int cursorX = Math.min(textX + font.width(shown), this.searchX + this.searchW - 4);
            UiDraw.rect(g, cursorX, this.searchY + 4, 1, this.searchH - 8, p.text());
         }
      }

      if (!this.selecting) {
         Rect batch = this.batchRect();
         this.drawButton(g, font, batch, Component.translatable("creativeinv.modmanage.batch"),
               batch.hit(mouseX, mouseY), true, p, t);
      } else {
         Rect done = this.doneRect();
         this.drawButton(g, font, done, Component.translatable("creativeinv.modmanage.done"),
               done.hit(mouseX, mouseY), true, p, t);
         Rect all = this.selectAllRect();
         this.drawButton(g, font, all, Component.translatable("creativeinv.modmanage.select_all"),
               all.hit(mouseX, mouseY), true, p, t);
         Rect clear = this.clearRect();
         this.drawButton(g, font, clear, Component.translatable("creativeinv.modmanage.clear"),
               clear.hit(mouseX, mouseY), true, p, t);
      }
      boolean newGroupDrop = this.tabDrop != null && this.tabDrop.newGroup();
      Rect add = this.newRect();
      this.drawButton(g, font, add, Component.translatable("creativeinv.modmanage.new_group"),
            add.hit(mouseX, mouseY) || newGroupDrop, true, p, t);
      if (newGroupDrop) {
         UiDraw.outline(g, add.x(), add.y(), add.w(), add.h(), p.accent(), t.isVanilla() ? 0 : Math.max(0, t.radius()));
      }
      if (this.selecting) {
         int countX = add.x() + add.w() + 6;
         int countRoom = this.x + this.w - 10 - countX;
         if (countRoom > 12) {
            FormattedCharSequence count = UiDraw.truncate(
                  Component.translatable("creativeinv.modmanage.selected", this.selected.size()), countRoom);
            g.drawString(font, count, countX, UiDraw.textY(this.toolbarY, 16), p.textMuted(), shadow);
         }
      }

      boolean pointerInside = mouseX >= this.x && mouseX < this.x + this.w && mouseY >= this.y && mouseY < this.y + this.h;
      int hovered = pointerInside ? this.rowIndexAt(mouseY) : -1;
      int viewH = this.viewHeight();
      if (viewH > 0) {
         UiDraw.scissor(g, this.x + 4, this.listTop, this.w - 8, viewH);
         int top = 0;
         for (int i = 0; i < this.rows.size(); i++) {
            Row row = this.rows.get(i);
            int rh = row.height();
            int sy = this.listTop - this.scroll + top;
            if (sy + rh > this.listTop && sy < this.listBottom) {
               this.drawRow(g, font, p, t, row, i, sy, hovered, mouseX, mouseY);
            }
            top += rh;
         }
         if (this.rows.isEmpty()) {
            g.drawString(font, UiDraw.truncate(Component.translatable("creativeinv.modmanage.empty"), this.w - 24),
                  this.x + 12, this.listTop + 8, p.textMuted(), shadow);
         }
         if (this.drop != null) {
            DragFeedback.drawInsertionLine(g, this.x + 8, this.lineY(this.drop.lineY()), this.w - 16, p);
         }
         if (this.tabDrop != null && !this.tabDrop.newGroup()) {
            DragFeedback.drawInsertionLine(g, this.x + 24, this.lineY(this.tabDrop.lineY()), this.w - 34, p);
         }
         UiDraw.unscissor(g);
         int max = this.maxScroll();
         if (max > 0) {
            ScrollbarGeometry.Thumb thumb = this.scrollThumb();
            ScrollbarPainter.draw(g, t, p, this.scrollCenterX(), thumb.y(), thumb.size(),
                  this.scrollDragging || this.scrollbarAt(mouseX, mouseY), this.scrollDragging);
         }
      }

      UiDraw.hline(g, this.x + 8, this.footerY - 1, this.w - 16, p.border());
      Rect undo = this.undoRect();
      this.drawButton(g, font, undo, Component.translatable("creativeinv.modmanage.undo"),
            undo.hit(mouseX, mouseY), CreativeGroupsConfig.canUndo(), p, t);
      Rect resetTabs = this.resetTabsRect();
      this.drawButton(g, font, resetTabs, Component.translatable("creativeinv.modmanage.reset_tabs"),
            resetTabs.hit(mouseX, mouseY), this.canResetTabs, p, t);
      Rect resetGroups = this.resetGroupsRect();
      this.drawButton(g, font, resetGroups, Component.translatable("creativeinv.modmanage.reset_groups"),
            resetGroups.hit(mouseX, mouseY), this.canResetGroups, p, t);
      Component hint = Component.translatable(this.selecting
            ? "creativeinv.modmanage.hint.selecting"
            : "creativeinv.modmanage.hint");
      int hintRoom = undo.x() - (this.x + 10) - 6;
      if (hintRoom > 10) {
         g.drawString(font, UiDraw.truncate(hint, hintRoom), this.x + 10,
               UiDraw.textY(resetTabs.y(), resetTabs.h()), p.textDim(), shadow);
         boolean overHint = mouseX >= this.x + 10 && mouseX < undo.x() - 6
               && mouseY >= resetTabs.y() - 2 && mouseY < resetTabs.y() + resetTabs.h() + 2;
         if (overHint && font.width(hint) > hintRoom) {
            g.renderTooltip(font, hint, (int)mouseX, (int)mouseY);
         }
      }
      this.drawDragGhost(g, font, t, p, mouseX, mouseY);
      if (hovered >= 0 && hovered < this.rows.size()
            && mouseX >= this.x && mouseX < this.x + this.w
            && mouseY >= this.listTop && mouseY < this.listBottom) {
         Row hoveredRow = this.rows.get(hovered);
         ModCatalog.Tab tab = hoveredRow.tab();
         if (hoveredRow.kind() == RowKind.TAB && tab != null
               && ModTabOrigin.movedIn(hoveredRow.group(), tab)) {
            Component origin = this.groupDisplayName(this.host.model(), tab.homeGroup());
            g.renderTooltip(font, Component.translatable("creativeinv.modmanage.moved_from", origin),
                  (int)mouseX, (int)mouseY);
         }
      }
   }

   private Component groupDisplayName(ModCatalog.Model current, @Nullable String groupId) {
      if (groupId == null) {
         return Component.empty();
      }
      ModCatalog.Group origin = current.group(groupId);
      return origin != null ? origin.label() : Component.literal(groupId);
   }

   @Override
   public boolean mouseClicked(double mouseX, double mouseY, int button) {
      if (button != 0) {
         return true;
      }
      if (this.closeRect().hit(mouseX, mouseY)) {
         UiSounds.click();
         Popups.close(this);
         return true;
      }
      if (this.resetGroupsRect().hit(mouseX, mouseY)) {
         if (this.host.resetGroupOrder()) {
            UiSounds.click();
            this.refreshModel();
         }
         return true;
      }
      if (this.resetTabsRect().hit(mouseX, mouseY)) {
         if (this.host.resetAllTabOrder()) {
            UiSounds.click();
            this.refreshModel();
         }
         return true;
      }
      if (this.undoRect().hit(mouseX, mouseY)) {
         if (CreativeGroupsConfig.undo()) {
            UiSounds.tick();
            this.host.groupsChanged();
            this.refreshModel();
         }
         return true;
      }
      if (this.scrollbarAt(mouseX, mouseY)) {
         this.beginScrollDrag(mouseY);
         return true;
      }
      if (!this.selecting) {
         if (this.batchRect().hit(mouseX, mouseY)) {
            UiSounds.click();
            this.selecting = true;
            this.selected.clear();
            this.drag = null;
            this.drop = null;
            this.tabDrop = null;
            this.rebuild();
            return true;
         }
      } else {
         if (this.doneRect().hit(mouseX, mouseY)) {
            UiSounds.click();
            this.exitSelection();
            return true;
         }
         if (this.selectAllRect().hit(mouseX, mouseY)) {
            UiSounds.click();
            for (Row row : this.rows) {
               if (row.kind() == RowKind.TAB && row.tab() != null && row.tab().movable() && row.tab().id() != null) {
                  this.selected.add(row.tab().id());
               }
            }
            return true;
         }
         if (this.clearRect().hit(mouseX, mouseY)) {
            UiSounds.click();
            this.selected.clear();
            return true;
         }
      }
      if (this.newRect().hit(mouseX, mouseY)) {
         UiSounds.click();
         this.createGroup(List.of(), true);
         return true;
      }
      int index = this.rowIndexAt(mouseY);
      if (index >= 0 && mouseX >= this.x + 6 && mouseX < this.x + this.w - 6) {
         Row row = this.rows.get(index);
         int sy = this.rowScreenY(index);
         int rowH = row.height();
         if (row.kind() == RowKind.GROUP) {
            ModCatalog.Group group = row.group();
            if (this.editRect(sy, rowH).hit(mouseX, mouseY)) {
               UiSounds.click();
               this.ime.blur();
               Popups.open(new ModGroupEditorPanel(group.id(), this.host, this::afterGroupChange));
               return true;
            }
            if (!group.ungrouped() && this.handleRect(sy, rowH).hit(mouseX, mouseY)) {
               this.beginGroupDrag(group);
               return true;
            }
            if (this.chevronVisible(group, this.query.trim())
                  && this.chevronRect(sy, rowH).hit(mouseX, mouseY)) {
               this.toggleExpanded(group.id());
               return true;
            }
            if (this.chevronVisible(group, this.query.trim())) {
               this.toggleExpanded(group.id());
            }
            return true;
         }
         if (row.kind() == RowKind.TAB && row.tab() != null) {
            ModCatalog.Tab tab = row.tab();
            if (tab.movable() && tab.id() != null && this.handleRect(sy, rowH).hit(mouseX, mouseY)) {
               this.beginTabDrag(row.group(), tab);
               return true;
            }
            if (this.selecting && tab.movable() && tab.id() != null) {
               if (!this.selected.remove(tab.id())) {
                  this.selected.add(tab.id());
               }
               UiSounds.click();
            }
            return true;
         }
      }
      return true;
   }

   @Override
   public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY) {
      if (button != 0) {
         return true;
      }
      if (this.scrollDragging) {
         this.updateScrollDrag(mouseY);
         return true;
      }
      if (this.drag == null) {
         return true;
      }
      int max = this.maxScroll();
      if (max > 0) {
         int delta = 0;
         if (mouseY < this.listTop + 10) {
            delta = -8;
         } else if (mouseY > this.listBottom - 10) {
            delta = 8;
         }
         if (delta != 0) {
            this.scroll = Math.max(0, Math.min(max, this.scroll + delta));
            this.updateDrop(mouseX, mouseY);
         }
      }
      this.updateDrop(mouseX, mouseY);
      return true;
   }

   @Override
   public boolean mouseReleased(double mouseX, double mouseY, int button) {
      if (button == 0 && this.scrollDragging) {
         this.scrollDragging = false;
         this.scrollGrab = 0;
         return true;
      }
      if (button != 0 || this.drag == null) {
         return false;
      }
      this.updateDrop(mouseX, mouseY);
      Drag active = this.drag;
      GroupDrop groupDrop = this.drop;
      TabDrop tabDropNow = this.tabDrop;
      this.drag = null;
      this.drop = null;
      this.tabDrop = null;
      if (active.tabDrag()) {
         if (tabDropNow != null && tabDropNow.newGroup()) {
            this.createGroup(active.tabs(), true);
            UiSounds.tick();
         } else if (tabDropNow != null) {
            this.host.moveTabs(active.tabs(), tabDropNow.targetGroup(), tabDropNow.targetTab(), tabDropNow.after());
            if (this.selecting) {
               this.selected.clear();
            }
            this.refreshModel();
            UiSounds.tick();
         }
      } else if (groupDrop != null) {
         this.host.moveGroups(groupDrop.next());
         this.refreshModel();
         UiSounds.tick();
      }
      return true;
   }

   @Override
   public boolean mouseScrolled(double mouseX, double mouseY, double scrollY) {
      this.scroll = Math.max(0, Math.min(this.maxScroll(), this.scroll - (int)(scrollY * 30.0)));
      return true;
   }

   @Override
   public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
      if (keyCode == 256) {
         if (this.selecting) {
            this.exitSelection();
            return true;
         }
         if (this.drag != null) {
            this.drag = null;
            this.drop = null;
            this.tabDrop = null;
            return true;
         }
         return false;
      }
      if (this.drag != null) {
         return true;
      }
      if (keyCode == 259) {
         if (!this.query.isEmpty()) {
            int cp = this.query.codePointBefore(this.query.length());
            this.query = this.query.substring(0, this.query.length() - Character.charCount(cp));
            this.queryChanged();
         }
         return true;
      }
      if (keyCode == 264 || keyCode == 265) {
         int delta = keyCode == 264 ? 18 : -18;
         this.scroll = Math.max(0, Math.min(this.maxScroll(), this.scroll + delta));
         return true;
      }
      return false;
   }

   @Override
   public boolean charTyped(char character, int modifiers) {
      if (this.drag != null || this.query.length() >= MAX_QUERY || !SharedConstants.isAllowedChatCharacter(character)) {
         return false;
      }
      this.query = this.query + character;
      this.queryChanged();
      return true;
   }

   private void queryChanged() {
      this.scroll = 0;
      this.drag = null;
      this.drop = null;
      this.tabDrop = null;
      this.rebuild();
      this.ime.caretMoved();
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
      CreativeGroupsConfig.flush();
      CreativeConfig.flush();
      CreativeGroupsConfig.endUndoSession();
   }
}
