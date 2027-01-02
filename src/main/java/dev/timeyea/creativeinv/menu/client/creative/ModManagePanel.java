package dev.timeyea.creativeinv.menu.client.creative;

import dev.timeyea.creativeinv.compat.ImBlockerFocus;
import dev.timeyea.creativeinv.core.gfx.DragFeedback;
import dev.timeyea.creativeinv.core.gfx.Icon;
import dev.timeyea.creativeinv.core.gfx.Icons;
import dev.timeyea.creativeinv.core.gfx.ScrollbarGeometry;
import dev.timeyea.creativeinv.core.gfx.ScrollbarPainter;
import dev.timeyea.creativeinv.core.gfx.UiDraw;
import dev.timeyea.creativeinv.core.theme.Palette;
import dev.timeyea.creativeinv.core.theme.Theme;
import dev.timeyea.creativeinv.core.widget.UiSounds;
import dev.timeyea.creativeinv.core.widget.popup.MenuPopup;
import dev.timeyea.creativeinv.core.widget.popup.Popup;
import dev.timeyea.creativeinv.core.widget.popup.Popups;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.SharedConstants;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

/**
 * Modal mod-management panel opened from the sidebar context menu. The panel is split into a left
 * group list and a right tab list of the selected group, and has two modes: {@link Mode#GROUPS}
 * (pick a group, check tabs to move or remove them, drag tabs onto a group or New group to create
 * one) and {@link Mode#ORDER} (reorder groups and the selected group's tabs with drag handles or
 * the arrow buttons). All edits stay in an in-memory {@link ModGroupDraft} shown only inside this
 * panel; Apply writes the draft to the configuration in one step, Cancel (or closing without
 * applying) discards it. The {@link Host} only supplies the installed registry tabs, their default
 * labels and the callback that refreshes the screen after a commit.
 */
public final class ModManagePanel implements Popup {
   public enum Mode {
      GROUPS,
      ORDER
   }

   public interface Host {
      /** Installed non-inventory/hotbar creative tabs in registry order. */
      List<CreativeModeTab> registryTabs();

      /** Natural labels for namespace groups, keyed by group id. */
      Map<String, Component> defaultLabels();

      /** Called after the panel commits its draft to the live configuration. */
      void applied();
   }

   /** Registry tab ids in registry order, skipping tabs without an id. */
   static List<String> registryIds(Host host) {
      List<String> ids = new ArrayList<>();
      for (CreativeModeTab tab : host.registryTabs()) {
         String id = TabOrder.id(tab);
         if (id != null && !id.isEmpty()) {
            ids.add(id);
         }
      }
      return ids;
   }

   /** Resolves a draft into the catalog model the panel and editor draw from. */
   public static ModCatalog.Model modelOf(ModGroupDraft draft, Host host) {
      List<String> ids = registryIds(host);
      ModGroupResolver.Result resolved = ModGroupResolver.resolve(ids, draft.defs());
      ModGroupLayout.Layout layout = ModGroupLayout.resolve(resolved.ids(), draft.modOrder());
      return ModCatalog.build(layout, host.registryTabs(), host.defaultLabels(), draft.tabOrder(), resolved);
   }

   /**
    * A group drag carries {@code groupId}; a tab drag carries {@code tabs} in display order and
    * {@code groupId} is the source group. For a tab drag {@code tab} is the row that started the
    * drag (used for the ghost when only one tab is moving).
    */
   private record Drag(boolean tabDrag, String groupId, @Nullable ModCatalog.Tab tab, List<String> tabs) {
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
   private static final int LEFT_ROW_H = 22;
   private static final int RIGHT_ROW_H = 18;
   private static final int HEADER_H = 15;
   private static final int LEFT_MIN_W = 92;
   private static final int LEFT_MAX_W = 150;
   private static final int SCROLL_NONE = 0;
   private static final int SCROLL_LEFT = 1;
   private static final int SCROLL_RIGHT = 2;

   private final Component title;
   private final Host host;
   private ModGroupDraft draft;
   private Mode mode = Mode.GROUPS;
   private boolean confirmDiscard;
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
   private final int leftX;
   private final int leftW;
   private final int dividerX;
   private final int rightX;
   private final int rightW;
   private final int paneTop;
   private ModCatalog.Model model;
   private final List<ModCatalog.Group> leftGroups = new ArrayList<>();
   private final List<ModCatalog.Tab> rightTabs = new ArrayList<>();
   private int[] leftTops = new int[]{0};
   private int[] rightTops = new int[]{0};
   private int leftScroll;
   private int rightScroll;
   @Nullable
   private String activeGroup;
   private final Set<String> selected = new LinkedHashSet<>();
   private boolean canResetGroups;
   private int dirtyCount;
   private String query = "";
   private final ImBlockerFocus.Handle ime;
   private boolean closed;
   private int scrollDragging = SCROLL_NONE;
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
      this.draft = ModGroupDraft.capture();
      Minecraft mc = Minecraft.getInstance();
      int sw = mc.getWindow().getGuiScaledWidth();
      int sh = mc.getWindow().getGuiScaledHeight();
      ModManageLayout.Frame frame = ModManageLayout.frame(sw, sh);
      this.w = frame.w();
      this.h = frame.h();
      this.x = frame.x();
      this.y = frame.y();
      this.searchX = frame.searchX();
      this.searchY = frame.searchY();
      this.searchW = frame.searchW();
      this.searchH = frame.searchH();
      this.toolbarY = frame.toolbarY();
      this.listTop = frame.listTop();
      this.listBottom = frame.listBottom();
      this.footerY = frame.footerY();
      this.leftX = this.x + 8;
      this.leftW = clampInt((this.w - 24) * 38 / 100, LEFT_MIN_W, LEFT_MAX_W);
      this.dividerX = this.leftX + this.leftW;
      this.rightX = this.dividerX + 10;
      this.rightW = this.x + this.w - 8 - this.rightX;
      this.paneTop = this.listTop + HEADER_H;
      this.model = modelOf(this.draft, this.host);
      if (initialGroup != null && this.model.group(initialGroup) != null) {
         this.activeGroup = initialGroup;
      } else {
         this.activeGroup = this.firstGroupId();
      }
      this.rebuild();
      this.updateResetFlags();
      this.scrollToGroup(this.activeGroup);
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
      this.rebuildLeft();
      this.rebuildRight();
      this.clampScrolls();
   }

   private void rebuildLeft() {
      this.leftGroups.clear();
      String q = this.query.trim();
      for (ModCatalog.Group group : this.model.groups()) {
         if (q.isEmpty() || ModPanelFilter.matchesGroup(group, q)) {
            this.leftGroups.add(group);
         }
      }
      int[] heights = new int[this.leftGroups.size()];
      Arrays.fill(heights, LEFT_ROW_H);
      this.leftTops = ModManageLayout.rowTops(heights);
   }

   private void rebuildRight() {
      this.rightTabs.clear();
      ModCatalog.Group group = this.activeGroup();
      if (group != null) {
         String q = this.query.trim();
         if (q.isEmpty() || ModPanelFilter.matchesGroupName(group, q)) {
            this.rightTabs.addAll(group.tabs());
         } else {
            this.rightTabs.addAll(ModPanelFilter.matchingTabs(group, q));
         }
      }
      int[] heights = new int[this.rightTabs.size()];
      Arrays.fill(heights, RIGHT_ROW_H);
      this.rightTops = ModManageLayout.rowTops(heights);
   }

   /** Rebuilds the catalog model from the draft, then prunes stale selection/group state. */
   private void refreshModel() {
      this.model = modelOf(this.draft, this.host);
      this.confirmDiscard = false;
      if (this.activeGroup == null || this.model.group(this.activeGroup) == null) {
         this.activeGroup = this.firstGroupId();
      }
      Set<String> activeIds = new LinkedHashSet<>();
      ModCatalog.Group active = this.activeGroup();
      if (active != null) {
         for (ModCatalog.Tab tab : active.tabs()) {
            if (tab.movable() && tab.id() != null) {
               activeIds.add(tab.id());
            }
         }
      }
      this.selected.retainAll(activeIds);
      this.rebuild();
      this.updateResetFlags();
   }

