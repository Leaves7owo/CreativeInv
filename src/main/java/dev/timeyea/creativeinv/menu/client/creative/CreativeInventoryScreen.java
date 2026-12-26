package dev.timeyea.creativeinv.menu.client.creative;

import dev.timeyea.creativeinv.core.gfx.Anim;
import dev.timeyea.creativeinv.core.gfx.Ease;
import dev.timeyea.creativeinv.core.gfx.Icon;
import dev.timeyea.creativeinv.core.gfx.Icons;
import dev.timeyea.creativeinv.core.gfx.ItemBatch;
import dev.timeyea.creativeinv.core.gfx.UiDraw;
import dev.timeyea.creativeinv.core.CreativeAccess;
import dev.timeyea.creativeinv.core.ModContext;
import dev.timeyea.creativeinv.compat.ForgeCompat;
import dev.timeyea.creativeinv.core.screen.reskin.ReskinDraw;
import dev.timeyea.creativeinv.core.theme.Colors;
import dev.timeyea.creativeinv.core.theme.GridStyle;
import dev.timeyea.creativeinv.core.theme.Palette;
import dev.timeyea.creativeinv.core.theme.SlotStyle;
import dev.timeyea.creativeinv.core.theme.Theme;
import dev.timeyea.creativeinv.core.widget.ContextMenu;
import dev.timeyea.creativeinv.core.widget.UiSounds;
import dev.timeyea.creativeinv.core.widget.popup.Popups;
import dev.timeyea.creativeinv.core.widget.popup.MenuPopup.Item;
import dev.timeyea.creativeinv.menu.client.creative.search.SearchEngine;
import dev.timeyea.creativeinv.menu.client.creative.search.SearchHistory;
import java.lang.ref.WeakReference;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import net.minecraft.SharedConstants;
import net.minecraft.Util;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen.ItemPickerMenu;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.searchtree.SearchTree;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.flag.FeatureFlagSet;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.CreativeModeTab.Type;
import net.minecraft.world.item.TooltipFlag;
import net.minecraftforge.client.CreativeModeTabSearchRegistry;
import net.minecraftforge.client.gui.CreativeTabsScreenPage;
import net.minecraftforge.common.CreativeModeTabRegistry;
import net.minecraftforge.fml.ModList;
import org.jetbrains.annotations.Nullable;

public final class CreativeInventoryScreen extends CreativeModeInventoryScreen {
   private static final int CELL = 18;
   private static final int MAX_COLS = 24;
   private static final int MAX_ROWS = 12;
   private static final int SIDE_X = 6;
   private static final int SIDE_MIN = 96;
   private static final int SIDE_MAX = 120;
   private static final int ROW_H = 20;
   private static final int CAPTION_H = 14;
   private static final int DRAG_SLOP = 4;
   private static final int DRAG_EDGE = 12;
   private static final int DRAG_TURN = 160;
   private static final int CHROME_W = 31;
   private static final int TOP = 7;
   private static final int HEAD_H = 16;
   private static final int GRID_Y = 29;
   private static final int BAND_H = 33;
   private static final int BAND_ROW = 15;
   private static final int BOTTOM = 7;
   private static final int CHROME_H = 69;
   private static final int PARK = -4000;
   @Nullable
   private static CreativeModeTab lastTab;
   private static final List<ItemStack> RECENT = new ArrayList<>();
   private static WeakReference<Object> recentWorld = new WeakReference<>(null);
   @Nullable
   private static Method pageOf;
   @Nullable
   private static Method pageNow;
   @Nullable
   private static Method pageNext;
   @Nullable
   private static Method pagePrevious;
   @Nullable
   private static Method pageShows;
   private static boolean pagesLooked;
   @Nullable
   private static Method sortedTabs;
   private static boolean sortedLooked;
   private int sideW;
   private int cols;
   private int rows;
   private int gridX;
   private int gridW;
   private int gridBottom;
   private int barX;
   private int fieldX;
   private int fieldW;
   private int hotbarX;
   private int hotbarY;
   private int midX;
   private int recentX;
   private int recentN;
   private int mainY;
   private int figX;
   private int figY;
   private int figW;
   private int figH;
   private int offX;
   private int offY;
   private int binX;
   private int binY;
   private final int[] armX = new int[4];
   private final int[] armY = new int[4];
   @Nullable
   private EditBox box;
   private boolean opened;
   private boolean armed;
   private boolean swallowChar;
   private boolean pressed;
   @Nullable
   private CreativeModeTab pressTab;
   private double pressY;
   private int pressInRow;
   @Nullable
   private CreativeModeTab dragTab;
   private List<CreativeModeTab> dragFrom = List.of();
   @Nullable
   private CreativeModeTab dragHome;
   @Nullable
   private CreativeModeTab dragBefore;
   @Nullable
   private List<String> dragOrder;
   private long dragTurnMs;
   private boolean menuPress;
   @Nullable
   private CreativeModeTab offered;
   private boolean taken;
   private final List<CreativeInventoryScreen.Entry> entries = new ArrayList<>();
   private final Map<String, Component> groupLabels = new HashMap<>();
   private List<CreativeModeTab> listed = List.of();
   private ModGroupLayout.Layout shownLayout = ModGroupLayout.EMPTY;
   private Set<String> singleGroups = Set.of();
   private int sideH;
   private float sideTarget;
   private final Anim side = new Anim(0.0F, 220, Ease.OUT_CUBIC);
   private final Anim mark = new Anim(0.0F, 160, Ease.OUT_CUBIC);
   private boolean marked;
   @Nullable
   private CreativeModeTab tip;
   private int scrollRow;
   private double wheel;
   private boolean grabbed;
   @Nullable
   private CreativeModeTab shownTab;
   private String shownQuery = "";
   private boolean rendering;
   private boolean widgetPass;
   private int frameX;
   private int frameY;
   private float framePartial;
   private boolean aimed;
   private final ItemBatch batch = new ItemBatch();
   private int aimX;
   private int aimY;
   private int historyIndex = -1;
   private String historyDraft = "";
   private int cell = CELL;
   private boolean sideCollapsed;
   private ItemStack aimedStack = ItemStack.EMPTY;
   private boolean aimGrid;
   private boolean sideDragging;
   private double sideDragStartX;
   private int sideDragStartW;
   private int sideDragWidth = -1;
   private boolean sideDragMoved;
   private final CreativeSettingsPanel settings = new CreativeSettingsPanel(this::applyLayoutChange);
   @Nullable
   private Component extraTip;

   public CreativeInventoryScreen(LocalPlayer player, FeatureFlagSet features, boolean operatorTab) {
      super(player, features, operatorTab);
   }

   @Override
   public void removed() {
      this.cancelSideDrag();
      this.rememberQuery();
      this.settings.close();
      Popups.closeAll();
      super.removed();
   }

   @Nullable
   public static Screen replacing(@Nullable Screen vanilla) {
      if (vanilla instanceof CreativeModeInventoryScreen && !(vanilla instanceof CreativeInventoryScreen)) {
         Minecraft mc = Minecraft.getInstance();
         return mc.player != null && mc.gameMode != null && mc.gameMode.hasInfiniteItems()
            ? new CreativeInventoryScreen(mc.player, mc.player.connection.enabledFeatures(), (Boolean)mc.options.operatorItemsTab().get())
            : null;
      } else {
         return null;
      }
   }

   private CreativeAccess access() {
      return CreativeAccess.of(this);
   }

   public boolean laidOut() {
      return this.box != null;
   }

   public int swapX() {
      return this.leftPos + this.gridX + 16 + this.font.width(name(current())) + 8;
   }

   public int swapY() {
      return this.topPos + 7 - 1;
   }

   public int getGuiLeft() {
      return this.widgetPass && inventoryTab() ? this.leftPos + (this.figH > 0 ? this.figX - 73 : this.midX + 1 - 9) : this.leftPos;
   }

   public int getGuiTop() {
      return this.widgetPass && inventoryTab() ? this.topPos + (this.figH > 0 ? this.figY - 6 : this.mainY + 1 - 54) : this.topPos;
   }

   private static CreativeModeTab current() {
      return CreativeAccess.selectedTab();
   }

   private static boolean inventoryTab() {
      return current().getType() == Type.INVENTORY;
   }

   private static boolean searching() {
      return current().getType() == Type.SEARCH;
   }

   protected void init() {
      this.cancelSideDrag();
      if (this.minecraft != null && this.minecraft.gameMode != null && this.minecraft.gameMode.hasInfiniteItems()) {
         this.measure();
         super.init();
         this.collapsePages();
         this.box = this.access().searchBox();
         if (this.box != null) {
            for (GuiEventListener child : List.copyOf(this.children())) {
               if (child != this.box && pageButton(child)) {
                  this.removeWidget(child);
               }
            }

            if (!this.opened) {
               this.opened = true;
               Object world = this.minecraft.getConnection();
               if (recentWorld.get() != world) {
                  RECENT.clear();
                  recentWorld = new WeakReference<>(world);
               }

               if (searching()) {
                  this.select(fallback());
               }
            }

            this.listed = List.of();
            this.listTabs();
            if (this.dragTab == null) {
               this.reveal();
            }

            this.placeSlots();
            this.placeBox();
            this.resetHistoryNavigation();
            this.reapplyFilter();
         }
      } else {
         super.init();
      }
   }

   private static boolean pageButton(GuiEventListener child) {
      if (child.getClass().getName().startsWith("net.fabricmc.fabric.")) {
         return true;
      } else if (!(child instanceof Button button)) {
         return false;
      } else {
         String label = button.getMessage().getString();
         return label.equals("<") || label.equals(">");
      }
   }

   private void collapsePages() {
      try {
         Field field = CreativeModeInventoryScreen.class.getDeclaredField("pages");
         field.setAccessible(true);
         List<CreativeTabsScreenPage> pages = (List<CreativeTabsScreenPage>)field.get(this);
         CreativeTabsScreenPage single = new CreativeTabsScreenPage(CreativeModeTabRegistry.getSortedCreativeModeTabs());
         pages.clear();
         pages.add(single);
         this.setCurrentPage(single);
      } catch (ReflectiveOperationException | RuntimeException e) {
         ModContext.LOGGER.warn("Unable to collapse creative tab pages; leaving Forge paging as-is: {}", e.toString());
      }
   }