   /**
    * Called by the group editor after it merges its fork into the draft. {@code selectId} names a
    * newly created group to select; null keeps the current selection.
    */
   private void afterGroupChange(@Nullable String selectId) {
      if (selectId != null) {
         this.activeGroup = selectId;
         this.selected.clear();
      }
      this.refreshModel();
      this.scrollToGroup(this.activeGroup);
   }

   private void updateResetFlags() {
      List<String> natural = ModGroupResolver
            .resolve(registryIds(this.host), this.draft.defs()).ids();
      this.canResetGroups = !ModGroupLayout.resolve(natural, List.of())
            .equals(ModGroupLayout.resolve(natural, this.draft.modOrder()));
      this.dirtyCount = this.draft.changeCount();
   }

   private boolean canResetActiveGroupTabs() {
      ModCatalog.Group group = this.activeGroup();
      return group != null
            && this.draft.canResetGroupTabs(group.id(), this.tabIds(group), registryIds(this.host));
   }

   private boolean resetActiveGroupTabs() {
      ModCatalog.Group group = this.activeGroup();
      return group != null
            && this.draft.resetGroupTabs(group.id(), this.tabIds(group), registryIds(this.host));
   }

   @Nullable
   private String firstGroupId() {
      for (ModCatalog.Group group : this.model.groups()) {
         if (!group.ungrouped()) {
            return group.id();
         }
      }
      return this.model.groups().isEmpty() ? null : this.model.groups().get(0).id();
   }

   @Nullable
   private ModCatalog.Group activeGroup() {
      return this.activeGroup == null ? null : this.model.group(this.activeGroup);
   }

   @Nullable
   private ModCatalog.Group findGroup(@Nullable String id) {
      return id == null ? null : this.model.group(id);
   }

   private int leftGroupIndex(String groupId) {
      for (int i = 0; i < this.leftGroups.size(); i++) {
         if (groupId.equals(this.leftGroups.get(i).id())) {
            return i;
         }
      }
      return -1;
   }

   private void scrollToGroup(@Nullable String groupId) {
      if (groupId == null) {
         return;
      }
      int index = this.leftGroupIndex(groupId);
      if (index < 0) {
         return;
      }
      int top = this.leftRowTop(index);
      int bottom = top + LEFT_ROW_H;
      int view = this.viewHeight();
      if (top < this.leftScroll) {
         this.leftScroll = top;
      } else if (bottom > this.leftScroll + view) {
         this.leftScroll = bottom - view;
      }
      this.leftScroll = Math.max(0, Math.min(this.maxLeftScroll(), this.leftScroll));
   }

   private int viewHeight() {
      return ModManageLayout.viewHeight(this.paneTop, this.listBottom);
   }

   private int leftContentHeight() {
      return ModManageLayout.contentHeight(this.leftTops);
   }

   private int rightContentHeight() {
      return ModManageLayout.contentHeight(this.rightTops);
   }

   private int maxLeftScroll() {
      return Math.max(0, this.leftContentHeight() - this.viewHeight());
   }

   private int maxRightScroll() {
      return Math.max(0, this.rightContentHeight() - this.viewHeight());
   }

   private void clampScrolls() {
      this.leftScroll = Math.max(0, Math.min(this.maxLeftScroll(), this.leftScroll));
      this.rightScroll = Math.max(0, Math.min(this.maxRightScroll(), this.rightScroll));
   }

   private int scrollCenterLeft() {
      return this.leftX + this.leftW - 2;
   }

   private int scrollCenterRight() {
      return this.rightX + this.rightW - 2;
   }

   private int scrollTrackTop() {
      return this.paneTop + ScrollbarPainter.TRACK_INSET;
   }

   private int scrollTrackSize() {
      return Math.max(0, this.viewHeight() - ScrollbarPainter.TRACK_INSET * 2);
   }

   private ScrollbarGeometry.Thumb thumbFor(int scroll, int contentHeight) {
      return ScrollbarGeometry.thumbInTrack(this.scrollTrackTop(), this.scrollTrackSize(), this.viewHeight(),
            contentHeight, scroll, ScrollbarPainter.MIN_THUMB);
   }

   private boolean scrollbarAt(double mouseX, double mouseY, int centerX, int contentHeight, int scroll) {
      return contentHeight > this.viewHeight()
            && ScrollbarGeometry.hitTrack((int)Math.floor(mouseX), (int)Math.floor(mouseY),
                  centerX, this.scrollTrackTop(), this.scrollTrackSize(),
                  ScrollbarPainter.THUMB_WIDTH / 2);
   }

   private boolean leftScrollbarAt(double mouseX, double mouseY) {
      return this.scrollbarAt(mouseX, mouseY, this.scrollCenterLeft(), this.leftContentHeight(), this.leftScroll);
   }

   private boolean rightScrollbarAt(double mouseX, double mouseY) {
      return this.scrollbarAt(mouseX, mouseY, this.scrollCenterRight(), this.rightContentHeight(), this.rightScroll);
   }

   private void beginScrollDrag(int pane, double mouseY) {
      int content = pane == SCROLL_LEFT ? this.leftContentHeight() : this.rightContentHeight();
      int scroll = pane == SCROLL_LEFT ? this.leftScroll : this.rightScroll;
      ScrollbarGeometry.Thumb thumb = this.thumbFor(scroll, content);
      int y = (int)Math.floor(mouseY);
      if (y >= thumb.y() && y < thumb.y() + thumb.size()) {
         this.scrollGrab = y - thumb.y();
      } else {
         this.scrollGrab = thumb.size() / 2;
      }
      this.scrollDragging = pane;
      this.updateScrollDrag(mouseY);
   }

   private void updateScrollDrag(double mouseY) {
      int pane = this.scrollDragging;
      if (pane == SCROLL_NONE) {
         return;
      }
      int content = pane == SCROLL_LEFT ? this.leftContentHeight() : this.rightContentHeight();
      int max = Math.max(0, content - this.viewHeight());
      if (max <= 0) {
         this.scrollDragging = SCROLL_NONE;
         return;
      }
      int scroll = ScrollbarGeometry.scrollForPointerInTrack(this.scrollTrackTop(), this.scrollTrackSize(),
            this.viewHeight(), content, ScrollbarPainter.MIN_THUMB,
            (int)Math.floor(mouseY), this.scrollGrab);
      int clamped = Math.max(0, Math.min(max, scroll));
      if (pane == SCROLL_LEFT) {
         this.leftScroll = clamped;
      } else {
         this.rightScroll = clamped;
      }
   }

   private int leftRowTop(int index) {
      return ModManageLayout.rowTop(this.leftTops, index);
   }

   private int rightRowTop(int index) {
      return ModManageLayout.rowTop(this.rightTops, index);
   }

   private int leftRowIndexAt(double mouseY) {
      return ModManageLayout.rowIndexAt(this.paneTop, this.listBottom, this.leftScroll, this.leftTops, mouseY);
   }

   private int rightRowIndexAt(double mouseY) {
      return ModManageLayout.rowIndexAt(this.paneTop, this.listBottom, this.rightScroll, this.rightTops, mouseY);
   }

   private int leftRowScreenY(int index) {
      return ModManageLayout.rowScreenY(this.paneTop, this.leftScroll, this.leftRowTop(index));
   }

   private int rightRowScreenY(int index) {
      return ModManageLayout.rowScreenY(this.paneTop, this.rightScroll, this.rightRowTop(index));
   }

   private int lineLeft(int contentY) {
      return ModManageLayout.lineY(this.paneTop, this.listBottom, this.leftScroll, contentY);
   }

   private int lineRight(int contentY) {
      return ModManageLayout.lineY(this.paneTop, this.listBottom, this.rightScroll, contentY);
   }

   private int clampLineLeft(int contentY) {
      return ModManageLayout.clampContentLine(contentY, this.leftContentHeight());
   }

   private int clampLineRight(int contentY) {
      return ModManageLayout.clampContentLine(contentY, this.rightContentHeight());
   }

   private boolean inLeftPane(double mouseX, double mouseY) {
      return mouseX >= this.leftX && mouseX < this.leftX + this.leftW
            && mouseY >= this.paneTop && mouseY < this.listBottom;
   }