   private void measure() {
      int sidebarWidth = this.sideDragWidth >= 0 ? this.sideDragWidth : CreativeConfig.sidebarWidth();
      CreativeLayout layout = CreativeLayout.compute(this.width, this.height,
            new CreativeLayout.Settings(CreativeConfig.cellSize(), sidebarWidth, CreativeConfig.sidebarCollapsed(),
                  CreativeConfig.panelSize()));
      this.cell = layout.cell;
      this.sideCollapsed = layout.collapsed;
      this.sideW = layout.sideW;
      this.cols = layout.cols;
      this.rows = layout.rows;
      this.gridX = layout.gridX;
      this.gridW = layout.gridW;
      this.gridBottom = layout.gridBottom;
      this.barX = layout.barX;
      this.fieldX = layout.fieldX;
      this.fieldW = layout.fieldW;
      this.hotbarX = layout.hotbarX;
      this.hotbarY = layout.hotbarY;
      this.midX = layout.midX;
      this.recentX = layout.recentX;
      this.recentN = layout.recentN;
      this.mainY = layout.mainY;
      this.figX = layout.figX;
      this.figY = layout.figY;
      this.figW = layout.figW;
      this.figH = layout.figH;
      this.offX = layout.offX;
      this.offY = layout.offY;
      this.binX = layout.binX;
      this.binY = layout.binY;
      System.arraycopy(layout.armX, 0, this.armX, 0, 4);
      System.arraycopy(layout.armY, 0, this.armY, 0, 4);
      this.imageWidth = layout.imageWidth;
      this.imageHeight = layout.imageHeight;
   }

   private void listTabs() {
      List<CreativeModeTab> shown = CreativeModeTabs.tabs();
      if (!shown.equals(this.listed)) {
         this.listed = shown;
         this.entries.clear();
         Map<String, List<CreativeModeTab>> groups = new LinkedHashMap<>();
         CreativeModeTab inventory = null;
         CreativeModeTab hotbars = null;

         for (CreativeModeTab tab : ordered(shown)) {
            switch (tab.getType()) {
               case INVENTORY:
                  inventory = tab;
                  break;
               case HOTBAR:
                  hotbars = tab;
               case SEARCH:
                  break;
               default:
                  ResourceLocation id = BuiltInRegistries.CREATIVE_MODE_TAB.getKey(tab);
                  groups.computeIfAbsent(id == null ? "" : id.getNamespace(), k -> new ArrayList<>()).add(tab);
            }
         }

         this.groupLabels.clear();
         for (Map.Entry<String, List<CreativeModeTab>> group : groups.entrySet()) {
            this.groupLabels.put(group.getKey(), groupLabel(group.getKey(), group.getValue()));
         }

         if (inventory != null) {
            this.entries.add(new CreativeInventoryScreen.Entry(inventory, null, null, false));
         }

         if (hotbars != null) {
            this.entries.add(new CreativeInventoryScreen.Entry(hotbars, null, null, false));
         }

         // First level: pinned groups followed by the trailing "other mods" bucket. Each mod's
         // tabs are reordered only inside their own namespace group.
         Set<String> singles = new HashSet<>();
         for (Map.Entry<String, List<CreativeModeTab>> group : groups.entrySet()) {
            if (!"minecraft".equals(group.getKey()) && group.getValue().size() == 1) {
               singles.add(group.getKey());
            }
         }
         List<String> defaults = new ArrayList<>(groups.keySet());
         ModGroupLayout.Layout layout = ModGroupLayout.resolve(
            defaults, singles, CreativeConfig.modOrder(), CreativeConfig.otherModOrder(), CreativeConfig.modOrderLegacy());
         if (CreativeConfig.modOrderLegacy()) {
            CreativeConfig.storeModLayout(layout.pinned(), layout.bucket());
         }
         this.singleGroups = Set.copyOf(singles);
         this.shownLayout = layout;
         boolean multiple = layout.pinned().size() + layout.bucket().size() > 1;
         List<String> tabOrder = this.dragOrder != null ? this.dragOrder : TabOrder.stored();

         for (String namespace : layout.pinned()) {
            this.appendGroup(namespace, groups, tabOrder, multiple);
         }
         if (!layout.bucket().isEmpty()) {
            this.entries.add(new CreativeInventoryScreen.Entry(
               null, Component.translatable("creativeinv.menu.creative.other_mods"), null, false));
            for (String namespace : layout.bucket()) {
               this.appendGroup(namespace, groups, tabOrder, multiple);
            }
         }

         this.sideH = 0;

         for (CreativeInventoryScreen.Entry e : this.entries) {
            this.sideH = this.sideH + e.height();
         }
      }
   }

   private void appendGroup(String namespace, Map<String, List<CreativeModeTab>> groups, List<String> tabOrder, boolean multiple) {
      List<CreativeModeTab> source = groups.get(namespace);
      if (source == null) {
         return;
      }
      List<CreativeModeTab> members = TabOrder.apply(source, tabOrder);
      if (members.isEmpty()) {
         return;
      }
      boolean game = "minecraft".equals(namespace);
      if (!game && members.size() == 1) {
         // A single-tab mod is its own one-row first-level item: tab icon + localized tab title.
         this.entries.add(new CreativeInventoryScreen.Entry(members.get(0), modName(namespace), namespace, true));
         return;
      }
      if (multiple || !game) {
         this.entries.add(new CreativeInventoryScreen.Entry(null, modName(namespace), namespace, false));
      }
      for (CreativeModeTab tab : members) {
         this.entries.add(new CreativeInventoryScreen.Entry(tab, null, namespace, false));
      }
   }

   private void relist() {
      this.listed = List.of();
      this.listTabs();
   }

   private static List<CreativeModeTab> ordered(List<CreativeModeTab> shown) {
      if (!sortedLooked) {
         sortedLooked = true;
         sortedTabs = null;

         for (String name : new String[]{"net.minecraftforge.common.CreativeModeTabRegistry", "net.neoforged.neoforge.common.CreativeModeTabRegistry"}) {
            try {
               sortedTabs = Class.forName(name).getMethod("getSortedCreativeModeTabs");
               break;
            } catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
               sortedTabs = null;
            }
         }
      }

      if (sortedTabs == null) {
         return shown;
      }

      try {
         List<CreativeModeTab> out = new ArrayList<>(shown.size());

         for (CreativeModeTab tab : (List<CreativeModeTab>)sortedTabs.invoke(null)) {
            if (shown.contains(tab) && !out.contains(tab)) {
               out.add(tab);
            }
         }

         for (CreativeModeTab tab : shown) {
            if (!out.contains(tab)) {
               out.add(tab);
            }
         }

         return out;
      } catch (ReflectiveOperationException | RuntimeException e) {
         return shown;
      }
   }

   private Component modName(String namespace) {
      Component label = this.groupLabels.get(namespace);
      return label != null
         ? label
         : Component.literal(ModGroupLabels.fallbackName(namespace, ForgeCompat.modName(namespace)));
   }

   private static Component groupLabel(String namespace, List<CreativeModeTab> members) {
      if (!members.isEmpty()) {
         CreativeModeTab tab = members.get(0);
         Component tabName = tab.getDisplayName();
         if (ModGroupLabels.preferTabName(members.size(), tabName.getString())) {
            return tabName;
         }
      }
      return Component.literal(ModGroupLabels.fallbackName(namespace, ForgeCompat.modName(namespace)));
   }

   private void reveal() {
      int viewH = this.imageHeight - 7 - 7 - CreativeLayout.FOOT_H;
      CreativeModeTab tab = current();
      int y = 0;

      for (CreativeInventoryScreen.Entry e : this.entries) {
         if (e.tab() == tab) {
            if (y < this.sideTarget) {
               this.sideTarget = y;
            } else if (y + 20 > this.sideTarget + viewH) {
               this.sideTarget = y + 20 - viewH;
            }
            break;
         }

         y += e.height();
      }

      this.sideTarget = Mth.clamp(this.sideTarget, 0.0F, Math.max(0, this.sideH - viewH));
      this.side.snap(this.sideTarget);
   }

   private void toggleSidebar() {
      this.cancelSideDrag();
      CreativeConfig.storeSidebarCollapsed(!CreativeConfig.sidebarCollapsed());
      this.applyLayoutChange();
   }

   private void applyLayoutChange() {
      this.measure();
      this.leftPos = (this.width - this.imageWidth) / 2;
      this.topPos = (this.height - this.imageHeight) / 2;
      this.placeSlots();
      this.placeBox();
      this.reveal();
      this.sync(this.pointerX(), this.pointerY());
   }

   private int sidebarViewHeight() {
      return this.imageHeight - 7 - 7 - CreativeLayout.FOOT_H;
   }

   /** True inside the gutter between the sidebar rows and the item grid (relative to leftPos/topPos). */
   private boolean sidebarGripAt(int x, int y) {
      if (this.sideCollapsed) {
         return false;
      }
      return x >= 6 + this.sideW && x < this.gridX - 1
            && y >= 7 && y < 7 + this.sidebarViewHeight();
   }

   private void beginSidebarDrag(double mouseX) {
      this.pressed = false;
      this.grabbed = false;
      this.sideDragging = true;
      this.sideDragStartX = mouseX;
      this.sideDragStartW = this.sideW;
      this.sideDragWidth = this.sideW;
      this.sideDragMoved = false;
   }

   private void updateSidebarDrag(double mouseX) {
      int delta = (int)Math.round(mouseX - this.sideDragStartX);
      this.sideDragMoved |= delta != 0;
      this.sideDragWidth = CreativeLayout.clampExplicitSidebarWidth(this.sideDragStartW + delta);
      this.applySidebarDragLayout();
   }

   private void finishSidebarDrag() {
      int width = this.sideDragWidth;
      boolean moved = this.sideDragMoved && width >= 0;
      this.sideDragging = false;
      this.sideDragWidth = -1;
      this.sideDragMoved = false;
      if (moved) {
         CreativeConfig.storeSidebarWidth(width);
      }
      this.applyLayoutChange();
   }

   private void cancelSideDrag() {
      this.sideDragging = false;
      this.sideDragWidth = -1;
      this.sideDragMoved = false;
   }

   private void applySidebarDragLayout() {
      this.measure();
      // Keep the left edge steady during the drag so the divider tracks the pointer 1:1;
      // applyLayoutChange() re-centres the panel once the drag ends.
      this.leftPos = Math.max(0, Math.min(this.leftPos, this.width - this.imageWidth));
      this.placeSlots();
      this.placeBox();
      this.reveal();
      this.sync(this.pointerX(), this.pointerY());
   }

   /** Width shown by the settings slider, even while the sidebar is collapsed. */
   private int sidebarSettingWidth() {
      if (!this.sideCollapsed) {
         return this.sideW;
      }
      CreativeLayout layout = CreativeLayout.compute(this.width, this.height,
            new CreativeLayout.Settings(CreativeConfig.cellSize(), CreativeConfig.sidebarWidth(), false,
                  CreativeConfig.panelSize()));
      return layout.sideW;
   }

   private int foldX() {
      return this.gridX;
   }

   private int foldY() {
      // Centered on the 9px title text line (drawn at y + 11..20): the 12px button starts at
      // y + 9 and its 8px arrow icon at y + 11, exactly where the glyph tops start.
      return 9;
   }

   private boolean foldAt(int x, int y) {
      int fx = this.foldX();
      int fy = this.foldY();
      return x >= fx - 1 && x < fx + 13 && y >= fy - 1 && y < fy + 13;
   }

   private void openSettings() {
      this.cancelSideDrag();
      this.pressed = false;
      this.menuPress = false;
      this.armed = false;
      if (this.box != null) {
         this.box.setFocused(false);
      }

      this.settings.open();
   }

   private boolean settingsRowAt(int x, int y) {
      int sy = this.imageHeight - 7 - CreativeLayout.FOOT_H;
      return x >= 6 && x < 6 + this.sideW && y >= sy && y < sy + CreativeLayout.FOOT_H;
   }

   public void containerTick() {
      super.containerTick();
      if (this.box != null) {
         this.reapplyFilter();
         this.listTabs();
      }
   }

   public void resize(Minecraft minecraft, int width, int height) {
      this.cancelSideDrag();
      super.resize(minecraft, width, height);
      this.reapplyFilter();
      this.sync(this.pointerX(), this.pointerY());
   }

   private static CreativeModeTab fallback() {
      CreativeModeTab tab = lastTab;
      return tab != null && tab.getType() != Type.SEARCH && tab.shouldDisplay() ? tab : CreativeModeTabs.getDefaultTab();
   }

   private void select(CreativeModeTab tab) {
      if (searching() && tab.getType() != Type.SEARCH) {
         this.rememberQuery();
      }

      this.turnPage(tab);
      this.access().selectTab(tab);
      this.resetHistoryNavigation();
      this.reapplyFilter();
      if (this.box != null) {
         this.sync(this.pointerX(), this.pointerY());
      }
   }

   private void turnPage(CreativeModeTab tab) {
      if (!pagesLooked) {
         pagesLooked = true;

         try {
            pageOf = CreativeModeTab.class.getMethod("getPage");
            pageNow = CreativeModeInventoryScreen.class.getMethod("fabric_currentPage");
            pageNext = CreativeModeInventoryScreen.class.getMethod("fabric_nextPage");
            pagePrevious = CreativeModeInventoryScreen.class.getMethod("fabric_previousPage");
            pageShows = CreativeModeInventoryScreen.class.getDeclaredMethod("fabric_isGroupVisible", CreativeModeTab.class);
            pageShows.setAccessible(true);
         } catch (ReflectiveOperationException | RuntimeException e) {
            pageShows = null;
            pagePrevious = null;
            pageNext = null;
            pageNow = null;
            pageOf = null;
         }
      }

      if (pageOf != null && pageNow != null && pageNext != null && pagePrevious != null && pageShows != null) {
         try {
            for (int guard = 0; guard < 32 && !((Boolean)pageShows.invoke(this, tab)); guard++) {
               int now = (Integer)pageNow.invoke(this);
               int target = (Integer)pageOf.invoke(tab);
               if (target == now) {
                  break;
               }

               (target > now ? pageNext : pagePrevious).invoke(this);
               if ((Integer)pageNow.invoke(this) == now) {
                  break;
               }
            }
         } catch (ReflectiveOperationException | RuntimeException var6) {
         }
      }
   }

   private double pointerX() {
      Minecraft mc = Minecraft.getInstance();
      return mc.mouseHandler.xpos() * mc.getWindow().getGuiScaledWidth() / Math.max(1, mc.getWindow().getScreenWidth());
   }

   private double pointerY() {
      Minecraft mc = Minecraft.getInstance();
      return mc.mouseHandler.ypos() * mc.getWindow().getGuiScaledHeight() / Math.max(1, mc.getWindow().getScreenHeight());
   }

   private void sync(double mouseX, double mouseY) {
      if (this.box != null) {
         CreativeModeTab tab = current();
         String query = this.box.getValue();
         if (tab != this.shownTab || !query.equals(this.shownQuery)) {
            this.shownTab = tab;
            this.shownQuery = query;
            this.scrollRow = 0;
            this.wheel = 0.0;
            this.grabbed = false;
         }

         if (tab.getType() != Type.SEARCH) {
            lastTab = tab;
         }

         this.scrollRow = Mth.clamp(this.scrollRow, 0, this.maxScroll());
         this.placeSlots();
         this.placeBox();
         this.aim(mouseX, mouseY);
      }
   }

   private static void move(Slot slot, int cellX, int cellY) {
      if (slot.x != cellX + 1 || slot.y != cellY + 1) {
         CreativeAccess.setSlotX(slot, cellX + 1);
         CreativeAccess.setSlotY(slot, cellY + 1);
      }
   }

   private void placeSlots() {
      List<Slot> slots = ((ItemPickerMenu)this.menu).slots;
      if (inventoryTab()) {
         Slot bin = this.access().destroySlot();

         for (int i = 0; i < slots.size(); i++) {
            Slot slot = slots.get(i);
            if (slot == bin) {
               move(slot, this.binX, this.binY);
            } else if (i >= 5 && i < 9) {
               move(slot, this.armX[i - 5], this.armY[i - 5]);
            } else if (i >= 9 && i < 36) {
               move(slot, this.midX + (i - 9) % 9 * 18, this.mainY + (i - 9) / 9 * 18);
            } else if (i >= 36 && i < 45) {
               move(slot, this.midX + (i - 36) * 18, this.hotbarY);
            } else if (i == 45) {
               move(slot, this.offX, this.offY);
            }
         }
      } else {
         Inventory inventory = this.minecraft != null && this.minecraft.player != null ? this.minecraft.player.getInventory() : null;
         Container picker = this.pickerContainer();

         for (int i = 0; i < slots.size(); i++) {
            Slot slot = slots.get(i);
            int hotbar = inventory != null && slot.container == inventory ? slot.getContainerSlot() : -1;
            if (hotbar >= 0 && hotbar < 9) {
               move(slot, this.hotbarX + hotbar * 18, this.hotbarY);
            } else if (picker != null && slot.container == picker) {
               move(slot, -4000, -4000);
               if (i > 0 && slot.hasItem()) {
                  slot.set(ItemStack.EMPTY);
               }
            }
         }
      }
   }

   @Nullable
   private Container pickerContainer() {
      if (!inventoryTab() && !((ItemPickerMenu)this.menu).slots.isEmpty()) {
         Container first = ((Slot)((ItemPickerMenu)this.menu).slots.get(0)).container;
         return first instanceof SimpleContainer ? first : null;
      } else {
         return null;
      }
   }

   @Nullable
   private Slot proxySlot() {
      if (this.pickerContainer() == null) {
         return null;
      }

      return (Slot)((ItemPickerMenu)this.menu).slots.get(0);
   }

   private void placeBox() {
      if (this.box != null) {
         this.box.setX(this.leftPos + this.fieldX + 15);
         this.box.setY(this.topPos + 7 + 4);
         this.box.setWidth(this.fieldW - 20);
         this.box.setTextColor(CreativeInventoryScreen.Look.current().text());
      }
   }

   private int gridCols() {
      return current().getType() == Type.HOTBAR ? 9 : this.cols;
   }

   private int gridLeft() {
      return current().getType() == Type.HOTBAR ? this.hotbarX : this.gridX;
   }

   private int maxScroll() {
      return inventoryTab() ? 0 : Math.max(0, Mth.positiveCeilDiv(((ItemPickerMenu)this.menu).items.size(), this.gridCols()) - this.rows);
   }

   @Nullable
   private ItemStack stackAt(double mouseX, double mouseY) {
      int x = Mth.floor(mouseX) - this.leftPos;
      int y = Mth.floor(mouseY) - this.topPos;
      int left = this.gridLeft();
      int across = this.gridCols();
      int cell = this.cell;
      if (x >= left && x < left + across * cell && y >= 29 && y < this.gridBottom) {
         int c = (x - left) / cell;
         int r = (y - 29) / cell;
         this.aimX = left + c * cell;
         this.aimY = 29 + r * cell;
         this.aimGrid = true;
         int i = (this.scrollRow + r) * across + c;
         return i < ((ItemPickerMenu)this.menu).items.size() ? (ItemStack)((ItemPickerMenu)this.menu).items.get(i) : ItemStack.EMPTY;
      }

      if (this.recentN > 0 && x >= this.recentX && x < this.recentX + this.recentN * 18 && y >= this.hotbarY && y < this.hotbarY + 18) {
         int c = (x - this.recentX) / 18;
         this.aimGrid = false;
         if (c >= RECENT.size()) {
            return null;
         }

         this.aimX = this.recentX + c * 18;
         this.aimY = this.hotbarY;
         return RECENT.get(c);
      } else {
         return null;
      }
   }

   private void aim(double mouseX, double mouseY) {
      this.aimed = false;
      this.aimGrid = false;
      this.aimedStack = ItemStack.EMPTY;
      if (this.pickerContainer() != null) {
         Slot slot = (Slot)((ItemPickerMenu)this.menu).slots.get(0);
         ItemStack stack = this.dragTab != null ? null : this.stackAt(mouseX, mouseY);
         this.aimedStack = stack == null ? ItemStack.EMPTY : stack;
         if (stack == null) {
            if (slot.hasItem()) {
               slot.set(ItemStack.EMPTY);
            }
         } else {
            if (slot.getItem() != stack) {
               slot.set(stack);
            }

            if (this.cell > CELL && this.aimGrid) {
               // The picker proxy slot only has the fixed 18x18 hit box; keep it under
               // the cursor so the larger grid cells stay clickable everywhere.
               int rx = Mth.floor(mouseX) - this.leftPos;
               int ry = Mth.floor(mouseY) - this.topPos;
               move(slot, rx - 9, ry - 9);
            } else {
               move(slot, this.aimX, this.aimY);
            }

            this.aimed = true;
         }
      }
   }

   protected boolean checkTabClicked(CreativeModeTab tab, double relativeX, double relativeY) {
      if (this.offered != null && tab == this.offered) {
         this.taken = true;
         return true;
      } else {
         return false;
      }
   }

   protected boolean checkTabHovering(GuiGraphics g, CreativeModeTab tab, int mouseX, int mouseY) {
      return false;
   }

   protected void renderTabButton(GuiGraphics g, CreativeModeTab tab) {
   }

   protected boolean insideScrollbar(double mouseX, double mouseY) {
      return false;
   }

   @Override
   public int getSlotColor(int index) {
      if (this.box != null && !inventoryTab()) {
         if (index == 0 || this.isCreativeHotbarSlot(index)) {
            return 0;
         }
      }

      return super.getSlotColor(index);
   }

   private boolean isCreativeHotbarSlot(int index) {
      if (this.minecraft == null || this.minecraft.player == null) {
         return false;
      }

      List<Slot> slots = ((ItemPickerMenu)this.menu).slots;
      if (index < 0 || index >= slots.size()) {
         return false;
      }

      Slot slot = slots.get(index);
      return slot.container == this.minecraft.player.getInventory()
         && slot.getContainerSlot() >= 0
         && slot.getContainerSlot() < 9;
   }

   private boolean inField(int x, int y) {
      return x >= this.fieldX && x < this.fieldX + this.fieldW && y >= 7 && y < 23;
   }

   private void startSearch() {
      this.armed = false;
      this.select(CreativeModeTabs.searchTab());
   }

   private void leaveSearch(boolean keepKeyboard) {
      this.select(fallback());
      this.armed = keepKeyboard;
   }

   private void settle() {
      if (this.box != null && searching() && this.box.getValue().isEmpty()) {
         this.leaveSearch(true);
      }
   }

   private void reapplyFilter() {
      if (this.box == null || this.minecraft == null || this.menu == null) {
         return;
      }

      CreativeModeTab tab = current();
      if (!tab.hasSearchBar()) {
         return;
      }

      List<ItemStack> items = ((ItemPickerMenu)this.menu).items;
      List<ItemStack> result = SearchEngine.filter(tab.getSearchTabDisplayItems(), this.box.getValue());
      if (sameStacks(items, result)) {
         return;
      }

      items.clear();
      items.addAll(result);
      this.scrollRow = Mth.clamp(this.scrollRow, 0, this.maxScroll());
   }

   private void rememberQuery() {
      if (this.box != null) {
         String value = this.box.getValue();
         if (!value.trim().isEmpty()) {
            SearchHistory.add(value);
            this.resetHistoryNavigation();
         }
      }
   }

   private void navigateHistory(boolean previous) {
      if (this.box == null || SearchHistory.size() == 0) {
         return;
      }

      if (previous) {
         int index;
         if (this.historyIndex < 0) {
            this.historyDraft = this.box.getValue();
            index = SearchHistory.size() - 1;
         } else {
            index = this.historyIndex - 1;
         }

         if (index < 0) {
            return;
         }

         this.historyIndex = index;
         this.applyHistory(SearchHistory.get(index));
      } else if (this.historyIndex >= 0) {
         if (this.historyIndex + 1 < SearchHistory.size()) {
            this.historyIndex++;
            this.applyHistory(SearchHistory.get(this.historyIndex));
         } else if (!this.historyDraft.isEmpty()) {
            String draft = this.historyDraft;
            this.historyIndex = -1;
            this.historyDraft = "";
            this.applyHistory(draft);
         }
      }
   }

   private void applyHistory(String value) {
      this.box.setValue(value);
      this.box.setCursorPosition(value.length());
      this.settle();
      this.reapplyFilter();
   }

   private void resetHistoryNavigation() {
      this.historyIndex = -1;
      this.historyDraft = "";
   }

   private static boolean sameStacks(List<ItemStack> a, List<ItemStack> b) {
      if (a.size() != b.size()) {
         return false;
      }

      for (int i = 0; i < a.size(); i++) {
         if (a.get(i) != b.get(i)) {
            return false;
         }
      }

      return true;
   }

   public boolean mouseClicked(double mouseX, double mouseY, int button) {
      if (Popups.mouseClicked(mouseX, mouseY, button)) {
         return true;
      }

      if (this.settings.isOpen()) {
         return this.settings.mouseClicked(mouseX, mouseY, button, this.width, this.height);
      }

      if (this.box == null) {
         return super.mouseClicked(mouseX, mouseY, button);
      }

      this.sync(mouseX, mouseY);
      int x = Mth.floor(mouseX) - this.leftPos;
      int y = Mth.floor(mouseY) - this.topPos;
      boolean field = this.inField(x, y);
      if (!field) {
         this.armed = false;
      }

      if (button == 0) {
         this.pressed = false;
         this.putBack();
         if (field) {
            if (this.box.isVisible()) {
               this.box.mouseClicked(mouseX, mouseY, button);
            } else {
               this.armed = true;
            }

            this.pressed = true;
            return true;
         }

         if (this.foldAt(x, y)) {
            this.toggleSidebar();
            return true;
         }

         if (this.sidebarGripAt(x, y)) {
            this.beginSidebarDrag(mouseX);
            return true;
         }

         if (this.settingsRowAt(x, y)) {
            this.openSettings();
            return true;
         }

         this.pressTab = this.tabAt(x, y);
         if (this.pressTab != null) {
            this.pressed = true;
            this.pressY = mouseY;
            this.pressInRow = y - this.rowTop(this.pressTab);
            return true;
         }

         if (x >= this.barX - 2 && x < this.barX + 6 && y >= 29 && y < this.gridBottom && this.maxScroll() > 0) {
            this.grabbed = true;
            this.dragTo(y);
            this.pressed = true;
            return true;
         }
      } else if (button == 1 && field && this.box.isVisible()) {
         this.rememberQuery();
         this.resetHistoryNavigation();
         this.box.setValue("");
         this.box.setFocused(true);
         this.box.setCursorPosition(0);
         this.settle();
         this.reapplyFilter();
         return true;
      } else if (button == 1 && this.settingsRowAt(x, y)) {
         return true;
      } else if (button == 1 && this.dragTab == null && ((ItemPickerMenu)this.menu).getCarried().isEmpty() && this.inSidebar(x, y)) {
         this.menuPress = true;
         this.orderMenu(mouseX, mouseY);
         return true;
      }

      return super.mouseClicked(mouseX, mouseY, button);
   }

   public boolean mouseReleased(double mouseX, double mouseY, int button) {
      if (this.sideDragging) {
         this.finishSidebarDrag();
         return true;
      }

      if (button == 1 && this.menuPress) {
         this.menuPress = false;
         Popups.mouseReleased(mouseX, mouseY, button);
         return true;
      }

      if (this.settings.isOpen()) {
         return this.settings.mouseReleased(mouseX, mouseY, button, this.width, this.height);
      }

      if (Popups.any()) {
         Popups.mouseReleased(mouseX, mouseY, button);
         return true;
      }

      if (this.box == null) {
         return super.mouseReleased(mouseX, mouseY, button);
      }

      if (button == 0) {
         this.grabbed = false;
         if (this.pressed) {
            this.pressed = false;
            CreativeModeTab tab = this.pressTab;
            CreativeModeTab carried = this.dragTab;
            boolean moved = carried != null && this.drop(carried, mouseX, mouseY);
            this.putBack();
            if (!moved && tab != null && tab != current() && this.tabAt(Mth.floor(mouseX) - this.leftPos, Mth.floor(mouseY) - this.topPos) == tab) {
               this.click(tab, mouseX, mouseY);
            }

            return true;
         }
      }

      this.sync(mouseX, mouseY);
      return super.mouseReleased(mouseX, mouseY, button);
   }

   private void click(CreativeModeTab tab, double mouseX, double mouseY) {
      UiSounds.tick();
      this.turnPage(tab);
      this.offered = tab;
      this.taken = false;

      try {
         super.mouseReleased(mouseX, mouseY, 0);
      } finally {
         this.offered = null;
      }

      if (this.taken) {
         this.sync(mouseX, mouseY);
      } else {
         this.select(tab);
      }
   }

   public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY) {
      if (Popups.any()) {
         Popups.mouseDragged(mouseX, mouseY, button, dragX, dragY);
         return true;
      }

      if (this.settings.isOpen()) {
         return this.settings.mouseDragged(mouseX, mouseY, button, this.width, this.height);
      }

      if (this.box == null) {
         return super.mouseDragged(mouseX, mouseY, button, dragX, dragY);
      }

      if (this.sideDragging) {
         this.updateSidebarDrag(mouseX);
         return true;
      }

      if (this.grabbed) {
         this.dragTo(Mth.floor(mouseY) - this.topPos);
         return true;
      }

      if (this.pressed) {
         if (button == 0 && this.dragTab == null && this.pressTab != null && this.draggable(this.pressTab) && Math.abs(mouseY - this.pressY) >= 4.0) {
            this.takeUp(this.pressTab);
         }

         return true;
      } else {
         this.sync(mouseX, mouseY);
         return super.mouseDragged(mouseX, mouseY, button, dragX, dragY);
      }
   }

   private void takeUp(CreativeModeTab tab) {
      String group = groupOf(tab);
      List<CreativeModeTab> from = new ArrayList<>();
      CreativeModeTab home = null;
      boolean passed = false;

      for (CreativeInventoryScreen.Entry e : this.entries) {
         CreativeModeTab other = e.tab();
         if (other != null && TabOrder.movable(other) && group != null && group.equals(e.group())) {
            if (passed && home == null) {
               home = other;
            }

            passed |= other == tab;
            from.add(other);
         }
      }

      this.dragTab = tab;
      this.dragFrom = from;
      this.dragHome = this.dragBefore = home;
      this.dragOrder = null;
      this.dragTurnMs = Util.getMillis();
   }

   private void carry(CreativeModeTab carried, double mouseX, double mouseY) {
      CreativeModeTab before = this.dragHome;
      String group = groupOf(carried);
      if (this.atList(mouseX)) {
         int y = Mth.floor(mouseY) - this.topPos - 7 + Math.round(this.side.get());
         before = null;
         int ry = 0;

         for (CreativeInventoryScreen.Entry e : this.entries) {
            int h = e.height();
            CreativeModeTab tab = e.tab();
            if (tab != null && tab != carried && TabOrder.movable(tab) && group != null && group.equals(e.group()) && y < ry + h / 2) {
               before = tab;
               break;
            }

            ry += h;
         }
      }

      if (before != this.dragBefore) {
         this.dragBefore = before;
         this.dragOrder = before == this.dragHome ? null : TabOrder.moved(this.dragFrom, carried, before);
         this.relist();
      }
   }

   private boolean drop(CreativeModeTab carried, double mouseX, double mouseY) {
      this.carry(carried, mouseX, mouseY);
      List<String> order = this.dragOrder;
      if (order == null) {
         return false;
      }

      this.dragOrder = null;
      TabOrder.store(order);
      UiSounds.tick();
      return true;
   }

   private boolean atList(double mouseX) {
      int x = Mth.floor(mouseX) - this.leftPos;
      return x >= -6 && x < 6 + this.sideW + 12;
   }

   private void putBack() {
      this.pressTab = null;
      this.dragTab = null;
      this.dragFrom = List.of();
      if (this.dragOrder != null) {
         this.dragOrder = null;
         this.relist();
      }
   }

   private void orderMenu(double mouseX, double mouseY) {
      String group = this.groupAt(Mth.floor(mouseX) - this.leftPos, Mth.floor(mouseY) - this.topPos);
      if (group != null) {
         this.groupOrderMenu(group, mouseX, mouseY);
         return;
      }

      List<Item> items = new ArrayList<>();
      items.add(Item.disabled(Component.translatable("creativeinv.menu.creative.order.hint"), Icon.MOVE));
      items.add(Item.sep());
      items.add(this.resetItem());
      ContextMenu.open(mouseX, mouseY, items);
   }

   private void groupOrderMenu(String group, double mouseX, double mouseY) {
      ModGroupLayout.Layout layout = this.shownLayout;
      if (!layout.known(group)) {
         return;
      }
      boolean single = this.singleGroups.contains(group);
      ModGroupLayout.Layout top = ModGroupLayout.movedToTop(layout, group, single);
      ModGroupLayout.Layout bottom = ModGroupLayout.movedToBottom(layout, group, single);

      List<Item> items = new ArrayList<>();
      items.add(Item.disabled(modName(group), Icon.MOVE));
      items.add(Item.sep());
      items.add(!top.equals(layout)
         ? Item.of(Component.translatable("creativeinv.menu.creative.order.mod.top"), Icon.ARROW_UP,
               () -> this.applyModLayout(top))
         : Item.disabled(Component.translatable("creativeinv.menu.creative.order.mod.top"), Icon.ARROW_UP));
      items.add(!bottom.equals(layout)
         ? Item.of(Component.translatable("creativeinv.menu.creative.order.mod.bottom"), Icon.ARROW_DOWN,
               () -> this.applyModLayout(bottom))
         : Item.disabled(Component.translatable("creativeinv.menu.creative.order.mod.bottom"), Icon.ARROW_DOWN));
      boolean canInsert = this.hasInsertTarget(layout, group, single);
      items.add(canInsert
         ? Item.of(Component.translatable("creativeinv.menu.creative.order.mod.insert"), Icon.CHEVRON_RIGHT,
               () -> this.openInsertPicker(group))
         : Item.disabled(Component.translatable("creativeinv.menu.creative.order.mod.insert"), Icon.CHEVRON_RIGHT));
      items.add(Item.sep());
      items.add(this.resetItem());
      ContextMenu.open(mouseX, mouseY, items);
   }

   private boolean hasInsertTarget(ModGroupLayout.Layout layout, String group, boolean single) {
      for (String target : layout.pinned()) {
         if (!ModGroupLayout.movedAfterPinned(layout, group, target).equals(layout)) {
            return true;
         }
      }
      if (single) {
         for (String target : layout.bucket()) {
            if (!ModGroupLayout.movedAfterBucket(layout, group, target).equals(layout)) {
               return true;
            }
         }
      }
      return false;
   }

   private void openInsertPicker(String group) {
      ModGroupLayout.Layout layout = this.shownLayout;
      boolean single = this.singleGroups.contains(group);
      List<ModOrderPicker.Option> pinned = new ArrayList<>();
      for (String target : layout.pinned()) {
         if (!ModGroupLayout.movedAfterPinned(layout, group, target).equals(layout)) {
            pinned.add(new ModOrderPicker.Option(target, modName(target), true));
         }
      }
      List<ModOrderPicker.Option> bucket = new ArrayList<>();
      if (single) {
         for (String target : layout.bucket()) {
            if (!ModGroupLayout.movedAfterBucket(layout, group, target).equals(layout)) {
               bucket.add(new ModOrderPicker.Option(target, modName(target), false));
            }
         }
      }
      List<ModOrderPicker.Section> sections = new ArrayList<>();
      if (!pinned.isEmpty()) {
         sections.add(new ModOrderPicker.Section(
            Component.translatable("creativeinv.menu.creative.order.pick.pinned"), pinned));
      }
      if (!bucket.isEmpty()) {
         sections.add(new ModOrderPicker.Section(
            Component.translatable("creativeinv.menu.creative.other_mods"), bucket));
      }
      if (sections.isEmpty()) {
         return;
      }
      Popups.open(new ModOrderPicker(
         Component.translatable("creativeinv.menu.creative.order.pick.title"),
         sections,
         option -> {
            ModGroupLayout.Layout current = this.shownLayout;
            ModGroupLayout.Layout next = option.pinned()
               ? ModGroupLayout.movedAfterPinned(current, group, option.group())
               : ModGroupLayout.movedAfterBucket(current, group, option.group());
            this.applyModLayout(next);
         }));
   }

   private void applyModLayout(ModGroupLayout.Layout layout) {
      CreativeConfig.storeModLayout(layout.pinned(), layout.bucket());
      this.relist();
      this.reveal();
   }

   private Item resetItem() {
      boolean custom = TabOrder.custom()
         || !CreativeConfig.modOrder().isEmpty()
         || !CreativeConfig.otherModOrder().isEmpty()
         || CreativeConfig.modOrderLegacy();
      return custom
         ? Item.of(Component.translatable("creativeinv.menu.creative.order.mod.reset"), Icon.REFRESH, this::resetOrder)
         : Item.disabled(Component.translatable("creativeinv.menu.creative.order.mod.reset"), Icon.REFRESH);
   }

   private void resetOrder() {
      TabOrder.reset();
      CreativeConfig.resetModOrder();
      this.relist();
      this.reveal();
   }

   /** True when the tab can be dragged: it must be movable and share its group with another tab. */
   private boolean draggable(CreativeModeTab tab) {
      if (!TabOrder.movable(tab)) {
         return false;
      }
      String group = groupOf(tab);
      if (group == null) {
         return false;
      }
      for (CreativeInventoryScreen.Entry e : this.entries) {
         CreativeModeTab other = e.tab();
         if (other != null && other != tab && TabOrder.movable(other) && group.equals(e.group())) {
            return true;
         }
      }
      return false;
   }

   @Nullable
   private static String groupOf(CreativeModeTab tab) {
      if (tab.getType() != Type.CATEGORY) {
         return null;
      }
      ResourceLocation id = BuiltInRegistries.CREATIVE_MODE_TAB.getKey(tab);
      return id == null ? null : id.getNamespace();
   }

   @Nullable
   private String groupAt(int x, int y) {
      if (!this.inSidebar(x, y)) {
         return null;
      }
      int ry = 7 - Math.round(this.side.get());
      for (CreativeInventoryScreen.Entry e : this.entries) {
         int h = e.height();
         if (y >= ry && y < ry + h) {
            return e.group();
         }
         ry += h;
      }
      return null;
   }

   public boolean mouseScrolled(double mouseX, double mouseY, double scrollY) {
      if (Popups.mouseScrolled(mouseX, mouseY, scrollY)) {
         return true;
      }

      if (this.settings.isOpen()) {
         return this.settings.mouseScrolled();
      }

      double scrollX = 0.0;
      if (this.box == null) {
         return super.mouseScrolled(mouseX, mouseY, scrollY);
      }

      int x = Mth.floor(mouseX) - this.leftPos;
      int y = Mth.floor(mouseY) - this.topPos;
      if (x >= 0 && x < this.gridX - 6 && y >= 0 && y < this.imageHeight) {
         this.sideTarget -= (float)scrollY * 20.0F * 2.0F;
         return true;
      }

      int max = this.maxScroll();
      if (max <= 0) {
         return false;
      }

      this.wheel = this.wheel + scrollY * Math.max(1, this.rows / 3);
      int whole = (int)this.wheel;
      this.wheel -= whole;
      this.scrollRow = Mth.clamp(this.scrollRow - whole, 0, max);
      this.sync(mouseX, mouseY);
      return true;
   }

   private int thumbH(int max) {
      int track = this.rows * this.cell;
      return Math.max(12, track * this.rows / (this.rows + max));
   }

   private void dragTo(int y) {
      int max = this.maxScroll();
      if (max > 0) {
         int track = this.rows * this.cell;
         int thumb = this.thumbH(max);
         float t = (y - 29 - thumb / 2.0F) / Math.max(1, track - thumb);
         this.scrollRow = Mth.clamp(Math.round(t * max), 0, max);
      }
   }

   public boolean keyPressed(int key, int scan, int modifiers) {
      if (Popups.keyPressed(key, scan, modifiers)) {
         return true;
      }

      if (this.settings.isOpen()) {
         return this.settings.keyPressed(key);
      }

      if (this.box == null) {
         return super.keyPressed(key, scan, modifiers);
      }

      if (this.dragTab != null && key == 256) {
         this.putBack();
         return true;
      }

      this.swallowChar = false;
      this.sync(this.pointerX(), this.pointerY());
         if (this.box.isVisible()) {
            if (key == 256 && searching()) {
               this.leaveSearch(false);
               return true;
            } else if (key == 265 || key == 264) {
               this.navigateHistory(key == 265);
               return true;
            } else {
               String before = this.box.getValue();
               if (key == 257 && searching()) {
                  this.rememberQuery();
               }

               boolean handled = super.keyPressed(key, scan, modifiers);
               if (!this.box.getValue().equals(before)) {
                  this.resetHistoryNavigation();
               }

               this.settle();
               this.reapplyFilter();
               return handled;
            }
         } else if (this.armed) {
            if (key == 256) {
               this.armed = false;
               return true;
            } else if (key == 265 || key == 264) {
               if (key == 265 && SearchHistory.size() > 0) {
                  this.startSearch();
                  this.navigateHistory(true);
               }

               return true;
            } else if (Screen.isPaste(key)) {
               this.startSearch();
               boolean handled = super.keyPressed(key, scan, modifiers);
               this.settle();
               this.reapplyFilter();
               return handled;
            } else {
               return true;
         }
      } else if (this.minecraft != null && this.minecraft.options.keyChat.matches(key, scan)) {
         this.armed = true;
         this.swallowChar = true;
         return true;
      } else {
         return super.keyPressed(key, scan, modifiers);
      }
   }

   public boolean keyReleased(int key, int scan, int modifiers) {
      if (this.settings.isOpen()) {
         return true;
      }

      this.swallowChar = false;
      return super.keyReleased(key, scan, modifiers);
   }

   public boolean charTyped(char character, int modifiers) {
      if (Popups.charTyped(character, modifiers)) {
         return true;
      }

      if (this.settings.isOpen()) {
         return true;
      }

      if (this.box != null && !this.swallowChar) {
         if (!this.box.isVisible()) {
            if (!this.armed || !SharedConstants.isAllowedChatCharacter(character)) {
               return false;
            }

            this.startSearch();
            if (!this.box.isVisible()) {
               return false;
            }
         }

         String before = this.box.getValue();
         boolean handled = super.charTyped(character, modifiers);
         if (!this.box.getValue().equals(before)) {
            this.resetHistoryNavigation();
         }

         this.settle();
         this.reapplyFilter();
         return handled;
      } else {
         return false;
      }
   }

   protected void slotClicked(@Nullable Slot slot, int slotId, int button, ClickType type) {
      if (this.box != null
         && this.aimed
         && slot != null
         && !inventoryTab()
         && !((ItemPickerMenu)this.menu).slots.isEmpty()
         && slot == ((ItemPickerMenu)this.menu).slots.get(0)) {
         this.remember(slot, type);
      }

      super.slotClicked(slot, slotId, button, type);
   }

   private void remember(Slot slot, ClickType type) {
      ItemStack stack = slot.getItem();
      if (!stack.isEmpty() && this.minecraft != null && this.minecraft.player != null && slot.mayPickup(this.minecraft.player)) {
         boolean empty = ((ItemPickerMenu)this.menu).getCarried().isEmpty();
         boolean taken = type == ClickType.SWAP || empty && (type == ClickType.PICKUP || type == ClickType.QUICK_MOVE || type == ClickType.CLONE);
         if (taken) {
            for (ItemStack known : RECENT) {
               if (ItemStack.isSameItemSameTags(known, stack)) {
                  return;
               }
            }

            RECENT.add(0, stack.copyWithCount(1));

            while (RECENT.size() > 24) {
               RECENT.remove(RECENT.size() - 1);
            }
         }
      }
   }

   private boolean inSidebar(int x, int y) {
      return x >= 6 && x < 6 + this.sideW && y >= 7 && y < this.imageHeight - 7 - CreativeLayout.FOOT_H;
   }

   private int rowTop(CreativeModeTab tab) {
      int ry = 7 - Math.round(this.side.get());

      for (CreativeInventoryScreen.Entry e : this.entries) {
         if (e.tab() == tab) {
            break;
         }

         ry += e.height();
      }

      return ry;
   }

   @Nullable
   CreativeModeTab tabAt(int x, int y) {
      if (!this.inSidebar(x, y)) {
         return null;
      }

      int ry = 7 - Math.round(this.side.get());

      for (CreativeInventoryScreen.Entry e : this.entries) {
         int h = e.height();
         if (y >= ry && y < ry + h) {
            return e.tab();
         }

         ry += h;
      }

      return null;
   }

   public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
      if (this.box == null) {
         super.render(g, mouseX, mouseY, partialTick);
      } else {
         boolean covered = Popups.any() || this.settings.isOpen();
         int pointX = covered ? -1 : mouseX;
         int pointY = covered ? -1 : mouseY;
         this.sync(pointX, pointY);
         this.frameX = pointX;
         this.frameY = pointY;
         this.framePartial = partialTick;
         ForgeCompat.beginOwnTooltip();
         this.rendering = true;
         Slot proxy = null;
         ItemStack held = null;
         if (this.aimed && !this.aimedStack.isEmpty()) {
            // The proxy slot's item is drawn by us with the cell scaling; keep the
            // vanilla slot renderer from also drawing it at the fixed 16 px size.
            proxy = this.proxySlot();
            if (proxy != null) {
               held = proxy.getItem();
               proxy.set(ItemStack.EMPTY);
            }
         }

         try {
            super.render(g, pointX, pointY, partialTick);
            // Vanilla EditBox always renders its text with a drop shadow. Redraw the active search
            // field without one so light themes stay crisp; the widget itself still owns input.
            this.redrawSearchField(g, pointX, pointY, covered);
            if (this.settings.isOpen()) {
               this.settings.render(g, this.font, mouseX, mouseY, this.width, this.height, this.cols, this.rows,
                     this.sidebarSettingWidth());
            } else if (((ItemPickerMenu)this.menu).getCarried().isEmpty()) {
               if (this.aimed && !this.aimedStack.isEmpty()) {
                  g.renderTooltip(this.font, this.getTooltipFromContainerItem(this.aimedStack),
                        this.aimedStack.getTooltipImage(), this.aimedStack, pointX, pointY);
               } else if (this.tip != null) {
                  g.renderTooltip(this.font, name(this.tip), pointX, pointY);
               } else if (this.extraTip != null) {
                  g.renderTooltip(this.font, this.extraTip, pointX, pointY);
               }
            }
         } finally {
            if (proxy != null) {
               proxy.set(held == null ? ItemStack.EMPTY : held);
            }

            this.rendering = this.widgetPass = false;
            ForgeCompat.endOwnTooltip();
         }
      }

      Popups.render(g, mouseX, mouseY, partialTick, this.width, this.height);
   }

   public void renderBackground(GuiGraphics g) {
      super.renderBackground(g);
      if (this.box != null) {
         this.paint(g, this.framePartial, this.frameX, this.frameY);
      }

      this.widgetPass = this.rendering && this.box != null;
   }

   protected void renderBg(GuiGraphics g, float partialTick, int mouseX, int mouseY) {
      ForgeCompat.ownBackground();
   }

   protected void renderLabels(GuiGraphics g, int mouseX, int mouseY) {
      this.widgetPass = false;
   }

   private void paint(GuiGraphics g, float partialTick, int mouseX, int mouseY) {
      CreativeInventoryScreen.Look look = CreativeInventoryScreen.Look.current();
      CreativeModeTab tab = current();
      int x = this.leftPos;
      int y = this.topPos;
      int w = this.imageWidth;
      int h = this.imageHeight;
      if (look.vanilla()) {
         UiDraw.vanillaPanel(g, x, y, w, h, true);
      } else {
         UiDraw.floatingPanel(g, x, y, w, h, 1.0F);
      }

      this.sidebar(g, look, tab, mouseX, mouseY);
      this.header(g, look, tab, mouseX, mouseY, partialTick);
      if (tab.getType() == Type.INVENTORY) {
         this.inventory(g, look, mouseX, mouseY);
      } else {
         this.grid(g, look);
      }

      this.dock(g, look, tab, mouseX, mouseY);
   }

   private static Component name(CreativeModeTab tab) {
      if (tab.getType() == Type.INVENTORY) {
         return Component.translatable("container.inventory");
      }
      // Some mods style their tab titles (for example "§lMT ..." makes the whole
      // title bold). Strip formatting so every sidebar/header label uses the same
      // weight and colour as the theme dictates.
      return Component.literal(ChatFormatting.stripFormatting(tab.getDisplayName().getString()));
   }

   private void sidebar(GuiGraphics g, CreativeInventoryScreen.Look look, CreativeModeTab open, int mouseX, int mouseY) {
      Theme t = Theme.current();
      Palette p = t.palette();
      int x = this.leftPos + 6;
      int top = this.topPos + 7;
      int viewH = this.sidebarViewHeight();
      boolean gripHover = this.sidebarGripAt(mouseX - this.leftPos, mouseY - this.topPos);
      if (gripHover || this.sideDragging) {
         UiDraw.rect(g, x + this.sideW + 3, top, 3, viewH, p.accent());
      } else {
         UiDraw.vline(g, x + this.sideW + 4, top, viewH, look.rule());
      }
      CreativeModeTab held = this.dragTab;
      if (held != null) {
         boolean there = false;

         for (CreativeInventoryScreen.Entry e : this.entries) {
            there |= e.tab() == held;
         }

         if (!there) {
            held = null;
            this.putBack();
         }
      }

      if (held != null) {
         this.carry(held, mouseX, mouseY);
         long now = Util.getMillis();
         float turn = this.atList(mouseX) ? (float)(160L * Math.min(50L, now - this.dragTurnMs)) / 1000.0F : 0.0F;
         this.dragTurnMs = now;
         if (mouseY < top + 12) {
            this.sideTarget -= turn;
         } else if (mouseY >= top + viewH - 12) {
            this.sideTarget += turn;
         }
      }

      int max = Math.max(0, this.sideH - viewH);
      this.sideTarget = Mth.clamp(this.sideTarget, 0.0F, max);
      this.side.set(this.sideTarget);
      int offset = Math.round(this.side.get());
      boolean over = held == null && mouseX >= x && mouseX < x + this.sideW && mouseY >= top && mouseY < top + viewH;
      CreativeModeTab back = open.getType() == Type.SEARCH ? fallback() : null;
      this.tip = null;
      this.extraTip = null;
      if (gripHover && held == null) {
         this.extraTip = Component.translatable("creativeinv.sidebar.resize");
      }
      UiDraw.scissor(g, x, top, this.sideW, viewH);
      int chosen = -1;
      int at = 0;

      for (CreativeInventoryScreen.Entry e : this.entries) {
         if (e.tab() == open) {
            chosen = at;
            break;
         }

         at += e.height();
      }

      if (chosen >= 0) {
         if (this.marked) {
            this.mark.set(chosen);
         } else {
            this.mark.snap(chosen);
         }

         int my = top - offset + Math.round(this.mark.get());
         if (open != held) {
            if (look.vanilla()) {
               g.fill(x, my, x + this.sideW, my + 20, p.surfaceActive());
               UiDraw.outline(g, x, my, this.sideW, 20, p.borderStrong(), 0);
            } else {
               UiDraw.pixelRound(g, x, my, this.sideW, 20, p.surfaceActive(), t.radius());
               UiDraw.rect(g, x, my + 3, 2, 14, p.accent());
            }
         }
      }

      this.marked = chosen >= 0;
      int ry = top - offset;

      for (CreativeInventoryScreen.Entry e : this.entries) {
         int h = e.height();
         if (ry + h > top && ry < top + viewH) {
            CreativeModeTab tab = e.tab();
            if (tab == null) {
               if (e.caption() != null) {
                  if (this.sideCollapsed) {
                     UiDraw.rect(g, x + 4, ry + 6, this.sideW - 8, 1, look.rule());
                  } else {
                     g.drawString(this.font, UiDraw.truncate(e.caption(), this.sideW - 8), x + 4, ry + 4, look.dim(), look.shadow());
                  }
               }
            } else if (tab == held) {
               if (look.vanilla()) {
                  g.fill(x, ry, x + this.sideW, ry + 20, p.surfaceHover());
               } else {
                  UiDraw.pixelRound(g, x, ry, this.sideW, 20, Colors.withAlpha(p.surfaceHover(), 128), t.radius());
               }
            } else {
               boolean sel = tab == open;
               boolean hov = over && mouseY >= ry && mouseY < ry + 20;
               if (!sel && (hov || tab == back)) {
                  if (look.vanilla()) {
                     g.fill(x, ry, x + this.sideW, ry + 20, tab == back ? p.surfaceActive() : p.surfaceHover());
                  } else {
                     UiDraw.pixelRound(g, x, ry, this.sideW, 20, tab == back ? p.surfaceActive() : p.surfaceHover(), t.radius());
                  }
               }

               g.renderItem(tab.getIconItem(), x + 4, ry + 2);
               if (this.sideCollapsed) {
                  if (hov) {
                     this.tip = tab;
                  }
               } else {
                  Component label = e.modRow() && e.caption() != null ? e.caption() : name(tab);
                  int room = this.sideW - 23 - 4;
                  g.drawString(
                      this.font, UiDraw.truncate(label, room), x + 23, UiDraw.textY(ry, 20), !sel && !hov ? look.muted() : look.text(), look.shadow()
                  );
                  if (hov) {
                     Component page = name(tab);
                     if (!label.getString().equals(page.getString()) || this.font.width(label) > room) {
                        this.tip = tab;
                     }
                  }
               }
            }
         }

         ry += h;
      }

      UiDraw.unscissor(g);
      if (max > 0 && !look.vanilla()) {
         int ground = t.panel(p.bg());
         int clear = ground & 16777215;
         if (offset > 0) {
            g.fillGradient(x, top, x + this.sideW, top + 12, 300, ground, clear);
         }

         if (offset < max) {
            g.fillGradient(x, top + viewH - 12, x + this.sideW, top + viewH, 300, clear, ground);
         }
      }

      if (max > 0) {
         int thumb = Math.max(12, viewH * viewH / this.sideH);
         int ty = top + Math.round((viewH - thumb) * ((float)offset / max));
         UiDraw.rect(g, x + this.sideW + 1, ty, 2, thumb, p.borderStrong());
      }

      int sy = this.topPos + this.imageHeight - 7 - CreativeLayout.FOOT_H;
      if (offset >= max) {
         UiDraw.hline(g, x, sy - 1, this.sideW, look.rule());
      }
      boolean settingsHover = mouseX >= x && mouseX < x + this.sideW && mouseY >= sy && mouseY < sy + CreativeLayout.FOOT_H;
      if (settingsHover) {
         if (look.vanilla()) {
            g.fill(x, sy, x + this.sideW, sy + CreativeLayout.FOOT_H, p.surfaceHover());
         } else {
            UiDraw.pixelRound(g, x, sy, this.sideW, CreativeLayout.FOOT_H, p.surfaceHover(), t.radius());
         }
      }

      // Keep the original 12 px gear but center it in the 16 px icon column and the 20 px row,
      // matching the page-tab icons (x + 4 + 8, rowTop + 2 + 8).
      Icons.draw(g, Icon.SETTINGS, x + 6, sy + 4, 12, settingsHover ? look.text() : look.muted());
      if (this.sideCollapsed) {
         if (settingsHover) {
            this.extraTip = Component.translatable("creativeinv.sidebar.settings");
         }
      } else {
         g.drawString(this.font,
               UiDraw.truncate(Component.translatable("creativeinv.sidebar.settings"), this.sideW - 23 - 4),
               x + 23, UiDraw.textY(sy, CreativeLayout.FOOT_H), settingsHover ? look.text() : look.muted(), look.shadow());
      }

      if (held != null) {
         this.carriedRow(g, look, held, held == open, x, Mth.clamp(mouseY - this.pressInRow, top, top + viewH - 20));
      }
   }

   private void carriedRow(GuiGraphics g, CreativeInventoryScreen.Look look, CreativeModeTab tab, boolean open, int x, int y) {
      Theme t = Theme.current();
      Palette p = t.palette();
      g.pose().pushPose();
      g.pose().translate(0.0F, 0.0F, 350.0F);
      if (look.vanilla()) {
         g.fill(x, y, x + this.sideW, y + 20, p.surfaceActive());
         UiDraw.outline(g, x, y, this.sideW, 20, p.borderStrong(), 0);
      } else {
         UiDraw.pixelRound(g, x, y + 2, this.sideW, 20, p.shadow(), t.radius());
         UiDraw.pixelRound(g, x, y, this.sideW, 20, p.surfaceActive(), t.radius());
         UiDraw.outline(g, x, y, this.sideW, 20, p.borderStrong(), t.radius());
         if (open) {
            UiDraw.rect(g, x, y + 3, 2, 14, p.accent());
         }
      }

      g.renderItem(tab.getIconItem(), x + 4, y + 2);
      if (!this.sideCollapsed) {
         g.drawString(this.font, UiDraw.truncate(name(tab), this.sideW - 23 - 4), x + 23, UiDraw.textY(y, 20), look.text(), look.shadow());
      }
      g.pose().popPose();
   }

   private void header(GuiGraphics g, CreativeInventoryScreen.Look look, CreativeModeTab tab, int mouseX, int mouseY, float partialTick) {
      EditBox field = this.box;
      if (field != null) {
         int x = this.leftPos;
         int y = this.topPos;
         int textY = y + 7 + 4;
         Component title = name(tab);
         int fbx = x + this.foldX();
         int fby = y + this.foldY();
         boolean foldHover = mouseX >= fbx - 1 && mouseX < fbx + 13 && mouseY >= fby - 1 && mouseY < fby + 13;
         if (foldHover) {
            if (look.vanilla()) {
               g.fill(fbx, fby, fbx + 12, fby + 12, Theme.current().palette().surfaceHover());
            } else {
               // Square highlight: the fold button sits inline with the title text.
               UiDraw.rect(g, fbx, fby, 12, 12, Theme.current().palette().surfaceHover());
            }
         }

         Icons.draw(g, this.sideCollapsed ? Icon.ARROW_RIGHT : Icon.ARROW_LEFT, fbx + 2, fby + 2, 8,
               foldHover ? look.text() : look.dim());
         int titleX = this.gridX + 16;
         int titleRoom = this.fieldX - 8 - titleX;
         g.drawString(this.font, UiDraw.truncate(title, titleRoom), x + titleX, textY, look.text(), look.shadow());
         Component line = this.line(tab);
         if (line != null) {
            int used = Math.min(this.font.width(title), titleRoom) + 8;
            int room = titleRoom - used;
            if (this.font.width(line) <= room) {
               g.drawString(this.font, line, x + titleX + used, textY, look.dim(), look.shadow());
            } else if (room >= 60) {
               g.drawString(this.font, UiDraw.truncate(line, room), x + titleX + used, textY, look.dim(), look.shadow());
            }
         }

         int fx = x + this.fieldX;
         int fy = y + 7;
         boolean live = field.isVisible();
         boolean focused = live ? field.isFocused() : this.armed;
         boolean hovered = this.inField(mouseX - x, mouseY - y);
         if (look.vanilla()) {
            Palette p = Theme.current().palette();
            int fill = focused ? Colors.lerp(p.bg2(), -1, 0.35F) : p.bg2();
            g.fill(fx, fy, fx + this.fieldW, fy + 16, fill);
            UiDraw.outline(g, fx, fy, this.fieldW, 16, focused ? p.accent() : p.borderStrong(), 0);
         } else {
            ReskinDraw.textField(g, fx, fy, this.fieldW, 16, focused, hovered ? 1.0F : 0.0F, true);
         }

      Icons.draw(g, Icon.SEARCH, fx + 4, fy + 4, 8, focused ? look.text() : look.dim());
      if (live) {
         // The EditBox is a screen child and renders itself after paint; redrawSearchField()
         // replaces that shadowed pass with a theme-consistent one.
      } else if (this.armed) {
            if (Util.getMillis() / 300L % 2L == 0L) {
               g.drawString(this.font, "_", fx + 15, textY, look.text(), look.shadow());
            }
         } else {
            g.drawString(
               this.font, UiDraw.truncate(Component.translatable("gui.recipebook.search_hint"), this.fieldW - 20), fx + 15, textY, look.muted(), look.shadow()
            );
         }
      }
   }

   private void redrawSearchField(GuiGraphics g, int mouseX, int mouseY, boolean covered) {
      EditBox field = this.box;
      if (field == null || !field.isVisible()) {
         return;
      }

      CreativeInventoryScreen.Look look = CreativeInventoryScreen.Look.current();
      int fx = this.leftPos + this.fieldX;
      int fy = this.topPos + 7;
      boolean focused = field.isFocused();
      boolean hovered = !covered && this.inField(mouseX - this.leftPos, mouseY - this.topPos);
      if (look.vanilla()) {
         Palette p = Theme.current().palette();
         int fill = focused ? Colors.lerp(p.bg2(), -1, 0.35F) : p.bg2();
         g.fill(fx, fy, fx + this.fieldW, fy + 16, fill);
         UiDraw.outline(g, fx, fy, this.fieldW, 16, focused ? p.accent() : p.borderStrong(), 0);
      } else {
         ReskinDraw.textField(g, fx, fy, this.fieldW, 16, focused, hovered ? 1.0F : 0.0F, true);
      }

      Icons.draw(g, Icon.SEARCH, fx + 4, fy + 4, 8, focused ? look.text() : look.dim());
      String value = field.getValue();
      int displayPos = Math.max(0, Math.min(CreativeAccess.editBoxDisplayPos(field), value.length()));
      String shown = this.font.plainSubstrByWidth(value.substring(displayPos), field.getInnerWidth());
      int shownLen = shown.length();
      int cursor = field.getCursorPosition();
      int highlight = CreativeAccess.editBoxHighlightPos(field);
      int selStart = Math.max(0, Math.min(Math.min(cursor, highlight) - displayPos, shownLen));
      int selEnd = Math.max(0, Math.min(Math.max(cursor, highlight) - displayPos, shownLen));
      int bx = field.getX();
      int by = field.getY();
      if (selEnd > selStart) {
         int x1 = bx + this.font.width(shown.substring(0, selStart));
         int x2 = bx + this.font.width(shown.substring(0, selEnd));
         g.fill(RenderType.guiTextHighlight(), x1, by - 1, x2, by + 10, -16776961);
      }

      g.drawString(this.font, shown, bx, by, look.text(), false);
      if (focused && Util.getMillis() / 300L % 2L == 0L) {
         int caret = Math.max(0, Math.min(cursor - displayPos, shownLen));
         int cx = bx + this.font.width(shown.substring(0, caret));
         g.fill(cx, by - 1, cx + 1, by + 10, -3092272);
      }
   }

   @Nullable
   private Component line(CreativeModeTab tab) {
      return switch (tab.getType()) {
         case INVENTORY -> null;
         case HOTBAR -> this.minecraft == null
            ? null
            : Component.translatable("inventory.hotbarInfo", new Object[]{this.minecraft.options.keySaveHotbarActivator.getTranslatedKeyMessage(), Component.literal("1-9")});
         default -> {
            int n = ((ItemPickerMenu)this.menu).items.size();
            yield Component.translatable(n == 1 ? "creativeinv.menu.creative.item" : "creativeinv.menu.creative.items", new Object[]{n});
         }
      };
   }

    private static void well(GuiGraphics g, int x, int y) {
       well(g, x, y, false);
    }

    private static void well(GuiGraphics g, int x, int y, boolean alternate) {
       ReskinDraw.containerSlot(g, x, y, alternate);
    }

    private static void well(GuiGraphics g, int x, int y, float scale, boolean alternate) {
       if (scale == 1.0F) {
          well(g, x, y, alternate);
       } else {
          g.pose().pushPose();
          g.pose().translate((float)x, (float)y, 0.0F);
          g.pose().scale(scale, scale, 1.0F);
          well(g, 0, 0, alternate);
          g.pose().popPose();
       }
    }

    /** Draws the themed hover fill; bordered styles keep their 1px slot frame visible. */
    private static void highlight(GuiGraphics g, int x, int y, int cell, GridStyle style) {
       SlotHighlight.Box box = SlotHighlight.highlightBox(style);
       int color = Theme.current().slots().highlight();
       if (cell == SlotHighlight.SLOT) {
          g.fill(x + box.x(), y + box.y(), x + box.x() + box.width(), y + box.y() + box.height(), color);
       } else {
          float scale = cell / (float)SlotHighlight.SLOT;
          g.pose().pushPose();
          g.pose().translate((float)x, (float)y, 0.0F);
          g.pose().scale(scale, scale, 1.0F);
          g.fill(box.x(), box.y(), box.x() + box.width(), box.y() + box.height(), color);
          g.pose().popPose();
       }
    }

    private void item(ItemStack stack, int cellX, int cellY) {
      if (!stack.isEmpty()) {
         this.batch.add(stack, cellX + 1, cellY + 1);
      }
   }

   private void grid(GuiGraphics g, CreativeInventoryScreen.Look look) {
      int across = this.gridCols();
      int gx = this.leftPos + this.gridLeft();
      int gy = this.topPos + 29;
      int cell = this.cell;
      float scale = cell / 18.0F;
      SlotStyle slots = Theme.current().slots();
      g.drawManaged(() -> {
         if (Theme.current().gridStyle() == GridStyle.CHECKER) {
            UiDraw.outline(g, gx - 1, gy - 1, across * cell + 2, this.rows * cell + 2, slots.border(), 0);
         }

         for (int r = 0; r < this.rows; r++) {
            for (int c = 0; c < across; c++) {
               well(g, gx + c * cell, gy + r * cell, scale, ((c + r) & 1) != 0);
            }
         }

         if (Theme.current().gridStyle() == GridStyle.SOLID) {
            if (scale == 1.0F) {
               ReskinDraw.solidBlockEdges(g, gx, gy, across * 18, this.rows * 18);
            } else {
               g.pose().pushPose();
               g.pose().translate((float)gx, (float)gy, 0.0F);
               g.pose().scale(scale, scale, 1.0F);
               ReskinDraw.solidBlockEdges(g, 0, 0, across * 18, this.rows * 18);
               g.pose().popPose();
            }
         }

         if (this.aimed && this.aimGrid) {
            int hx = this.leftPos + this.aimX;
            int hy = this.topPos + this.aimY;
            highlight(g, hx, hy, cell, Theme.current().gridStyle());
         }
      });
      List<ItemStack> items = ((ItemPickerMenu)this.menu).items;

      for (int r = 0; r < this.rows; r++) {
         for (int c = 0; c < across; c++) {
            int i = (this.scrollRow + r) * across + c;
            if (i >= items.size()) {
               break;
            }

            ItemStack stack = items.get(i);
            if (!stack.isEmpty()) {
               this.batch.add(stack, gx + c * cell + scale, gy + r * cell + scale, scale);
            }
         }
      }

      this.batch.draw(g, this.font);
      int max = this.maxScroll();
      if (max > 0) {
         int bx = this.leftPos + this.barX;
         int track = this.rows * cell;
         int thumb = this.thumbH(max);
         int ty = gy + Math.round((track - thumb) * ((float)this.scrollRow / max));
         Palette p = Theme.current().palette();
         if (look.vanilla()) {
            g.fill(bx, gy, bx + 4, gy + track, Colors.withAlpha(p.borderStrong(), 60));
            g.fill(bx, ty, bx + 4, ty + thumb, this.grabbed ? p.text() : p.borderStrong());
         } else {
            UiDraw.pixelRound(g, bx, gy, 4, track, Colors.withAlpha(p.surface(), 128), 1);
            UiDraw.pixelRound(g, bx, ty, 4, thumb, this.grabbed ? p.textDim() : p.borderStrong(), 1);
         }
      }
   }

   private void inventory(GuiGraphics g, CreativeInventoryScreen.Look look, int mouseX, int mouseY) {
      int x = this.leftPos;
      int y = this.topPos;
      boolean checker = Theme.current().gridStyle() == GridStyle.CHECKER;
      boolean solid = Theme.current().gridStyle() == GridStyle.SOLID;
      int border = Theme.current().slots().border();
      g.drawManaged(() -> {
         if (checker) {
            outlineArmor(g, x, y, border);
         }

         for (int i = 0; i < 4; i++) {
             well(g, x + this.armX[i], y + this.armY[i], (i & 1) != 0);
         }

         if (checker) {
            UiDraw.outline(g, x + this.offX - 1, y + this.offY - 1, 20, 20, border, 0);
            UiDraw.outline(g, x + this.binX - 1, y + this.binY - 1, 20, 20, border, 0);
         }

          well(g, x + this.offX, y + this.offY);
          well(g, x + this.binX, y + this.binY);

         if (checker) {
            UiDraw.outline(g, x + this.midX - 1, y + this.mainY - 1, 9 * 18 + 2, 3 * 18 + 2, border, 0);
         }

         for (int i = 0; i < 27; i++) {
            int col = i % 9;
            int row = i / 9;
             well(g, x + this.midX + col * 18, y + this.mainY + row * 18, ((col + row) & 1) != 0);
         }

         if (solid) {
            for (int[] span : this.armorSpans()) {
               ReskinDraw.solidBlockEdges(g, x + span[0], y + span[1], span[2], span[3]);
            }
            ReskinDraw.solidBlockEdges(g, x + this.offX, y + this.offY, 18, 18);
            ReskinDraw.solidBlockEdges(g, x + this.binX, y + this.binY, 18, 18);
            ReskinDraw.solidBlockEdges(g, x + this.midX, y + this.mainY, 9 * 18, 3 * 18);
         }
      });
      Icons.draw(g, Icon.TRASH, x + this.binX + 3, y + this.binY + 3, 12, look.dim());
      if (this.figH > 0 && this.minecraft != null && this.minecraft.player != null) {
         int fx = x + this.figX;
         int fy = y + this.figY;
         if (look.vanilla()) {
            Palette p = Theme.current().palette();
            g.fill(fx, fy, fx + this.figW, fy + this.figH, p.bg2());
            UiDraw.outline(g, fx, fy, this.figW, this.figH, p.borderStrong(), 0);
         } else {
            ReskinDraw.containerInset(g, fx, fy, this.figW, this.figH);
         }

         int scale = Math.max(8, Math.min(Math.round(this.figH * 0.46F), Math.round(this.figW * 0.62F)));
         float cx = fx + this.figW / 2.0F;
         float cy = fy + this.figH / 2.0F;
         int feetY = Math.round(cy + scale * (this.minecraft.player.getBbHeight() / 2.0F + 0.0625F));
         UiDraw.scissor(g, fx + 1, fy + 1, this.figW - 2, this.figH - 2);

         try {
            InventoryScreen.renderEntityInInventoryFollowsMouse(g, Math.round(cx), feetY, scale, cx - mouseX, cy - mouseY, this.minecraft.player);
         } finally {
            UiDraw.unscissor(g);
         }
      }
   }

   /** Contiguous armor-slot blocks in screen-local coordinates, used by outlines and solid edges. */
   private List<int[]> armorSpans() {
      List<int[]> spans = new ArrayList<>(4);
      boolean sameRow = true;
      for (int i = 1; i < 4; i++) {
         sameRow &= this.armY[i] == this.armY[0];
      }
      if (sameRow) {
         spans.add(new int[]{this.armX[0], this.armY[0], 4 * 18, 18});
         return spans;
      }
      boolean[] group = new boolean[4];
      for (int i = 0; i < 4; i++) {
         if (group[i]) {
            continue;
         }
         int minY = this.armY[i];
         int maxY = this.armY[i];
         for (int j = i; j < 4; j++) {
            if (this.armX[j] == this.armX[i]) {
               group[j] = true;
               minY = Math.min(minY, this.armY[j]);
               maxY = Math.max(maxY, this.armY[j]);
            }
         }
         spans.add(new int[]{this.armX[i], minY, 18, maxY - minY + 18});
      }
      return spans;
   }

   private void outlineArmor(GuiGraphics g, int x, int y, int border) {
      for (int[] span : this.armorSpans()) {
         UiDraw.outline(g, x + span[0] - 1, y + span[1] - 1, span[2] + 2, span[3] + 2, border, 0);
      }
   }

    private void dock(GuiGraphics g, CreativeInventoryScreen.Look look, CreativeModeTab tab, int mouseX, int mouseY) {
      boolean inventory = tab.getType() == Type.INVENTORY;
      int x = this.leftPos;
      int y = this.topPos + this.hotbarY;
      int hx = x + (inventory ? this.midX : this.hotbarX);
      boolean checker = Theme.current().gridStyle() == GridStyle.CHECKER;
      int border = Theme.current().slots().border();
      int hotbarHover = inventory ? -1 : SlotHighlight.hotbarColumn(mouseX, mouseY, hx, y);
      g.drawString(this.font, Component.translatable("creativeinv.menu.creative.hotbar"), hx, y - 11, look.dim(), look.shadow());
      g.drawManaged(() -> {
         if (checker) {
            UiDraw.outline(g, hx - 1, y - 1, 9 * 18 + 2, 20, border, 0);
         }

         for (int cx = 0; cx < SlotHighlight.HOTBAR_SLOTS; cx++) {
             well(g, hx + cx * 18, y, (cx & 1) != 0);
         }

         ReskinDraw.solidBlockEdges(g, hx, y, 9 * 18, 18);

         if (hotbarHover >= 0) {
            int hxp = hx + hotbarHover * SlotHighlight.SLOT;
            highlight(g, hxp, y, SlotHighlight.SLOT, Theme.current().gridStyle());
         }
      });
      if (this.recentN > 0 && !inventory) {
         g.drawString(this.font, Component.translatable("creativeinv.menu.creative.recent"), x + this.recentX, y - 11, look.dim(), look.shadow());
         g.drawManaged(() -> {
            if (checker) {
               UiDraw.outline(g, x + this.recentX - 1, y - 1, this.recentN * 18 + 2, 20, border, 0);
            }

             for (int cx = 0; cx < this.recentN; cx++) {
                 well(g, x + this.recentX + cx * 18, y, (cx & 1) != 0);
             }

             ReskinDraw.solidBlockEdges(g, x + this.recentX, y, this.recentN * 18, 18);

             if (this.aimed && !this.aimGrid) {
               int ax = this.leftPos + this.aimX;
               int hy = this.topPos + this.aimY;
               highlight(g, ax, hy, SlotHighlight.SLOT, Theme.current().gridStyle());
            }
         });

         for (int c = 0; c < this.recentN && c < RECENT.size(); c++) {
            this.item(RECENT.get(c), x + this.recentX + c * 18, y);
         }

         this.batch.draw(g, this.font);
      }
   }

   private record Entry(@Nullable CreativeModeTab tab, @Nullable Component caption, @Nullable String group, boolean modRow) {
      int height() {
         return this.tab == null ? 14 : 20;
      }
   }

   private record Look(boolean vanilla, boolean shadow, int text, int muted, int dim, int rule) {
      static CreativeInventoryScreen.Look current() {
         Theme t = Theme.current();
         Palette p = t.palette();
         return new CreativeInventoryScreen.Look(t.isVanilla(), t.textShadow(), p.text(), p.textMuted(), p.textDim(), p.border());
      }
   }
}