   private boolean inRightPane(double mouseX, double mouseY) {
      return mouseX >= this.rightX && mouseX < this.rightX + this.rightW
            && mouseY >= this.paneTop && mouseY < this.listBottom;
   }

   private static int clampInt(int value, int min, int max) {
      return Math.max(min, Math.min(max, value));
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

   /** Selected tabs in the active group's display order. */
   private List<String> orderedSelectedTabs() {
      List<String> out = new ArrayList<>();
      ModCatalog.Group group = this.activeGroup();
      if (group == null) {
         return out;
      }
      for (ModCatalog.Tab tab : group.tabs()) {
         if (tab.movable() && tab.id() != null && this.selected.contains(tab.id())) {
            out.add(tab.id());
         }
      }
      return out;
   }

   private boolean canSelectAll() {
      for (ModCatalog.Tab tab : this.rightTabs) {
         if (tab.movable() && tab.id() != null && !this.selected.contains(tab.id())) {
            return true;
         }
      }
      return false;
   }

   private Rect closeRect() {
      return new Rect(this.x + this.w - 18, this.y + 6, 12, 12);
   }

   private Rect modeOrderRect() {
      Component label = Component.translatable("creativeinv.modmanage.mode.order");
      int bw = Math.max(28, UiDraw.font().width(label) + 12);
      Rect close = this.closeRect();
      return new Rect(close.x() - 4 - bw, this.y + 5, bw, 14);
   }

   private Rect modeGroupsRect() {
      Component label = Component.translatable("creativeinv.modmanage.mode.groups");
      int bw = Math.max(28, UiDraw.font().width(label) + 12);
      Rect order = this.modeOrderRect();
      return new Rect(order.x() - 4 - bw, this.y + 5, bw, 14);
   }

   private static int buttonWidth(Component label) {
      return Math.max(32, UiDraw.font().width(label) + 14);
   }

   private Rect buttonRect(int bx, int by, Component label) {
      return new Rect(bx, by, buttonWidth(label), 16);
   }

   private Rect newRect() {
      return this.buttonRect(this.x + 10, this.toolbarY,
            Component.translatable("creativeinv.modmanage.new_group"));
   }

   private Rect moveToRect() {
      Rect add = this.newRect();
      return this.buttonRect(add.x() + add.w() + 4, this.toolbarY,
            Component.translatable("creativeinv.modmanage.move_to"));
   }

   private Rect clearRect() {
      Component label = Component.translatable("creativeinv.modmanage.clear");
      int bw = buttonWidth(label);
      return new Rect(this.x + this.w - 10 - bw, this.toolbarY, bw, 16);
   }

   private Rect selectAllRect() {
      Rect clear = this.clearRect();
      return this.buttonRect(clear.x() - 4 - buttonWidth(Component.translatable("creativeinv.modmanage.select_all")),
            this.toolbarY, Component.translatable("creativeinv.modmanage.select_all"));
   }

   private Rect applyRect() {
      Component label = Component.translatable("creativeinv.modmanage.apply");
      int bw = buttonWidth(label);
      return new Rect(this.x + this.w - 10 - bw, this.footerY + 3, bw, 16);
   }

   private Rect cancelRect() {
      Component label = Component.translatable("creativeinv.modmanage.cancel");
      int bw = buttonWidth(label);
      Rect apply = this.applyRect();
      return new Rect(apply.x() - 4 - bw, this.footerY + 3, bw, 16);
   }

   private Rect resetTabsRect() {
      return this.buttonRect(this.x + 10, this.toolbarY,
            Component.translatable("creativeinv.modmanage.reset_tabs"));
   }

   private Rect resetGroupsRect() {
      Rect tabs = this.resetTabsRect();
      return this.buttonRect(tabs.x() + tabs.w() + 4, this.toolbarY,
            Component.translatable("creativeinv.modmanage.reset_groups"));
   }

   private Rect undoRect() {
      Component label = Component.translatable("creativeinv.modmanage.undo");
      int bw = buttonWidth(label);
      Rect cancel = this.cancelRect();
      return new Rect(cancel.x() - 4 - bw, this.footerY + 3, bw, 16);
   }

   private Rect leftEditRect(int rowY, int rowH) {
      return new Rect(this.leftX + this.leftW - 18, rowY + (rowH - 12) / 2, 12, 12);
   }

   private Rect leftHandleRect(int rowY, int rowH) {
      return new Rect(this.leftX + this.leftW - 18, rowY + (rowH - 12) / 2, 12, 12);
   }

   private Rect leftDownRect(int rowY, int rowH) {
      Rect handle = this.leftHandleRect(rowY, rowH);
      return new Rect(handle.x() - 14, handle.y(), 12, 12);
   }

   private Rect leftUpRect(int rowY, int rowH) {
      Rect down = this.leftDownRect(rowY, rowH);
      return new Rect(down.x() - 14, down.y(), 12, 12);
   }

   private Rect rightCheckboxRect(int rowY, int rowH) {
      return new Rect(this.rightX + 8, rowY + (rowH - 12) / 2, 12, 12);
   }

   private Rect rightHandleRect(int rowY, int rowH) {
      return new Rect(this.rightX + this.rightW - 18, rowY + (rowH - 12) / 2, 12, 12);
   }

   private Rect rightDownRect(int rowY, int rowH) {
      Rect handle = this.rightHandleRect(rowY, rowH);
      return new Rect(handle.x() - 14, handle.y(), 12, 12);
   }

   private Rect rightUpRect(int rowY, int rowH) {
      Rect down = this.rightDownRect(rowY, rowH);
      return new Rect(down.x() - 14, down.y(), 12, 12);
   }

   private Rect rightRemoveRect(int rowY, int rowH) {
      Rect handle = this.rightHandleRect(rowY, rowH);
      return new Rect(handle.x() - 14, handle.y(), 12, 12);
   }

   private boolean canMoveGroup(String groupId, int delta) {
      if (this.mode != Mode.ORDER || ModGroupDef.UNGROUPED_ID.equals(groupId)) {
         return false;
      }
      List<String> order = this.model.layout().order();
      int index = order.indexOf(groupId);
      int target = index + delta;
      if (index < 0 || target < 0 || target >= order.size()) {
         return false;
      }
      return !ModGroupDef.UNGROUPED_ID.equals(order.get(target));
   }

   private boolean canMoveTab(ModCatalog.Group group, ModCatalog.Tab tab, int delta) {
      if (this.mode != Mode.ORDER || tab.id() == null) {
         return false;
      }
      List<String> ids = this.tabIds(group);
      int index = ids.indexOf(tab.id());
      int target = index + delta;
      return index >= 0 && target >= 0 && target < ids.size();
   }

   private void moveGroup(String groupId, int delta) {
      ModGroupLayout.Layout layout = this.model.layout();
      List<String> order = layout.order();
      int index = order.indexOf(groupId);
      int target = index + delta;
      if (index < 0 || target < 0 || target >= order.size()) {
         return;
      }
      String neighbour = order.get(target);
      if (ModGroupDef.UNGROUPED_ID.equals(neighbour)) {
         return;
      }
      ModGroupLayout.Layout next = ModGroupLayout.movedMany(layout, List.of(groupId), neighbour, delta > 0);
      if (next.equals(layout)) {
         return;
      }
      this.draft.setModOrder(next.order());
      this.refreshModel();
   }

   private void moveTab(ModCatalog.Group group, ModCatalog.Tab tab, int delta) {
      if (tab.id() == null) {
         return;
      }
      List<String> ids = this.tabIds(group);
      int index = ids.indexOf(tab.id());
      int target = index + delta;
      if (index < 0 || target < 0 || target >= ids.size()) {
         return;
      }
      String neighbour = ids.get(target);
      if (this.draft.moveTabs(List.of(tab.id()), group.id(), neighbour, delta > 0, ids)) {
         this.refreshModel();
      }
   }

   private void selectGroup(String groupId) {
      if (groupId.equals(this.activeGroup)) {
         return;
      }
      this.activeGroup = groupId;
      this.rightScroll = 0;
      this.selected.clear();
      this.rebuildRight();
      this.rightScroll = Math.max(0, Math.min(this.maxRightScroll(), this.rightScroll));
   }

   private void beginGroupDrag(ModCatalog.Group group) {
      if (this.mode != Mode.ORDER || group.ungrouped()) {
         return;
      }
      this.drag = new Drag(false, group.id(), null, List.of());
      this.drop = null;
      this.tabDrop = null;
   }

   private void beginTabDrag(ModCatalog.Group group, ModCatalog.Tab tab) {
      if (!tab.movable() || tab.id() == null) {
         return;
      }
      List<String> moving;
      if (this.mode == Mode.GROUPS && this.selected.contains(tab.id())) {
         moving = this.orderedSelectedTabs();
         if (moving.isEmpty()) {
            moving = List.of(tab.id());
         }
      } else {
         moving = List.of(tab.id());
      }
      this.drag = new Drag(true, group.id(), tab, List.copyOf(moving));
      this.drop = null;
      this.tabDrop = null;
   }

   private @Nullable GroupDrop groupDropAt(double mouseX, double mouseY, Drag active) {
      if (this.mode != Mode.ORDER || !this.inLeftPane(mouseX, mouseY) || this.viewHeight() <= 0) {
         return null;
      }
      int index = this.leftRowIndexAt(mouseY);
      String target;
      boolean after;
      int line;
      if (index < 0) {
         int rel = (int)(mouseY - this.paneTop) + this.leftScroll;
         if (rel < this.leftContentHeight()) {
            return null;
         }
         target = null;
         after = true;
         line = this.leftContentHeight();
      } else {
         ModCatalog.Group group = this.leftGroups.get(index);
         int sy = this.leftRowScreenY(index);
         after = mouseY >= sy + LEFT_ROW_H / 2.0;
         target = group.id();
         if (group.ungrouped()) {
            line = this.leftRowTop(index);
         } else {
            line = after ? this.leftRowTop(index) + LEFT_ROW_H : this.leftRowTop(index);
         }
      }
      ModGroupLayout.Layout next = ModGroupLayout.movedMany(this.model.layout(), List.of(active.groupId()), target, after);
      if (next.equals(this.model.layout())) {
         return null;
      }
      return new GroupDrop(target, after, this.clampLineLeft(line), next);
   }

   private @Nullable TabDrop tabDropOrder(double mouseX, double mouseY, Drag active) {
      if (this.mode != Mode.ORDER || !this.inRightPane(mouseX, mouseY)) {
         return null;
      }
      ModCatalog.Group group = this.activeGroup();
      String moved = active.tabs().isEmpty() ? null : active.tabs().get(0);
      if (group == null || moved == null) {
         return null;
      }
      List<String> ids = this.tabIds(group);
      int index = this.rightRowIndexAt(mouseY);
      if (index < 0) {
         int rel = (int)(mouseY - this.paneTop) + this.rightScroll;
         if (rel < this.rightContentHeight()) {
            return null;
         }
         List<String> desired = new ArrayList<>(ids);
         desired.remove(moved);
         desired.add(moved);
         if (desired.equals(ids)) {
            return null;
         }
         return new TabDrop(group.id(), null, true, false, this.clampLineRight(this.rightContentHeight()));
      }
      ModCatalog.Tab target = this.rightTabs.get(index);
      if (target.id() == null || target.id().equals(moved)) {
         return null;
      }
      int sy = this.rightRowScreenY(index);
      boolean after = mouseY >= sy + RIGHT_ROW_H / 2.0;
      List<String> desired = new ArrayList<>(ids);
      desired.remove(moved);
      int targetIndex = desired.indexOf(target.id());
      if (targetIndex < 0) {
         return null;
      }
      desired.add(targetIndex + (after ? 1 : 0), moved);
      if (desired.equals(ids)) {
         return null;
      }
      int line = after ? this.rightRowTop(index) + RIGHT_ROW_H : this.rightRowTop(index);
      return new TabDrop(group.id(), target.id(), after, false, this.clampLineRight(line));
   }

   private @Nullable TabDrop tabDropGroups(double mouseX, double mouseY, Drag active) {
      if (this.mode != Mode.GROUPS) {
         return null;
      }
      if (this.newRect().hit(mouseX, mouseY)) {
         return new TabDrop(null, null, false, true, -1);
      }
      if (!this.inLeftPane(mouseX, mouseY)) {
         return null;
      }
      int index = this.leftRowIndexAt(mouseY);
      if (index < 0) {
         return null;
      }
      ModCatalog.Group target = this.leftGroups.get(index);
      if (target.ungrouped() || target.id().equals(this.activeGroup)) {
         return null;
      }
      List<String> existing = this.tabIds(target);
      List<String> desired = new ArrayList<>(existing);
      desired.removeAll(active.tabs());
      desired.addAll(active.tabs());
      if (desired.equals(existing)) {
         return null;
      }
      return new TabDrop(target.id(), null, true, false, -1);
   }

   private void updateDrop(double mouseX, double mouseY) {
      if (this.drag == null) {
         this.drop = null;
         this.tabDrop = null;
         return;
      }
      if (!this.drag.tabDrag()) {
         this.drop = this.groupDropAt(mouseX, mouseY, this.drag);
         this.tabDrop = null;
      } else if (this.mode == Mode.ORDER) {
         this.tabDrop = this.tabDropOrder(mouseX, mouseY, this.drag);
         this.drop = null;
      } else {
         this.tabDrop = this.tabDropGroups(mouseX, mouseY, this.drag);
         this.drop = null;
      }
   }

   /** Opens the editor for a new group; the group only enters the draft when Done is clicked. */
   private void createGroup(@Nullable List<String> tabs) {
      this.query = "";
      this.drag = null;
      this.drop = null;
      this.tabDrop = null;
      this.ime.blur();
      Popups.open(new ModGroupEditorPanel(this.draft, this.host, tabs == null ? List.of() : tabs, this::afterGroupChange));
   }

   private void moveSelectedTo(String targetGroupId) {
      ModCatalog.Group target = this.findGroup(targetGroupId);
      if (target == null) {
         return;
      }
      List<String> moving = this.orderedSelectedTabs();
      if (moving.isEmpty()) {
         return;
      }
      List<String> existing = this.tabIds(target);
      if (this.draft.moveTabs(moving, targetGroupId, null, true, existing)) {
         this.selected.clear();
         UiSounds.tick();
         this.refreshModel();
      }
   }

   /** Opens the explicit "move to group" menu for the checked tabs; it also offers a new group. */
   private void openMoveMenu(int atX, int atY) {
      List<String> moving = this.orderedSelectedTabs();
      if (moving.isEmpty()) {
         return;
      }
      List<MenuPopup.Item> items = new ArrayList<>();
      for (ModCatalog.Group group : this.model.groups()) {
         if (group.ungrouped() || group.id().equals(this.activeGroup)) {
            continue;
         }
         items.add(MenuPopup.Item.of(group.label(), Icon.GROUP, () -> this.moveSelectedTo(group.id())));
      }
      if (!items.isEmpty()) {
         items.add(MenuPopup.Item.sep());
      }
      items.add(MenuPopup.Item.of(Component.translatable("creativeinv.modmanage.new_group"), Icon.PLUS,
            () -> this.createGroup(this.orderedSelectedTabs())));
      this.ime.blur();
      Popups.open(new MenuPopup(atX, atY, items, 110));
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

   private void drawModeButton(
         GuiGraphics g, Font font, Rect rect, Component label, boolean active, boolean hovered, Palette p, Theme t) {
      int fill = active ? p.surfaceActive() : hovered ? p.surfaceHover() : p.surface();
      if (t.isVanilla()) {
         g.fill(rect.x(), rect.y(), rect.x() + rect.w(), rect.y() + rect.h(), fill);
         UiDraw.outline(g, rect.x(), rect.y(), rect.w(), rect.h(), active ? p.accent() : p.borderStrong(), 0);
      } else {
         UiDraw.pixelRound(g, rect.x(), rect.y(), rect.w(), rect.h(), fill, Math.max(0, t.radius()));
         UiDraw.outline(g, rect.x(), rect.y(), rect.w(), rect.h(), active ? p.accent() : p.border(),
               Math.max(0, t.radius()));
      }
      FormattedCharSequence shown = UiDraw.truncate(label, Math.max(4, rect.w() - 6));
      int color = active || hovered ? p.text() : p.textMuted();
      g.drawString(font, shown, rect.x() + (rect.w() - font.width(shown)) / 2, UiDraw.textY(rect.y(), rect.h()),
            color, t.textShadow());
   }

   private void drawRowPlate(GuiGraphics g, Theme t, Palette p, int px, int py, int pw, int ph, int fill) {
      if (t.isVanilla()) {
         g.fill(px, py, px + pw, py + ph, fill);
      } else {
         UiDraw.pixelRound(g, px, py, pw, ph, fill, Math.max(0, t.radius()));
      }
   }

   private void drawLeftRow(
         GuiGraphics g,
         Font font,
         Palette p,
         Theme t,
         ModCatalog.Group group,
         int index,
         int sy,
         int hovered,
         double mouseX,
         double mouseY) {
      boolean shadow = t.textShadow();
      boolean hover = index == hovered;
      boolean active = group.id().equals(this.activeGroup);
      boolean source = this.drag != null && !this.drag.tabDrag() && group.id().equals(this.drag.groupId());
      boolean dropTarget = this.tabDrop != null && !this.tabDrop.newGroup()
            && group.id().equals(this.tabDrop.targetGroup());
      int rx = this.leftX + 4;
      int ry = sy + 1;
      int rw = this.leftW - 12;
      int rh = LEFT_ROW_H - 2;
      if (hover || active || source || dropTarget) {
         int fill = source ? DragFeedback.sourceFill(p) : (active || dropTarget) ? p.surfaceActive() : p.surfaceHover();
         this.drawRowPlate(g, t, p, rx, ry, rw, rh, fill);
      }
      if (source) {
         DragFeedback.drawSource(g, t, p, rx, ry, rw, rh);
      }
      if (dropTarget) {
         UiDraw.outline(g, rx, ry, rw, rh, p.accent(), t.isVanilla() ? 0 : Math.max(0, t.radius()));
      }
      if (active) {
         UiDraw.rect(g, rx, ry + 2, 2, rh - 4, p.accent());
      }
      int labelX = this.leftX + 8;
      int labelColor = source ? p.accentInk() : hover || active ? p.text() : p.textMuted();
      if (this.mode == Mode.GROUPS) {
         Rect edit = this.leftEditRect(sy, LEFT_ROW_H);
         String count = String.valueOf(group.tabs().size());
         int countW = font.width(count);
         int countX = edit.x() - 4 - countW;
         int room = Math.max(8, countX - labelX - 4);
         g.drawString(font, GroupHeaderStyle.fit(group.label(), room), labelX, UiDraw.textY(sy, LEFT_ROW_H),
               labelColor, shadow);
         if (countX > labelX + 8) {
            g.drawString(font, count, countX, UiDraw.textY(sy, LEFT_ROW_H), p.textDim(), shadow);
         }
         Icons.draw(g, Icon.EDIT, edit.x() + 2, edit.y() + 2, 8,
               edit.hit(mouseX, mouseY) || hover ? p.text() : p.textDim());
         return;
      }
      Rect handle = this.leftHandleRect(sy, LEFT_ROW_H);
      boolean draggable = !group.ungrouped();
      int labelRight = draggable ? this.leftUpRect(sy, LEFT_ROW_H).x() : handle.x();
      g.drawString(font, GroupHeaderStyle.fit(group.label(), Math.max(8, labelRight - labelX - 4)), labelX,
            UiDraw.textY(sy, LEFT_ROW_H), labelColor, shadow);
      if (draggable) {
         Rect up = this.leftUpRect(sy, LEFT_ROW_H);
         Rect down = this.leftDownRect(sy, LEFT_ROW_H);
         boolean upEnabled = this.canMoveGroup(group.id(), -1);
         boolean downEnabled = this.canMoveGroup(group.id(), 1);
         Icons.draw(g, Icon.ARROW_UP, up.x() + 2, up.y() + 2, 8,
               !upEnabled ? p.textDim() : up.hit(mouseX, mouseY) ? p.text() : p.textMuted());
         Icons.draw(g, Icon.ARROW_DOWN, down.x() + 2, down.y() + 2, 8,
               !downEnabled ? p.textDim() : down.hit(mouseX, mouseY) ? p.text() : p.textMuted());
         Icons.draw(g, Icon.DRAG, handle.x() + 2, handle.y() + 2, 8,
               source ? p.accentInk() : handle.hit(mouseX, mouseY) || hover ? p.text() : p.textDim());
      }
   }

   private void drawRightRow(
         GuiGraphics g,
         Font font,
         Palette p,
         Theme t,
         ModCatalog.Group group,
         ModCatalog.Tab tab,
         int index,
         int sy,
         int hovered,
         double mouseX,
         double mouseY) {
      boolean shadow = t.textShadow();
      boolean hover = index == hovered;
      boolean source = this.drag != null && this.drag.tabDrag() && tab.id() != null
            && this.drag.tabs().contains(tab.id());
      boolean checked = this.mode == Mode.GROUPS && tab.id() != null && this.selected.contains(tab.id());
      int rx = this.rightX + 4;
      int ry = sy + 1;
      int rw = this.rightW - 12;
      int rh = RIGHT_ROW_H - 2;
      if (hover || source || checked) {
         int fill = source ? DragFeedback.sourceFill(p) : checked ? p.surfaceActive() : p.surfaceHover();
         this.drawRowPlate(g, t, p, rx, ry, rw, rh, fill);
      }
      if (source) {
         DragFeedback.drawSource(g, t, p, rx, ry, rw, rh);
      }
      Rect handle = this.rightHandleRect(sy, RIGHT_ROW_H);
      boolean removable = tab.id() != null && (group.custom() || ModTabOrigin.movedIn(group, tab));
      int iconX;
      int labelRight;
      if (this.mode == Mode.GROUPS) {
         if (tab.movable() && tab.id() != null) {
            this.drawCheckbox(g, this.rightCheckboxRect(sy, RIGHT_ROW_H), checked, p, t);
         }
         iconX = this.rightX + (tab.movable() && tab.id() != null ? 24 : 10);
         labelRight = removable ? this.rightRemoveRect(sy, RIGHT_ROW_H).x() : handle.x();
      } else {
         iconX = this.rightX + 8;
         labelRight = tab.movable() && tab.id() != null ? this.rightUpRect(sy, RIGHT_ROW_H).x() : handle.x();
      }
      g.renderItem(tab.tab().getIconItem(), iconX, sy + (RIGHT_ROW_H - 16) / 2);
      int labelX = iconX + 20;
      if (ModTabOrigin.movedIn(group, tab)) {
         Icons.draw(g, Icon.REPLY, labelX, UiDraw.textY(sy, RIGHT_ROW_H) + 1, 8, p.textDim());
         labelX += 11;
      }
      g.drawString(font, UiDraw.truncate(tab.label(), Math.max(8, labelRight - labelX - 4)), labelX,
            UiDraw.textY(sy, RIGHT_ROW_H), source ? p.accentInk() : hover || checked ? p.text() : p.textMuted(),
            shadow);
      if (this.mode == Mode.GROUPS) {
         if (removable) {
            Rect remove = this.rightRemoveRect(sy, RIGHT_ROW_H);
            Icons.draw(g, Icon.MINUS, remove.x() + 2, remove.y() + 2, 8,
                  remove.hit(mouseX, mouseY) ? p.text() : p.textDim());
         }
         if (tab.movable()) {
            Icons.draw(g, Icon.DRAG, handle.x() + 2, handle.y() + 2, 8,
                  source ? p.accentInk() : handle.hit(mouseX, mouseY) ? p.text() : p.textDim());
         }
         return;
      }
      if (tab.movable() && tab.id() != null) {
         Rect up = this.rightUpRect(sy, RIGHT_ROW_H);
         Rect down = this.rightDownRect(sy, RIGHT_ROW_H);
         boolean upEnabled = this.canMoveTab(group, tab, -1);
         boolean downEnabled = this.canMoveTab(group, tab, 1);
         Icons.draw(g, Icon.ARROW_UP, up.x() + 2, up.y() + 2, 8,
               !upEnabled ? p.textDim() : up.hit(mouseX, mouseY) ? p.text() : p.textMuted());
         Icons.draw(g, Icon.ARROW_DOWN, down.x() + 2, down.y() + 2, 8,
               !downEnabled ? p.textDim() : down.hit(mouseX, mouseY) ? p.text() : p.textMuted());
         Icons.draw(g, Icon.DRAG, handle.x() + 2, handle.y() + 2, 8,
               source ? p.accentInk() : handle.hit(mouseX, mouseY) ? p.text() : p.textDim());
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

   private Component groupDisplayName(ModCatalog.Model current, @Nullable String groupId) {
      if (groupId == null) {
         return Component.empty();
      }
      ModCatalog.Group origin = current.group(groupId);
      return origin != null ? origin.label() : Component.literal(groupId);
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
      Rect groupsMode = this.modeGroupsRect();
      Rect orderMode = this.modeOrderRect();
      g.drawString(font, UiDraw.truncate(this.title, Math.max(10, groupsMode.x() - (this.x + 10) - 6)),
            this.x + 10, this.y + 8, p.text(), shadow);
      this.drawModeButton(g, font, groupsMode, Component.translatable("creativeinv.modmanage.mode.groups"),
            this.mode == Mode.GROUPS, groupsMode.hit(mouseX, mouseY), p, t);
      this.drawModeButton(g, font, orderMode, Component.translatable("creativeinv.modmanage.mode.order"),
            this.mode == Mode.ORDER, orderMode.hit(mouseX, mouseY), p, t);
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

      if (this.mode == Mode.GROUPS) {
         Rect add = this.newRect();
         boolean newGroupDrop = this.tabDrop != null && this.tabDrop.newGroup();
         this.drawButton(g, font, add, Component.translatable("creativeinv.modmanage.new_group"),
               add.hit(mouseX, mouseY) || newGroupDrop, true, p, t);
         if (newGroupDrop) {
            UiDraw.outline(g, add.x(), add.y(), add.w(), add.h(), p.accent(),
                  t.isVanilla() ? 0 : Math.max(0, t.radius()));
         }
         Rect move = this.moveToRect();
         this.drawButton(g, font, move, Component.translatable("creativeinv.modmanage.move_to"),
               move.hit(mouseX, mouseY), !this.selected.isEmpty(), p, t);
         Rect all = this.selectAllRect();
         this.drawButton(g, font, all, Component.translatable("creativeinv.modmanage.select_all"),
               all.hit(mouseX, mouseY), this.canSelectAll(), p, t);
         Rect clear = this.clearRect();
         this.drawButton(g, font, clear, Component.translatable("creativeinv.modmanage.clear"),
               clear.hit(mouseX, mouseY), !this.selected.isEmpty(), p, t);
      } else {
         boolean ctrl = Screen.hasControlDown();
         Rect resetTabs = this.resetTabsRect();
         this.drawButton(g, font, resetTabs, Component.translatable("creativeinv.modmanage.reset_tabs"),
               resetTabs.hit(mouseX, mouseY),
               ctrl ? this.draft.canResetAllTabs(registryIds(this.host)) : this.canResetActiveGroupTabs(), p, t);
         Rect resetGroups = this.resetGroupsRect();
         this.drawButton(g, font, resetGroups, Component.translatable("creativeinv.modmanage.reset_groups"),
               resetGroups.hit(mouseX, mouseY), this.canResetGroups, p, t);
      }

      Component leftHeader = Component.translatable(this.mode == Mode.GROUPS
            ? "creativeinv.modmanage.col.groups" : "creativeinv.modmanage.col.order");
      g.drawString(font, UiDraw.truncate(leftHeader, Math.max(8, this.leftW - 8)), this.leftX + 4,
            this.listTop + 2, p.textDim(), shadow);
      ModCatalog.Group active = this.activeGroup();
      if (active != null) {
         g.drawString(font, GroupHeaderStyle.fit(active.label(), Math.max(8, this.rightW - 8)), this.rightX + 4,
               this.listTop + 2, p.textMuted(), shadow);
      }
      UiDraw.hline(g, this.leftX, this.paneTop - 2, this.leftW, p.border());
      UiDraw.hline(g, this.rightX, this.paneTop - 2, this.rightW, p.border());
      UiDraw.rect(g, this.dividerX + 4, this.paneTop - 2, 1, Math.max(0, this.listBottom - this.paneTop + 2),
            p.border());

      int viewH = this.viewHeight();
      boolean inLeft = this.inLeftPane(mouseX, mouseY);
      boolean inRight = this.inRightPane(mouseX, mouseY);
      int hoveredLeft = inLeft ? this.leftRowIndexAt(mouseY) : -1;
      int hoveredRight = inRight ? this.rightRowIndexAt(mouseY) : -1;
      if (viewH > 0) {
         UiDraw.scissor(g, this.leftX, this.paneTop, this.leftW, viewH);
         int top = 0;
         for (int i = 0; i < this.leftGroups.size(); i++) {
            int sy = this.paneTop - this.leftScroll + top;
            if (sy + LEFT_ROW_H > this.paneTop && sy < this.listBottom) {
               this.drawLeftRow(g, font, p, t, this.leftGroups.get(i), i, sy, hoveredLeft, mouseX, mouseY);
            }
            top += LEFT_ROW_H;
         }
         if (this.leftGroups.isEmpty()) {
            g.drawString(font, UiDraw.truncate(Component.translatable("creativeinv.modmanage.empty"),
                        Math.max(8, this.leftW - 8)), this.leftX + 4, this.paneTop + 6, p.textMuted(), shadow);
         }
         if (this.mode == Mode.ORDER && this.drop != null) {
            DragFeedback.drawInsertionLine(g, this.leftX + 2, this.lineLeft(this.drop.lineY()),
                  this.leftW - 6, p);
         }
         UiDraw.unscissor(g);
         if (this.maxLeftScroll() > 0) {
            ScrollbarGeometry.Thumb thumb = this.thumbFor(this.leftScroll, this.leftContentHeight());
            ScrollbarPainter.draw(g, t, p, this.scrollCenterLeft(), thumb.y(), thumb.size(),
                  this.scrollDragging == SCROLL_LEFT || this.leftScrollbarAt(mouseX, mouseY),
                  this.scrollDragging == SCROLL_LEFT);
         }
         UiDraw.scissor(g, this.rightX, this.paneTop, this.rightW, viewH);
         active = this.activeGroup();
         top = 0;
         for (int i = 0; i < this.rightTabs.size(); i++) {
            int sy = this.paneTop - this.rightScroll + top;
            if (sy + RIGHT_ROW_H > this.paneTop && sy < this.listBottom && active != null) {
               this.drawRightRow(g, font, p, t, active, this.rightTabs.get(i), i, sy, hoveredRight, mouseX,
                     mouseY);
            }
            top += RIGHT_ROW_H;
         }
         if (this.rightTabs.isEmpty()) {
            g.drawString(font, UiDraw.truncate(Component.translatable("creativeinv.modmanage.empty"),
                        Math.max(8, this.rightW - 8)), this.rightX + 4, this.paneTop + 6, p.textMuted(), shadow);
         }
         if (this.mode == Mode.ORDER && this.tabDrop != null && !this.tabDrop.newGroup()
               && this.tabDrop.lineY() >= 0) {
            DragFeedback.drawInsertionLine(g, this.rightX + 2, this.lineRight(this.tabDrop.lineY()),
                  this.rightW - 6, p);
         }
         UiDraw.unscissor(g);
         if (this.maxRightScroll() > 0) {
            ScrollbarGeometry.Thumb thumb = this.thumbFor(this.rightScroll, this.rightContentHeight());
            ScrollbarPainter.draw(g, t, p, this.scrollCenterRight(), thumb.y(), thumb.size(),
                  this.scrollDragging == SCROLL_RIGHT || this.rightScrollbarAt(mouseX, mouseY),
                  this.scrollDragging == SCROLL_RIGHT);
         }
      }

      UiDraw.hline(g, this.x + 8, this.footerY - 1, this.w - 16, p.border());
      Rect apply = this.applyRect();
      this.drawButton(g, font, apply, Component.translatable("creativeinv.modmanage.apply"),
            apply.hit(mouseX, mouseY), this.draft.dirty(), p, t);
      Rect cancel = this.cancelRect();
      this.drawButton(g, font, cancel, Component.translatable("creativeinv.modmanage.cancel"),
            cancel.hit(mouseX, mouseY), true, p, t);
      Rect undo = this.undoRect();
      this.drawButton(g, font, undo, Component.translatable("creativeinv.modmanage.undo"),
            undo.hit(mouseX, mouseY), this.draft.canUndo(), p, t);
      Component hint;
      if (this.confirmDiscard) {
         hint = Component.translatable("creativeinv.modmanage.discard_confirm");
      } else if (this.draft.dirty()) {
         hint = Component.translatable("creativeinv.modmanage.dirty_count", this.dirtyCount);
      } else if (this.mode == Mode.GROUPS && !this.selected.isEmpty()) {
         hint = Component.translatable("creativeinv.modmanage.selected", this.selected.size());
      } else if (this.mode == Mode.ORDER) {
         hint = Component.translatable("creativeinv.modmanage.hint.order");
      } else {
         hint = Component.translatable("creativeinv.modmanage.hint");
      }
      int hintRoom = undo.x() - (this.x + 10) - 6;
      if (hintRoom > 10) {
         int hintColor = this.draft.dirty() || this.confirmDiscard ? p.accent() : p.textDim();
         g.drawString(font, UiDraw.truncate(hint, hintRoom), this.x + 10,
               UiDraw.textY(undo.y(), undo.h()), hintColor, shadow);
         boolean overHint = mouseX >= this.x + 10 && mouseX < undo.x() - 6
               && mouseY >= undo.y() - 2 && mouseY < undo.y() + undo.h() + 2;
         if (overHint && font.width(hint) > hintRoom) {
            g.renderTooltip(font, hint, (int)mouseX, (int)mouseY);
         }
      }
      this.drawDragGhost(g, font, t, p, mouseX, mouseY);
      if (inRight) {
         int index = this.rightRowIndexAt(mouseY);
         ModCatalog.Group hoveredGroup = this.activeGroup();
         if (hoveredGroup != null && index >= 0 && index < this.rightTabs.size()) {
            ModCatalog.Tab tab = this.rightTabs.get(index);
            int sy = this.rightRowScreenY(index);
            boolean removable = tab.id() != null
                  && (hoveredGroup.custom() || ModTabOrigin.movedIn(hoveredGroup, tab));
            if (this.mode == Mode.GROUPS && removable
                  && this.rightRemoveRect(sy, RIGHT_ROW_H).hit(mouseX, mouseY)) {
               g.renderTooltip(font, Component.translatable("creativeinv.modmanage.remove_from_group"),
                     (int)mouseX, (int)mouseY);
            } else if (ModTabOrigin.movedIn(hoveredGroup, tab)) {
               Component origin = this.groupDisplayName(this.model, tab.homeGroup());
               g.renderTooltip(font, Component.translatable("creativeinv.modmanage.moved_from", origin),
                     (int)mouseX, (int)mouseY);
            }
         }
      }
      if (this.mode == Mode.ORDER) {
         if (this.resetTabsRect().hit(mouseX, mouseY)) {
            List<Component> lines = new ArrayList<>();
            if (Screen.hasControlDown()) {
               lines.add(Component.translatable("creativeinv.modmanage.reset_tabs.tip_all"));
            } else {
               lines.add(Component.translatable("creativeinv.modmanage.reset_tabs.tip"));
               lines.add(Component.translatable("creativeinv.modmanage.reset_tabs.tip_ctrl"));
            }
            List<FormattedCharSequence> ordered = new ArrayList<>();
            for (Component line : lines) {
               ordered.add(line.getVisualOrderText());
            }
            g.renderTooltip(font, ordered, (int)mouseX, (int)mouseY);
         } else if (this.resetGroupsRect().hit(mouseX, mouseY)) {
            g.renderTooltip(font, Component.translatable("creativeinv.modmanage.reset_groups.tip"),
                  (int)mouseX, (int)mouseY);
         }
      }
   }

   @Override
   public boolean mouseClicked(double mouseX, double mouseY, int button) {
      if (button != 0) {
         return true;
      }
      if (this.closeRect().hit(mouseX, mouseY)) {
         this.requestClose();
         return true;
      }
      this.confirmDiscard = false;
      if (this.modeGroupsRect().hit(mouseX, mouseY)) {
         if (this.mode != Mode.GROUPS) {
            UiSounds.click();
            this.setMode(Mode.GROUPS);
         }
         return true;
      }
      if (this.modeOrderRect().hit(mouseX, mouseY)) {
         if (this.mode != Mode.ORDER) {
            UiSounds.click();
            this.setMode(Mode.ORDER);
         }
         return true;
      }
      if (this.applyRect().hit(mouseX, mouseY)) {
         if (this.draft.dirty()) {
            UiSounds.click();
            this.applyDraft();
         }
         return true;
      }
      if (this.cancelRect().hit(mouseX, mouseY)) {
         UiSounds.click();
         Popups.close(this);
         return true;
      }
      if (this.mode == Mode.ORDER) {
         if (this.resetTabsRect().hit(mouseX, mouseY)) {
            boolean ctrl = Screen.hasControlDown();
            boolean enabled = ctrl
                  ? this.draft.canResetAllTabs(registryIds(this.host))
                  : this.canResetActiveGroupTabs();
            if (enabled) {
               boolean changed = ctrl
                     ? this.draft.resetAllTabs(registryIds(this.host))
                     : this.resetActiveGroupTabs();
               if (changed) {
                  UiSounds.click();
                  this.refreshModel();
               }
            }
            return true;
         }
         if (this.resetGroupsRect().hit(mouseX, mouseY)) {
            if (this.canResetGroups && this.draft.resetModOrder()) {
               UiSounds.click();
               this.refreshModel();
            }
            return true;
         }
      }
      if (this.undoRect().hit(mouseX, mouseY)) {
         if (this.draft.canUndo() && this.draft.undo()) {
            UiSounds.tick();
            this.refreshModel();
         }
         return true;
      }
      if (this.leftScrollbarAt(mouseX, mouseY)) {
         this.beginScrollDrag(SCROLL_LEFT, mouseY);
         return true;
      }
      if (this.rightScrollbarAt(mouseX, mouseY)) {
         this.beginScrollDrag(SCROLL_RIGHT, mouseY);
         return true;
      }
      if (this.mode == Mode.GROUPS) {
         if (this.newRect().hit(mouseX, mouseY)) {
            UiSounds.click();
            this.createGroup(List.of());
            return true;
         }
         if (this.moveToRect().hit(mouseX, mouseY)) {
            if (!this.orderedSelectedTabs().isEmpty()) {
               UiSounds.click();
               this.openMoveMenu(this.moveToRect().x(), this.moveToRect().y() + 17);
            }
            return true;
         }
         if (this.selectAllRect().hit(mouseX, mouseY)) {
            if (this.canSelectAll()) {
               boolean changed = false;
               for (ModCatalog.Tab tab : this.rightTabs) {
                  if (tab.movable() && tab.id() != null && this.selected.add(tab.id())) {
                     changed = true;
                  }
               }
               if (changed) {
                  UiSounds.click();
               }
            }
            return true;
         }
         if (this.clearRect().hit(mouseX, mouseY)) {
            if (!this.selected.isEmpty()) {
               UiSounds.click();
               this.selected.clear();
            }
            return true;
         }
      }
      if (this.inLeftPane(mouseX, mouseY)) {
         int index = this.leftRowIndexAt(mouseY);
         if (index >= 0 && index < this.leftGroups.size()) {
            this.clickLeftRow(index, mouseX, mouseY);
         }
         return true;
      }
      if (this.inRightPane(mouseX, mouseY)) {
         int index = this.rightRowIndexAt(mouseY);
         if (index >= 0 && index < this.rightTabs.size()) {
            this.clickRightRow(index, mouseX, mouseY);
         }
         return true;
      }
      return true;
   }

   private void clickLeftRow(int index, double mouseX, double mouseY) {
      ModCatalog.Group group = this.leftGroups.get(index);
      int sy = this.leftRowScreenY(index);
      if (this.mode == Mode.GROUPS) {
         if (this.leftEditRect(sy, LEFT_ROW_H).hit(mouseX, mouseY)) {
            UiSounds.click();
            this.ime.blur();
            Popups.open(new ModGroupEditorPanel(this.draft, this.host, group.id(), this::afterGroupChange));
            return;
         }
         this.selectGroup(group.id());
         return;
      }
      if (!group.ungrouped()) {
         if (this.leftUpRect(sy, LEFT_ROW_H).hit(mouseX, mouseY)) {
            if (this.canMoveGroup(group.id(), -1)) {
               UiSounds.tick();
               this.moveGroup(group.id(), -1);
            }
            return;
         }
         if (this.leftDownRect(sy, LEFT_ROW_H).hit(mouseX, mouseY)) {
            if (this.canMoveGroup(group.id(), 1)) {
               UiSounds.tick();
               this.moveGroup(group.id(), 1);
            }
            return;
         }
         if (this.leftHandleRect(sy, LEFT_ROW_H).hit(mouseX, mouseY)) {
            this.beginGroupDrag(group);
            return;
         }
      }
      this.selectGroup(group.id());
   }

   private void clickRightRow(int index, double mouseX, double mouseY) {
      ModCatalog.Tab tab = this.rightTabs.get(index);
      ModCatalog.Group group = this.activeGroup();
      if (group == null) {
         return;
      }
      int sy = this.rightRowScreenY(index);
      if (this.mode == Mode.GROUPS) {
         if (tab.movable() && tab.id() != null && this.rightCheckboxRect(sy, RIGHT_ROW_H).hit(mouseX, mouseY)) {
            if (!this.selected.remove(tab.id())) {
               this.selected.add(tab.id());
            }
            UiSounds.click();
            return;
         }
         boolean removable = tab.id() != null && (group.custom() || ModTabOrigin.movedIn(group, tab));
         if (removable && this.rightRemoveRect(sy, RIGHT_ROW_H).hit(mouseX, mouseY)) {
            if (this.draft.removeTab(group.id(), tab.id())) {
               this.selected.remove(tab.id());
               UiSounds.click();
               this.refreshModel();
            }
            return;
         }
         if (tab.movable() && tab.id() != null && this.rightHandleRect(sy, RIGHT_ROW_H).hit(mouseX, mouseY)) {
            this.beginTabDrag(group, tab);
            return;
         }
         if (tab.movable() && tab.id() != null) {
            if (!this.selected.remove(tab.id())) {
               this.selected.add(tab.id());
            }
            UiSounds.click();
         }
         return;
      }
      if (tab.movable() && tab.id() != null) {
         if (this.rightUpRect(sy, RIGHT_ROW_H).hit(mouseX, mouseY)) {
            if (this.canMoveTab(group, tab, -1)) {
               UiSounds.tick();
               this.moveTab(group, tab, -1);
            }
            return;
         }
         if (this.rightDownRect(sy, RIGHT_ROW_H).hit(mouseX, mouseY)) {
            if (this.canMoveTab(group, tab, 1)) {
               UiSounds.tick();
               this.moveTab(group, tab, 1);
            }
            return;
         }
         if (this.rightHandleRect(sy, RIGHT_ROW_H).hit(mouseX, mouseY)) {
            this.beginTabDrag(group, tab);
         }
      }
   }

   @Override
   public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY) {
      if (button != 0) {
         return true;
      }
      if (this.scrollDragging != SCROLL_NONE) {
         this.updateScrollDrag(mouseY);
         return true;
      }
      if (this.drag == null) {
         return true;
      }
      int pane = SCROLL_NONE;
      if (mouseX >= this.leftX && mouseX < this.leftX + this.leftW) {
         pane = SCROLL_LEFT;
      } else if (mouseX >= this.rightX && mouseX < this.rightX + this.rightW) {
         pane = SCROLL_RIGHT;
      }
      if (pane != SCROLL_NONE) {
         int delta = 0;
         if (mouseY < this.paneTop + 10) {
            delta = -8;
         } else if (mouseY > this.listBottom - 10) {
            delta = 8;
         }
         if (delta != 0) {
            if (pane == SCROLL_LEFT) {
               this.leftScroll = Math.max(0, Math.min(this.maxLeftScroll(), this.leftScroll + delta));
            } else {
               this.rightScroll = Math.max(0, Math.min(this.maxRightScroll(), this.rightScroll + delta));
            }
         }
      }
      this.updateDrop(mouseX, mouseY);
      return true;
   }

   @Override
   public boolean mouseReleased(double mouseX, double mouseY, int button) {
      if (button == 0 && this.scrollDragging != SCROLL_NONE) {
         this.scrollDragging = SCROLL_NONE;
         this.scrollGrab = 0;
         return true;
      }
      if (button != 0 || this.drag == null) {
         return false;
      }
      this.updateDrop(mouseX, mouseY);
      Drag active = this.drag;
      GroupDrop groupDropNow = this.drop;
      TabDrop tabDropNow = this.tabDrop;
      this.drag = null;
      this.drop = null;
      this.tabDrop = null;
      if (!active.tabDrag()) {
         if (groupDropNow != null) {
            this.draft.setModOrder(groupDropNow.next().order());
            this.refreshModel();
            UiSounds.tick();
         }
         return true;
      }
      if (tabDropNow == null) {
         return true;
      }
      if (tabDropNow.newGroup()) {
         this.createGroup(active.tabs());
         UiSounds.tick();
         return true;
      }
      ModCatalog.Group target = this.findGroup(tabDropNow.targetGroup());
      if (target == null) {
         return true;
      }
      List<String> existing = this.tabIds(target);
      if (this.draft.moveTabs(active.tabs(), target.id(), tabDropNow.targetTab(), tabDropNow.after(), existing)) {
         if (this.mode == Mode.GROUPS) {
            this.selected.clear();
         }
         this.refreshModel();
         UiSounds.tick();
      }
      return true;
   }

   @Override
   public boolean mouseScrolled(double mouseX, double mouseY, double scrollY) {
      int delta = (int)(scrollY * 30.0);
      if (this.inLeftPane(mouseX, mouseY)) {
         this.leftScroll = Math.max(0, Math.min(this.maxLeftScroll(), this.leftScroll - delta));
      } else {
         this.rightScroll = Math.max(0, Math.min(this.maxRightScroll(), this.rightScroll - delta));
      }
      return true;
   }

   @Override
   public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
      if (keyCode == 256) {
         if (this.drag != null) {
            this.drag = null;
            this.drop = null;
            this.tabDrop = null;
            return true;
         }
         this.requestClose();
         return true;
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
         this.rightScroll = Math.max(0, Math.min(this.maxRightScroll(), this.rightScroll + delta));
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
      this.leftScroll = 0;
      this.rightScroll = 0;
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
   }

   /** Closes the panel; with unsaved draft changes the first close request only asks to confirm. */
   private void requestClose() {
      if (this.draft.dirty() && !this.confirmDiscard) {
         this.confirmDiscard = true;
         UiSounds.tick();
         return;
      }
      Popups.close(this);
   }

   /** Writes the draft to the live configuration in one step and rebases the draft on it. */
   private void applyDraft() {
      if (!this.draft.dirty()) {
         return;
      }
      boolean changed = this.draft.commitAll();
      CreativeGroupsConfig.flush();
      CreativeConfig.flush();
      this.draft = ModGroupDraft.capture();
      if (changed) {
         this.host.applied();
      }
      this.refreshModel();
   }

   private void setMode(Mode next) {
      if (this.mode == next) {
         return;
      }
      this.mode = next;
      this.drag = null;
      this.drop = null;
      this.tabDrop = null;
      this.scrollDragging = SCROLL_NONE;
      this.confirmDiscard = false;
      if (next == Mode.ORDER) {
         this.selected.clear();
      }
      this.rebuild();
   }
}
