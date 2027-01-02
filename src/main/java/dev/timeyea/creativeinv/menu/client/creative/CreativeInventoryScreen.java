package dev.timeyea.creativeinv.menu.client.creative;

import dev.timeyea.creativeinv.core.gfx.Anim;
import dev.timeyea.creativeinv.core.gfx.DragFeedback;
import dev.timeyea.creativeinv.core.gfx.Ease;
import dev.timeyea.creativeinv.core.gfx.Icon;
import dev.timeyea.creativeinv.core.gfx.Icons;
import dev.timeyea.creativeinv.core.gfx.ItemBatch;
import dev.timeyea.creativeinv.core.gfx.ScrollbarGeometry;
import dev.timeyea.creativeinv.core.gfx.ScrollbarPainter;
import dev.timeyea.creativeinv.core.gfx.SmoothCorners;
import dev.timeyea.creativeinv.core.gfx.ThemeTextures;
import dev.timeyea.creativeinv.core.gfx.UiDraw;
import dev.timeyea.creativeinv.core.CreativeAccess;
import dev.timeyea.creativeinv.core.ModContext;
import dev.timeyea.creativeinv.core.Perf;
import dev.timeyea.creativeinv.compat.ForgeCompat;
import dev.timeyea.creativeinv.compat.ImBlockerFocus;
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
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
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
import static dev.timeyea.creativeinv.menu.client.creative.CreativeRender.highlight;
import static dev.timeyea.creativeinv.menu.client.creative.CreativeRender.name;
import static dev.timeyea.creativeinv.menu.client.creative.CreativeRender.well;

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
   private static final Component HOTBAR_LABEL = Component.translatable("creativeinv.menu.creative.hotbar");
   private static final Component RECENT_LABEL = Component.translatable("creativeinv.menu.creative.recent");
   private static final Component SETTINGS_LABEL = Component.translatable("creativeinv.sidebar.settings");
   private static final Component SEARCH_HINT = Component.translatable("gui.recipebook.search_hint");
   private static final Component HOTBAR_SLOTS = Component.literal("1-9");
   @Nullable
   private static CreativeModeTab lastTab;
   private static final List<ItemStack> RECENT = new ArrayList<>();
   private static WeakReference<Object> recentWorld = new WeakReference<>(null);
   @Nullable
   private static Method sortedTabs;
   private static boolean sortedLooked;
   private static long sidebarCacheEpoch = 1L;
   @Nullable
   private static SidebarSnapshot cachedSidebar;
   private static List<CreativeModeTab> cacheShownTabs = List.of();
   private static List<ModGroupDef> cacheDefs = List.of();
   private static List<String> cacheTabOrder = List.of();
   private static List<String> cacheModOrder = List.of();
   private long appliedSidebarEpoch;
   private int sideW;
   private int collapsedSideW;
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
   private List<int[]> cachedArmorSpans = List.of();
   @Nullable
   private EditBox box;
   private final ImBlockerFocus.Handle searchIme;
   private boolean opened;
   private boolean swallowChar;
   private boolean pressed;
   @Nullable
   private CreativeModeTab pressTab;
   private double pressY;
   @Nullable
   private CreativeModeTab dragTab;
   private List<CreativeModeTab> dragFrom = List.of();
   private List<ModSidebarDrag.Row> dragRows = List.of();
   private List<String> dragGroupOrder = List.of();
   private int dragRowsVersion = -1;
   @Nullable
   private CreativeModeTab dragHome;
   @Nullable
   private CreativeModeTab dragBefore;
   private int dragLineY = -1;
   private long dragTurnMs;
   private boolean menuPress;
   @Nullable
   private CreativeModeTab offered;
   private boolean taken;
   private final List<SidebarEntry> entries = new ArrayList<>();
   private final Map<Component, Component> styledCaptions = new IdentityHashMap<>();
   private final Map<CreativeModeTab, Component> tabNames = new IdentityHashMap<>();
   private int entriesVersion;
   private final Map<String, Component> groupLabels = new HashMap<>();
   private Map<String, Component> defaultLabels = Map.of();
   private List<CreativeModeTab> listed = List.of();
   private List<CreativeModeTab> registryTabs = List.of();
   private List<String> registryTabIds = List.of();
   @Nullable
   private CreativeModeTab listedInventory;
   @Nullable
   private CreativeModeTab listedHotbars;
   private ModGroupResolver.Result groupResult = new ModGroupResolver.Result(List.of(), Map.of(), List.of());
   private ModCatalog.Model shownModel = new ModCatalog.Model(ModGroupLayout.EMPTY, List.of());
   private ModGroupLayout.Layout shownLayout = ModGroupLayout.EMPTY;
   private int[] entryTops = new int[]{0};
   @Nullable
   private String entryFirstGroup;
   private final Map<CreativeModeTab, Integer> entryTopsByTab = new IdentityHashMap<>();
   private int sideH;
   private float sideTarget;
   private final Anim side = new Anim(0.0F, 220, Ease.OUT_CUBIC);
   private final Anim mark = new Anim(0.0F, 160, Ease.OUT_CUBIC);
   private boolean marked;
   @Nullable
   private CreativeModeTab tip;
   private int scrollRow;
   private double wheel;
   @Nullable
   private Component lineCount;
   private int lineCountN = -1;
   private boolean grabbed;
   @Nullable
   private CreativeModeTab shownTab;
   private String shownQuery = "";
   @Nullable
   private Collection<ItemStack> filteredSource;
   @Nullable
   private String filteredQuery;
   private int filteredGeneration = -1;
   private int tabCheckTicks;
   private int sourceCheckTicks;
   private int pendingFilterTicks;
   private int layoutVersion;
   private int placedLayoutVersion = -1;
   private long perfFrames;
   private long perfRenderNanos;
   private long perfMaxNanos;
   private long perfSmoothDraws;
   private boolean placedInventoryTab;
   @Nullable
   private Inventory placedSlotInventory;
   @Nullable
   private Container placedSlotPicker;
   @Nullable
   private List<Slot> placedSlotList;
   private int placedSlotCount = -1;
   @Nullable
   private Slot placedFirstSlot;
   @Nullable
   private Slot placedLastSlot;
   @Nullable
   private EditBox placedBox;
   private int placedBoxColor = Integer.MIN_VALUE;
   @Nullable
   private SearchTextLayout searchTextLayout;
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
   @Nullable
   private ItemStack tooltipCacheStack;
   private List<Component> tooltipCacheLines = List.of();
   private long tooltipCacheMs;
   private boolean aimGrid;
   private boolean sideScrollDragging;
   private int sideScrollGrab;
   private boolean layoutDirty;
   private final CreativeSettingsPanel settings = new CreativeSettingsPanel(this::requestLayoutChange, this::onSettingsClosed);
   @Nullable
   private Component extraTip;

   public CreativeInventoryScreen(LocalPlayer player, FeatureFlagSet features, boolean operatorTab) {
      super(player, features, operatorTab);
      this.searchIme = ImBlockerFocus.attach(new ImBlockerFocus.Target() {
         @Override
         public boolean isRenderable() {
            return CreativeInventoryScreen.this.searchImeActive();
         }

         @Override
         public double x() {
            return CreativeInventoryScreen.this.leftPos + CreativeInventoryScreen.this.fieldX;
         }

         @Override
         public double y() {
            return CreativeInventoryScreen.this.topPos + 7;
         }

         @Override
         public double width() {
            return CreativeInventoryScreen.this.fieldW;
         }

         @Override
         public double height() {
            return 16.0;
         }

         @Override
         public double caretX() {
            CreativeInventoryScreen self = CreativeInventoryScreen.this;
            double caret = 15.0;
            if (self.box != null && self.font != null) {
               caret += self.font.width(self.box.getValue());
            }
            return Math.max(0.0, Math.min(caret, self.fieldW - 4.0));
         }

         @Override
         public double caretY() {
            return 4.0;
         }

         @Override
         public int fontHeight() {
            return CreativeInventoryScreen.this.font != null ? CreativeInventoryScreen.this.font.lineHeight : 9;
         }
      });
   }

   @Override
   public void removed() {
      this.searchIme.blur();
      this.cancelSidebarScrollDrag();
      this.rememberQuery();
      this.settings.close();
      Popups.closeAll();
      CreativeConfig.flush();
      CreativeGroupsConfig.flush();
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
      return this.leftPos + this.gridX + 16 + this.font.width(this.tabName(current())) + 8;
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

   /** Reuses the hovered stack's tooltip lines briefly so per-frame rendering stays cheap. */
   private List<Component> aimedTooltipLines() {
      long now = Util.getMillis();
      if (this.tooltipCacheStack == this.aimedStack && now - this.tooltipCacheMs < 250L) {
         return this.tooltipCacheLines;
      }
      this.tooltipCacheLines = this.getTooltipFromContainerItem(this.aimedStack);
      this.tooltipCacheStack = this.aimedStack;
      this.tooltipCacheMs = now;
      return this.tooltipCacheLines;
   }

   protected void init() {
      long initStart = Perf.enabled() ? Perf.now() : 0L;
      this.cancelSidebarScrollDrag();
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

            this.unfocusSearch(current());

            this.filteredSource = null;
            this.filteredQuery = null;
            this.filteredGeneration = -1;
            this.tabCheckTicks = 0;
            this.sourceCheckTicks = 0;
            this.pendingFilterTicks = 0;
            this.listTabs();
            if (this.dragTab == null) {
               this.reveal();
            }

            this.placeSlots();
            this.placeBox();
            ThemeTextures.prewarm(Theme.current());
            SmoothCorners.prewarm();
            this.resetHistoryNavigation();
            this.reapplyFilter();
         }
      } else {
         super.init();
      }
      if (initStart != 0L) {
         Perf.log("init: {} ms ({})", String.format(Locale.ROOT, "%.2f", Perf.msSince(initStart)),
               this.opened ? "re-init" : "first open");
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
      this.layoutVersion++;
      int sidebarWidth = CreativeConfig.sidebarWidth();
      CreativeLayout layout = CreativeLayout.compute(this.width, this.height,
            new CreativeLayout.Settings(CreativeConfig.cellSize(), sidebarWidth, CreativeConfig.sidebarCollapsed(),
                  CreativeConfig.panelSize(), CreativeConfig.panelCols(), CreativeConfig.panelRows()));
      this.collapsedSideW = CreativeLayout.compute(this.width, this.height,
            new CreativeLayout.Settings(CreativeConfig.cellSize(), sidebarWidth, false,
                  CreativeConfig.panelSize(), CreativeConfig.panelCols(), CreativeConfig.panelRows())).sideW;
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
      this.cachedArmorSpans = this.computeArmorSpans();
      this.imageWidth = layout.imageWidth;
      this.imageHeight = layout.imageHeight;
   }

   private void listTabs() {
      long rebuildStart = Perf.enabled() ? Perf.now() : 0L;
      List<CreativeModeTab> shown = CreativeModeTabs.tabs();
      if (this.appliedSidebarEpoch != sidebarCacheEpoch) {
         this.appliedSidebarEpoch = sidebarCacheEpoch;
         this.listed = List.of();
      }
      if (!shown.equals(this.listed)) {
         List<CreativeModeTab> registryTabs = new ArrayList<>();
         List<String> registryIds = new ArrayList<>();
         Map<String, List<CreativeModeTab>> byNamespace = new LinkedHashMap<>();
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
                  String tabId = TabOrder.id(tab);
                  if (tabId == null || tabId.isEmpty()) {
                     break;
                  }
                  registryTabs.add(tab);
                  registryIds.add(tabId);
                  byNamespace.computeIfAbsent(ModGroupDef.namespaceOf(tabId), k -> new ArrayList<>()).add(tab);
            }
         }
         Map<String, Component> defaultLabels = new LinkedHashMap<>();
         Map<String, String> defaultLabelText = new LinkedHashMap<>();
         for (Map.Entry<String, List<CreativeModeTab>> entry : byNamespace.entrySet()) {
            Component label = groupLabel(entry.getKey(), entry.getValue());
            defaultLabels.put(entry.getKey(), label);
            defaultLabelText.put(entry.getKey(), label.getString());
         }
         CreativeGroupsConfig.migrateLegacy(registryIds, defaultLabelText);
         List<ModGroupDef> defs = CreativeGroupsConfig.defs();
         List<String> tabOrder = TabOrder.stored();
         List<String> modOrder = CreativeConfig.modOrder();
         SidebarSnapshot cached = cachedSidebar;
         this.listed = shown;
         if (cached != null
               && shown.equals(cacheShownTabs)
               && defs.equals(cacheDefs)
               && tabOrder.equals(cacheTabOrder)
               && modOrder.equals(cacheModOrder)) {
            this.applySidebarSnapshot(cached);
            return;
         }

         this.registryTabs = List.copyOf(registryTabs);
         this.registryTabIds = List.copyOf(registryIds);
         this.listedInventory = inventory;
         this.listedHotbars = hotbars;
         this.defaultLabels = Map.copyOf(defaultLabels);
         this.rebuildEntries(defs, tabOrder, modOrder, true);
         cachedSidebar = new SidebarSnapshot(this.registryTabs, this.registryTabIds, this.listedInventory,
               this.listedHotbars, this.defaultLabels, this.groupResult, Map.copyOf(this.groupLabels),
               this.shownLayout, this.shownModel, List.copyOf(this.entries), this.sideH);
         cacheShownTabs = shown;
         cacheDefs = defs;
         cacheTabOrder = tabOrder;
         cacheModOrder = modOrder;
         if (rebuildStart != 0L) {
            Perf.log("sidebar rebuilt: {} entries in {} ms", this.entries.size(),
                  String.format(Locale.ROOT, "%.2f", Perf.msSince(rebuildStart)));
         }
      }
   }

   /** Drops the cached sidebar model, e.g. after a resource reload or a language change. */
   public static void invalidateSidebarCache() {
      cachedSidebar = null;
      cacheShownTabs = List.of();
      cacheDefs = List.of();
      cacheTabOrder = List.of();
      cacheModOrder = List.of();
      sidebarCacheEpoch++;
   }

   private void applySidebarSnapshot(SidebarSnapshot snapshot) {
      this.registryTabs = snapshot.registryTabs();
      this.registryTabIds = snapshot.registryTabIds();
      this.listedInventory = snapshot.inventory();
      this.listedHotbars = snapshot.hotbars();
      this.defaultLabels = snapshot.defaultLabels();
      this.groupResult = snapshot.groupResult();
      this.groupLabels.clear();
      this.groupLabels.putAll(snapshot.groupLabels());
      this.shownLayout = snapshot.shownLayout();
      this.shownModel = snapshot.shownModel();
      this.entries.clear();
      this.entries.addAll(snapshot.entries());
      this.styledCaptions.clear();
      this.tabNames.clear();
      this.entriesVersion++;
      this.indexEntries();
   }

   private record SidebarSnapshot(
         List<CreativeModeTab> registryTabs,
         List<String> registryTabIds,
         @Nullable CreativeModeTab inventory,
         @Nullable CreativeModeTab hotbars,
         Map<String, Component> defaultLabels,
         ModGroupResolver.Result groupResult,
         Map<String, Component> groupLabels,
         ModGroupLayout.Layout shownLayout,
         ModCatalog.Model shownModel,
         List<SidebarEntry> entries,
         int sideH) {
   }

   /**
    * Rebuilds the sidebar entries from the given group definitions, tab order and mod order.
    */
   private void rebuildEntries(List<ModGroupDef> defs, List<String> tabOrder, List<String> modOrder,
         boolean logWarnings) {
      this.entries.clear();
      this.styledCaptions.clear();
      this.tabNames.clear();
      this.groupLabels.clear();
      this.entriesVersion++;
      if (this.listedInventory != null) {
         this.entries.add(new SidebarEntry(this.listedInventory, null, null, false));
      }
      if (this.listedHotbars != null) {
         this.entries.add(new SidebarEntry(this.listedHotbars, null, null, false));
      }
      this.groupResult = ModGroupResolver.resolve(this.registryTabIds, defs);
      if (logWarnings) {
         for (String warning : this.groupResult.warnings()) {
            ModContext.LOGGER.warn("CreativeInv group configuration: {}", warning);
         }
      }
      for (ModGroupResolver.Group spec : this.groupResult.groups()) {
         Component label;
         if (ModGroupDef.UNGROUPED_ID.equals(spec.id())) {
            label = Component.translatable("creativeinv.modmanage.ungrouped");
         } else if (spec.custom()) {
            label = Component.literal(ModGroupLabels.fallbackName(spec.id().substring(ModGroupDef.CUSTOM_PREFIX.length()),
                  ForgeCompat.modName(spec.id())));
         } else {
            label = this.defaultLabels.getOrDefault(spec.id(),
                  Component.literal(ModGroupLabels.fallbackName(spec.id(), ForgeCompat.modName(spec.id()))));
         }
         this.groupLabels.put(spec.id(), label);
      }
      ModGroupLayout.Layout layout = ModGroupLayout.resolve(this.groupResult.ids(), modOrder);
      this.shownLayout = layout;
      this.shownModel = ModCatalog.build(layout, this.registryTabs, this.groupLabels, tabOrder, this.groupResult);
      for (ModCatalog.Group group : this.shownModel.groups()) {
         this.appendCatalogGroup(group);
      }
      this.indexEntries();
   }

   /** Caches cumulative row tops and the tab-to-top lookup used by the sidebar each frame. */
   private void indexEntries() {
      int n = this.entries.size();
      int[] tops = new int[n + 1];
      this.entryTopsByTab.clear();
      String firstGroup = null;
      int y = 0;
      for (int i = 0; i < n; i++) {
         SidebarEntry entry = this.entries.get(i);
         tops[i] = y;
         if (firstGroup == null && entry.group() != null) {
            firstGroup = entry.group();
         }
         if (entry.tab() != null) {
            this.entryTopsByTab.put(entry.tab(), y);
         }
         y += entry.height();
      }
      tops[n] = y;
      this.entryTops = tops;
      this.entryFirstGroup = firstGroup;
      this.sideH = y;
   }

   /** Index of the first sidebar row whose bottom is below {@code offset}. */
   private int firstVisibleEntry(int offset) {
      int lo = 0;
      int hi = this.entries.size();
      while (lo < hi) {
         int mid = (lo + hi) >>> 1;
         if (this.entryTops[mid + 1] <= offset) {
            lo = mid + 1;
         } else {
            hi = mid;
         }
      }
      return lo;
   }

   private void appendCatalogGroup(ModCatalog.Group group) {
      List<ModCatalog.Tab> members = group.tabs();
      if (members.isEmpty() && !group.custom()) {
         return;
      }
      if (group.ungrouped()) {
         // The trailing bucket gathers single-tab mods. Its rows use the tab's own localized title
         // just like moved tabs and custom groups do; the mod display name can stay untranslated.
          this.entries.add(new SidebarEntry(null, group.label(), group.id(), false));
         for (ModCatalog.Tab member : members) {
             this.entries.add(new SidebarEntry(member.tab(), member.label(), group.id(), true));
         }
         return;
      }
      if (!group.custom() && members.size() == 1) {
         // A single-tab namespace group is one row: tab icon + localized tab title.
          this.entries.add(new SidebarEntry(members.get(0).tab(), group.label(), group.id(), true));
         return;
      }
       this.entries.add(new SidebarEntry(null, group.label(), group.id(), false));
      for (ModCatalog.Tab member : members) {
          this.entries.add(new SidebarEntry(member.tab(), null, group.id(), false));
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
      if (label != null) {
         return label;
      }
      if (namespace != null && namespace.startsWith(ModGroupDef.CUSTOM_PREFIX)) {
         return Component.literal(namespace.substring(ModGroupDef.CUSTOM_PREFIX.length()));
      }
      return Component.literal(ModGroupLabels.fallbackName(namespace, ForgeCompat.modName(namespace)));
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
      int viewH = this.sidebarViewHeight();
      CreativeModeTab tab = current();
      int y = 0;

       for (SidebarEntry e : this.entries) {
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
      this.cancelSidebarScrollDrag();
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

   /** Coalesces layout rebuilds triggered by setting sliders to one apply per frame. */
   private void requestLayoutChange() {
      this.layoutDirty = true;
   }

   private int sidebarViewHeight() {
      return SidebarFooterGeometry.listHeight(this.imageHeight);
   }

   private boolean sidebarScrollbarVisible() {
      return ScrollbarGeometry.overflows(this.sidebarViewHeight(), this.sideH);
   }

   /** The scrollbar sits on the sidebar/divider boundary, centred on the divider line. */
   private int sidebarScrollCenterX() {
      return SIDE_X + this.sideW + 4;
   }

   private int sidebarScrollTrackTop() {
      return TOP;
   }

   private int sidebarScrollTrackSize() {
      return this.sidebarViewHeight();
   }

   private boolean sidebarScrollbarAt(int x, int y) {
      if (!this.sidebarScrollbarVisible()) {
         return false;
      }
      return ScrollbarGeometry.hitTrack(x, y, this.sidebarScrollCenterX(), this.sidebarScrollTrackTop(),
            this.sidebarScrollTrackSize(), ScrollbarPainter.HIT_HALF_WIDTH);
   }

   private ScrollbarGeometry.Thumb sidebarScrollThumb() {
      int viewH = this.sidebarViewHeight();
      int max = ScrollbarGeometry.maxScroll(viewH, this.sideH);
      int scroll = Mth.clamp(Math.round(this.side.get()), 0, max);
      return ScrollbarGeometry.thumbInTrack(this.sidebarScrollTrackTop(), this.sidebarScrollTrackSize(),
            viewH, this.sideH, scroll, ScrollbarPainter.MIN_THUMB);
   }

   private void beginSidebarScrollDrag(int relativeY) {
      if (!this.sidebarScrollbarVisible()) {
         return;
      }
      this.pressed = false;
      this.grabbed = false;
      this.putBack();
      ScrollbarGeometry.Thumb thumb = this.sidebarScrollThumb();
      if (relativeY >= thumb.y() && relativeY < thumb.y() + thumb.size()) {
         this.sideScrollGrab = relativeY - thumb.y();
      } else {
         this.sideScrollGrab = thumb.size() / 2;
      }
      this.sideScrollDragging = true;
      this.updateSidebarScrollDrag(relativeY);
   }

   private void updateSidebarScrollDrag(int relativeY) {
      int viewH = this.sidebarViewHeight();
      if (!ScrollbarGeometry.overflows(viewH, this.sideH)) {
         this.sideScrollDragging = false;
         return;
      }
      int scroll = ScrollbarGeometry.scrollForPointerInTrack(
            this.sidebarScrollTrackTop(), this.sidebarScrollTrackSize(), viewH, this.sideH,
            ScrollbarPainter.MIN_THUMB, relativeY, this.sideScrollGrab);
      int max = ScrollbarGeometry.maxScroll(viewH, this.sideH);
      this.sideTarget = Mth.clamp((float)scroll, 0.0F, (float)max);
      this.side.snap(this.sideTarget);
   }

   private void finishSidebarScrollDrag() {
      this.sideScrollDragging = false;
   }

   private void cancelSidebarScrollDrag() {
      this.sideScrollDragging = false;
      this.sideScrollGrab = 0;
   }

   /** Width shown by the settings slider, even while the sidebar is collapsed. */
   private int sidebarSettingWidth() {
      return this.sideCollapsed ? this.collapsedSideW : this.sideW;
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
      this.cancelSidebarScrollDrag();
      this.pressed = false;
      this.menuPress = false;
      if (this.box != null) {
         this.box.setFocused(false);
      }
      this.syncSearchIme();

      this.settings.open();
   }

   /** Closing the settings while the vanilla screen is selected closes the inventory as well. */
   private void onSettingsClosed() {
      if (CreativeConfig.useCreativeInvScreen()) {
         return;
      }
      CreativeConfig.flushDisplay();
      CreativeConfig.flush();
      if (this.minecraft != null) {
         this.minecraft.setScreen(null);
      }
   }

   private void openModManage(@Nullable String initialGroup) {
      this.cancelSidebarScrollDrag();
      this.pressed = false;
      this.menuPress = false;
      if (this.box != null) {
         this.box.setFocused(false);
      }
      this.syncSearchIme();
      Popups.open(new ModManagePanel(
            Component.translatable("creativeinv.modmanage.title"),
            new ModManagePanel.Host() {
               @Override
               public List<CreativeModeTab> registryTabs() {
                  return CreativeInventoryScreen.this.registryTabs;
               }

               @Override
               public Map<String, Component> defaultLabels() {
                  return CreativeInventoryScreen.this.defaultLabels;
               }

               @Override
               public void applied() {
                  CreativeInventoryScreen.this.relist();
                  CreativeInventoryScreen.this.reveal();
               }
            },
            initialGroup));
   }

   private Component tabName(CreativeModeTab tab) {
      return this.tabNames.computeIfAbsent(tab, CreativeRender::name);
   }

   private List<String> groupTabIds(String groupId) {
      ModCatalog.Group group = this.shownModel.group(groupId);
      if (group == null) {
         return List.of();
      }
      List<String> ids = new ArrayList<>();
      for (ModCatalog.Tab tab : group.tabs()) {
         if (tab.id() != null) {
            ids.add(tab.id());
         }
      }
      return ids;
   }

   private boolean canResetAllTabOrder() {
      return CreativeGroupsConfig.canResetAllTabOrder(this.registryTabIds);
   }

   private boolean resetAllTabOrder() {
      if (!CreativeGroupsConfig.resetAllTabOrder(this.registryTabIds)) {
         return false;
      }
      this.relist();
      this.reveal();
      return true;
   }

   private boolean canResetGroupTabOrder(String groupId) {
      return CreativeGroupsConfig.canResetGroupTabOrder(groupId, this.groupTabIds(groupId), this.registryTabIds);
   }

   private boolean resetGroupTabOrder(String groupId) {
      if (!CreativeGroupsConfig.resetGroupTabOrder(groupId, this.groupTabIds(groupId), this.registryTabIds)) {
         return false;
      }
      this.relist();
      this.reveal();
      return true;
   }

   private boolean canResetGroupOrder() {
      List<String> ids = this.groupResult.ids();
      return !ModGroupLayout.resolve(ids, List.of()).equals(ModGroupLayout.resolve(ids, CreativeConfig.modOrder()));
   }

   private boolean resetGroupOrder() {
      if (!this.canResetGroupOrder()) {
         return false;
      }
      CreativeGroupsConfig.resetModOrder();
      this.relist();
      this.reveal();
      return true;
   }

   private boolean settingsRowAt(int x, int y) {
      SidebarFooterGeometry.Footer footer = SidebarFooterGeometry.footer(this.imageHeight);
      return x >= CreativeLayout.SIDE_X && x < CreativeLayout.SIDE_X + this.sideW
            && footer.containsY(y);
   }

   public void containerTick() {
      super.containerTick();
      if (this.box != null) {
         this.tickFilter();
         if (++this.tabCheckTicks >= 10) {
            this.tabCheckTicks = 0;
            this.listTabs();
         }
      }
   }

   public void resize(Minecraft minecraft, int width, int height) {
      this.cancelSidebarScrollDrag();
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

      this.access().selectTab(tab);
      this.unfocusSearch(tab);
      this.resetHistoryNavigation();
      this.reapplyFilter();
      if (this.box != null) {
         this.sync(this.pointerX(), this.pointerY());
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
         if (this.dragTab != null && !this.containsTab(this.dragTab)) {
            this.putBack();
         }
         this.aim(mouseX, mouseY);
      }
   }

   private boolean containsTab(CreativeModeTab tab) {
      for (SidebarEntry e : this.entries) {
         if (e.tab() == tab) {
            return true;
         }
      }
      return false;
   }

   private static void move(Slot slot, int cellX, int cellY) {
      if (slot.x != cellX + 1 || slot.y != cellY + 1) {
         CreativeAccess.setSlotX(slot, cellX + 1);
         CreativeAccess.setSlotY(slot, cellY + 1);
      }
   }

   private void placeSlots() {
      List<Slot> slots = ((ItemPickerMenu)this.menu).slots;
      boolean inventoryMode = this.inventoryTab();
      Inventory inventory = this.minecraft != null && this.minecraft.player != null ? this.minecraft.player.getInventory() : null;
      Container picker = this.pickerContainer();
      Slot first = slots.isEmpty() ? null : slots.get(0);
      Slot last = slots.isEmpty() ? null : slots.get(slots.size() - 1);
      if (this.placedLayoutVersion == this.layoutVersion && this.placedInventoryTab == inventoryMode
            && this.placedSlotInventory == inventory && this.placedSlotPicker == picker
            && this.placedSlotList == slots && this.placedSlotCount == slots.size()
            && this.placedFirstSlot == first && this.placedLastSlot == last) {
         return;
      }

      if (inventoryMode) {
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

      this.placedLayoutVersion = this.layoutVersion;
      this.placedInventoryTab = inventoryMode;
      this.placedSlotInventory = inventory;
      this.placedSlotPicker = picker;
      this.placedSlotList = slots;
      this.placedSlotCount = slots.size();
      this.placedFirstSlot = first;
      this.placedLastSlot = last;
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
         int x = this.leftPos + this.fieldX + 15;
         int y = this.topPos + 7 + 4;
         int width = this.fieldW - 20;
         if (this.box.getX() != x) {
            this.box.setX(x);
         }
         if (this.box.getY() != y) {
            this.box.setY(y);
         }
         if (this.box.getWidth() != width) {
            this.box.setWidth(width);
         }
         int textColor = Look.current().text();
         if (this.placedBox != this.box || this.placedBoxColor != textColor) {
            this.box.setTextColor(textColor);
            this.placedBox = this.box;
            this.placedBoxColor = textColor;
         }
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
            move(slot, PARK, PARK);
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

   /**
    * Areas that keep the SEARCH tab open when clicked: the item grid (slots and its scrollbar),
    * the creative hotbar, the recently used row and the search field itself.
    */
   private boolean keepsSearchClick(int x, int y) {
      if (this.inField(x, y)) {
         return true;
      }
      int left = this.gridLeft();
      int across = this.gridCols();
      if (x >= left && x < left + across * this.cell && y >= 29 && y < this.gridBottom) {
         return true;
      }
      if (this.recentN > 0 && x >= this.recentX && x < this.recentX + this.recentN * 18
            && y >= this.hotbarY && y < this.hotbarY + 18) {
         return true;
      }
      if (x >= this.hotbarX && x < this.hotbarX + 9 * 18 && y >= this.hotbarY && y < this.hotbarY + 18) {
         return true;
      }
      return this.maxScroll() > 0 && ScrollbarGeometry.hitTrack(
            x, y, this.barX + ScrollbarPainter.THUMB_WIDTH / 2, 29,
            this.rows * this.cell, ScrollbarPainter.HIT_HALF_WIDTH);
   }

   /** Carrying an item or dragging a sidebar tab must finish that interaction before search can close. */
   private boolean canLeaveSearchOnClick() {
      return this.dragTab == null && this.menu != null && ((ItemPickerMenu)this.menu).getCarried().isEmpty();
   }

   private boolean searchImeActive() {
      return this.box != null
            && this.box.isVisible()
            && this.box.isFocused()
            && !Popups.any()
            && !this.settings.isOpen();
   }

   private void syncSearchIme() {
      this.searchIme.sync(this.searchImeActive());
   }

   private void startSearch() {
      this.searchIme.blur();
      this.select(CreativeModeTabs.searchTab());
      if (this.box != null && this.box.isVisible()) {
         this.box.setFocused(true);
         this.box.setCanLoseFocus(false);
         this.box.setCursorPosition(this.box.getValue().length());
      }
      this.syncSearchIme();
   }

   private void leaveSearch() {
      this.select(fallback());
      if (this.box != null) {
         this.box.setCanLoseFocus(true);
         this.box.setFocused(false);
         this.box.setVisible(false);
      }
      this.syncSearchIme();
   }

   private void reapplyFilter() {
      if (this.box == null || this.minecraft == null || this.menu == null) {
         return;
      }

      if (!searching()) {
         return;
      }

      CreativeModeTab tab = current();
      Collection<ItemStack> source = tab.getSearchTabDisplayItems();
      String query = this.box.getValue();
      List<ItemStack> items = ((ItemPickerMenu)this.menu).items;
      List<ItemStack> result = SearchEngine.filter(source, query);
      this.filteredSource = source;
      this.filteredQuery = query;
      this.filteredGeneration = SearchEngine.generation();
      if (sameStacks(items, result)) {
         return;
      }

      items.clear();
      items.addAll(result);
      this.scrollRow = Mth.clamp(this.scrollRow, 0, this.maxScroll());
   }

   /**
    * Runs the filter only when its inputs changed or the lazy tooltip pass still has
    * work; the common idle tick therefore avoids a full result comparison.
    */
   private void tickFilter() {
      if (this.box == null || this.minecraft == null || this.menu == null) {
         return;
      }

      if (!searching()) {
         return;
      }

      CreativeModeTab tab = current();
      Collection<ItemStack> source = tab.getSearchTabDisplayItems();
      String query = this.box.getValue();
      if (++this.sourceCheckTicks >= 20) {
         this.sourceCheckTicks = 0;
         if (SearchEngine.sourceContentChanged(source)) {
            SearchEngine.invalidate();
         }
      }
      int generation = SearchEngine.generation();
      boolean unchanged = source == this.filteredSource
            && generation == this.filteredGeneration
            && query.equals(this.filteredQuery);
      if (unchanged && !SearchEngine.hasPendingWork()) {
         this.pendingFilterTicks = 0;
         return;
      }
      if (unchanged) {
         SearchEngine.advance();
         if (SearchEngine.hasPendingWork() && ++this.pendingFilterTicks % 5 != 0) {
            return;
         }
      } else {
         this.pendingFilterTicks = 0;
      }

      this.reapplyFilter();
   }

   private void rememberQuery() {
      if (this.box != null) {
         this.rememberQuery(this.box.getValue());
      }
   }

   private void rememberQuery(@Nullable String value) {
      if (value != null && !value.trim().isEmpty()) {
         SearchHistory.add(value);
         this.resetHistoryNavigation();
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
         boolean tabPress = button == 0 && this.tabAt(x, y) != null;
         if (this.searching() && !this.keepsSearchClick(x, y) && !tabPress && this.canLeaveSearchOnClick()) {
            this.leaveSearch();
            this.sync(mouseX, mouseY);
         }
         this.syncSearchIme();
      }

      if (button == 0) {
         this.pressed = false;
         this.putBack();
         if (field) {
            if (!this.box.isVisible()) {
               this.startSearch();
            }
            if (this.box.isVisible()) {
               this.box.setFocused(true);
               this.box.setCanLoseFocus(false);
               this.box.mouseClicked(mouseX, mouseY, button);
               this.syncSearchIme();
            }

            this.pressed = true;
            return true;
         }

         if (this.foldAt(x, y)) {
            this.toggleSidebar();
            return true;
         }

         if (this.sidebarScrollbarAt(x, y)) {
            this.beginSidebarScrollDrag(y);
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
            return true;
         }

         if (this.maxScroll() > 0 && ScrollbarGeometry.hitTrack(
            x, y, this.barX + ScrollbarPainter.THUMB_WIDTH / 2, 29,
            this.rows * this.cell, ScrollbarPainter.HIT_HALF_WIDTH
         )) {
            this.grabbed = true;
            this.dragTo(y);
            this.pressed = true;
            return true;
         }
      } else if (button == 1 && field) {
         if (!this.box.isVisible()) {
            this.startSearch();
         }
         if (this.box.isVisible()) {
            this.rememberQuery();
            this.resetHistoryNavigation();
            this.box.setValue("");
            this.box.setFocused(true);
            this.box.setCanLoseFocus(false);
            this.box.setCursorPosition(0);
            this.reapplyFilter();
            this.syncSearchIme();
            return true;
         }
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
      if (this.sideScrollDragging) {
         this.finishSidebarScrollDrag();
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
      boolean wasSearching = searching();
      String query = this.box != null ? this.box.getValue() : "";
      this.offered = tab;
      this.taken = false;

      try {
         super.mouseReleased(mouseX, mouseY, 0);
      } finally {
         this.offered = null;
      }

      if (this.taken) {
         // The vanilla release path selected the tab through checkTabClicked, bypassing select().
         if (wasSearching) {
            this.rememberQuery(query);
         }
         this.unfocusSearch(tab);
         this.sync(mouseX, mouseY);
      } else {
         this.select(tab);
      }
   }

   /**
    * A tab switch must never leave the search box visible or focused outside the search page, even
    * for modded tabs that request their own vanilla search bar. {@code setCanLoseFocus} must be
    * lifted before {@code setFocused(false)}: EditBox ignores focus loss while it is locked.
    */
   private void unfocusSearch(CreativeModeTab tab) {
      if (this.box != null && tab.getType() != Type.SEARCH) {
         this.box.setCanLoseFocus(true);
         this.box.setFocused(false);
         this.box.setVisible(false);
         this.syncSearchIme();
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

      if (this.sideScrollDragging) {
         this.updateSidebarScrollDrag(Mth.floor(mouseY) - this.topPos);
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

       for (SidebarEntry e : this.entries) {
         CreativeModeTab other = e.tab();
         if (other != null && TabOrder.movable(other) && group != null && group.equals(groupOf(other))) {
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
      this.dragLineY = -1;
      this.dragTurnMs = Util.getMillis();
      this.rebuildDragRows();
   }

   private boolean explicitGroup(@Nullable String group) {
      ModGroupResolver.Group spec = this.groupResult.group(group);
      return spec != null && (spec.custom() || spec.explicit());
   }

   private void carry(CreativeModeTab carried, double mouseX, double mouseY) {
      String group = groupOf(carried);
      String carriedId = TabOrder.id(carried);
      this.dragBefore = this.dragHome;
      this.dragLineY = -1;
      if (this.atList(mouseX) && group != null && !carriedId.isEmpty()) {
         int y = Mth.floor(mouseY) - this.topPos - 7 + Math.round(this.side.get());
         if (this.dragRowsVersion != this.entriesVersion) {
            this.rebuildDragRows();
         }
         ModSidebarDrag.Drop target = ModSidebarDrag.locate(this.dragRows, group, carriedId, this.dragGroupOrder, y);
         if (target.changed()) {
            this.dragLineY = target.contentLineY();
            if (target.beforeTabId() != null) {
               for (CreativeModeTab other : this.dragFrom) {
                  if (target.beforeTabId().equals(TabOrder.id(other))) {
                     this.dragBefore = other;
                     break;
                  }
               }
            } else {
               this.dragBefore = null;
            }
         }
      }
   }

   private void rebuildDragRows() {
      List<ModSidebarDrag.Row> rows = new ArrayList<>(this.entries.size());
       for (SidebarEntry e : this.entries) {
         CreativeModeTab tab = e.tab();
         rows.add(new ModSidebarDrag.Row(e.group(), tab == null ? null : TabOrder.id(tab), e.height()));
      }
      List<String> groupOrder = new ArrayList<>(this.dragFrom.size());
      for (CreativeModeTab other : this.dragFrom) {
         groupOrder.add(TabOrder.id(other));
      }
      this.dragRows = rows;
      this.dragGroupOrder = groupOrder;
      this.dragRowsVersion = this.entriesVersion;
   }

   private boolean drop(CreativeModeTab carried, double mouseX, double mouseY) {
      this.carry(carried, mouseX, mouseY);
      if (this.dragLineY < 0) {
         return false;
      }
      String group = groupOf(carried);
      if (group != null && this.explicitGroup(group)) {
         String tabId = TabOrder.id(carried);
         String beforeId = this.dragBefore == null ? null : TabOrder.id(this.dragBefore);
         List<ModGroupDef> beforeDefs = CreativeGroupsConfig.defs();
         if (tabId != null) {
            CreativeGroupsConfig.moveTabs(
                  List.of(tabId), group, beforeId, beforeId == null, this.groupTabIds(group));
         }
         if (tabId != null && !beforeDefs.equals(CreativeGroupsConfig.defs())) {
            this.relist();
            this.reveal();
            UiSounds.tick();
            return true;
         }
         return false;
      }
      List<String> order = TabOrder.moved(this.dragFrom, carried, this.dragBefore);
      TabOrder.store(order);
      this.relist();
      this.reveal();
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
      this.dragRows = List.of();
      this.dragGroupOrder = List.of();
      this.dragRowsVersion = -1;
      this.dragBefore = null;
      this.dragLineY = -1;
   }

   private void orderMenu(double mouseX, double mouseY) {
      String group = this.groupAt(Mth.floor(mouseX) - this.leftPos, Mth.floor(mouseY) - this.topPos);
      if (group != null) {
         this.groupOrderMenu(group, mouseX, mouseY);
         return;
      }

      List<Item> items = new ArrayList<>();
      items.add(Item.of(Component.translatable("creativeinv.modmanage.open"), Icon.MODS, () -> this.openModManage(null)));
      items.add(Item.sep());
      items.add(Item.disabled(Component.translatable("creativeinv.menu.creative.order.hint"), Icon.MOVE));
      items.add(Item.sep());
      items.add(this.resetAllTabOrderItem());
      ContextMenu.open(mouseX, mouseY, items);
   }

   private void groupOrderMenu(String group, double mouseX, double mouseY) {
      if (!this.shownLayout.known(group)) {
         return;
      }

      List<Item> items = new ArrayList<>();
      items.add(Item.disabled(GroupHeaderStyle.display(this.groupDisplayName(group)), Icon.MOVE));
      items.add(Item.sep());
      items.add(Item.of(Component.translatable("creativeinv.modmanage.open_group"), Icon.MODS, () -> this.openModManage(group)));
      items.add(Item.sep());
      items.add(this.resetGroupTabOrderItem(group));
      ContextMenu.open(mouseX, mouseY, items);
   }

    private Component groupDisplayName(String groupId) {
       ModCatalog.Group group = this.shownModel.group(groupId);
       return group != null ? group.label() : this.modName(groupId);
    }

   private Item resetAllTabOrderItem() {
      Component label = Component.translatable("creativeinv.menu.creative.order.tab.reset_all");
      return this.canResetAllTabOrder()
         ? Item.of(label, Icon.REFRESH, () -> {
            this.resetAllTabOrder();
            UiSounds.tick();
         })
         : Item.disabled(label, Icon.REFRESH);
   }

   private Item resetGroupTabOrderItem(String groupId) {
      Component label = Component.translatable("creativeinv.menu.creative.order.tab.reset_group");
      return this.canResetGroupTabOrder(groupId)
         ? Item.of(label, Icon.REFRESH, () -> {
            this.resetGroupTabOrder(groupId);
            UiSounds.tick();
         })
         : Item.disabled(label, Icon.REFRESH);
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
       for (SidebarEntry e : this.entries) {
         CreativeModeTab other = e.tab();
         if (other != null && other != tab && TabOrder.movable(other) && group.equals(groupOf(other))) {
            return true;
         }
      }
      return false;
   }

   @Nullable
   private String groupOf(CreativeModeTab tab) {
      String tabId = TabOrder.id(tab);
      return tabId == null ? null : this.groupResult.ownerByTabId().get(tabId);
   }

   @Nullable
   private String groupAt(int x, int y) {
      if (!this.inSidebar(x, y)) {
         return null;
      }
      int ry = 7 - Math.round(this.side.get());
       for (SidebarEntry e : this.entries) {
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
      int sidebarListTop = SidebarFooterGeometry.LIST_TOP;
      int sidebarListBottom = sidebarListTop + this.sidebarViewHeight();
      if (x >= 0 && x < this.gridX - 6 && y >= sidebarListTop && y < sidebarListBottom) {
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
      return ScrollbarGeometry.thumbSizeInTrack(
         this.rows * this.cell, this.rows, this.rows + max, ScrollbarPainter.MIN_THUMB
      );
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
      if (key == 256 && searching()) {
         this.leaveSearch();
         return true;
      }
      if (this.box.isVisible()) {
         if (!this.box.isFocused()) {
            return super.keyPressed(key, scan, modifiers);
         }
         if (key == 265 || key == 264) {
            this.navigateHistory(key == 265);
            return true;
         }
         String before = this.box.getValue();
         if (key == 257 && searching()) {
            this.rememberQuery();
         }

         boolean handled = super.keyPressed(key, scan, modifiers);
         if (!this.box.getValue().equals(before)) {
            this.resetHistoryNavigation();
         }

         this.reapplyFilter();
         return handled;
      } else if (Screen.isPaste(key) && !searching()) {
         this.startSearch();
         boolean handled = this.box.isVisible() ? super.keyPressed(key, scan, modifiers) : false;
         this.reapplyFilter();
         return handled;
      } else if (this.minecraft != null && !searching() && this.minecraft.options.keyChat.matches(key, scan)) {
         this.startSearch();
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
            if (!SharedConstants.isAllowedChatCharacter(character)) {
               return false;
            }

            this.startSearch();
            if (!this.box.isVisible() || !this.box.isFocused()) {
               return false;
            }
         }
         if (!this.box.isFocused()) {
            return false;
         }

         String before = this.box.getValue();
         boolean handled = super.charTyped(character, modifiers);
         if (!this.box.getValue().equals(before)) {
            this.resetHistoryNavigation();
         }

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
      return x >= CreativeLayout.SIDE_X && x < CreativeLayout.SIDE_X + this.sideW
            && y >= SidebarFooterGeometry.LIST_TOP
            && y < SidebarFooterGeometry.LIST_TOP + this.sidebarViewHeight();
   }

   private int rowTop(CreativeModeTab tab) {
      int ry = 7 - Math.round(this.side.get());

       for (SidebarEntry e : this.entries) {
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

       for (SidebarEntry e : this.entries) {
         int h = e.height();
         if (y >= ry && y < ry + h) {
            return e.tab();
         }

         ry += h;
      }

      return null;
   }

   public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
      long renderStart = Perf.enabled() ? Perf.now() : 0L;
      long smoothStart = renderStart != 0L ? SmoothCorners.drawCount() : 0L;
      if (this.layoutDirty) {
         this.layoutDirty = false;
         this.applyLayoutChange();
      }
      if (this.box == null) {
         super.render(g, mouseX, mouseY, partialTick);
      } else {
         boolean covered = Popups.any() || this.settings.isOpen();
         this.syncSearchIme();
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
                  g.renderTooltip(this.font, this.aimedTooltipLines(),
                        this.aimedStack.getTooltipImage(), this.aimedStack, pointX, pointY);
               } else if (this.tip != null) {
                  g.renderTooltip(this.font, this.tabName(this.tip), pointX, pointY);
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
      if (renderStart != 0L) {
         this.recordPerfFrame(renderStart, smoothStart);
      }
   }

   private void recordPerfFrame(long startNanos, long smoothBefore) {
      long elapsed = Perf.now() - startNanos;
      this.perfFrames++;
      this.perfRenderNanos += elapsed;
      if (elapsed > this.perfMaxNanos) {
         this.perfMaxNanos = elapsed;
      }
      this.perfSmoothDraws += SmoothCorners.drawCount() - smoothBefore;
      if (this.perfFrames >= 200L) {
         Perf.log("render: avg {} ms/frame, max {} ms, smooth corners {} draws/frame over {} frames",
               String.format(Locale.ROOT, "%.2f", this.perfRenderNanos / 1_000_000.0 / this.perfFrames),
               String.format(Locale.ROOT, "%.2f", this.perfMaxNanos / 1_000_000.0),
               String.format(Locale.ROOT, "%.1f", (double)this.perfSmoothDraws / this.perfFrames),
               this.perfFrames);
         this.perfFrames = 0L;
         this.perfRenderNanos = 0L;
         this.perfMaxNanos = 0L;
         this.perfSmoothDraws = 0L;
      }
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
       Look look = Look.current();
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
         this.grid(g, mouseX, mouseY);
      }

      this.dock(g, look, tab, mouseX, mouseY);
   }

   private void sidebar(GuiGraphics g, Look look, CreativeModeTab open, int mouseX, int mouseY) {
      Theme t = Theme.current();
      Palette p = t.palette();
      int x = this.leftPos + 6;
      int top = this.topPos + 7;
      int viewH = this.sidebarViewHeight();
      UiDraw.vline(g, x + this.sideW + 4, top, viewH, look.rule());
      boolean scrollHover = this.sideScrollDragging
            || this.sidebarScrollbarAt(mouseX - this.leftPos, mouseY - this.topPos);
      CreativeModeTab held = this.dragTab;
      if (held != null && !this.containsTab(held)) {
         held = null;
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
      int rowRight = x + this.sideW;
      boolean over = held == null && mouseX >= x && mouseX < rowRight && mouseY >= top && mouseY < top + viewH;
      CreativeModeTab back = open.getType() == Type.SEARCH ? fallback() : null;
      this.tip = null;
      this.extraTip = null;
      UiDraw.scissor(g, x, top, this.sideW, viewH);
      int chosen = open == null ? -1 : this.entryTopsByTab.getOrDefault(open, -1);
      String firstGroupId = this.entryFirstGroup;

      int selectedRowTop = Integer.MIN_VALUE;
      if (chosen >= 0) {
         if (this.marked) {
            this.mark.set(chosen);
         } else {
            this.mark.snap(chosen);
         }

         int my = top - offset + Math.round(this.mark.get());
         selectedRowTop = my;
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
      int bottom = top + viewH;
      for (int i = this.firstVisibleEntry(offset); i < this.entries.size(); i++) {
         SidebarEntry e = this.entries.get(i);
         int h = e.height();
         int ry = top - offset + this.entryTops[i];
         if (ry >= bottom) {
            break;
         }
         if (ry + h > top) {
            CreativeModeTab tab = e.tab();
            if (tab == null) {
               if (e.caption() != null) {
                  if (this.sideCollapsed) {
                     UiDraw.rect(g, x + 4, ry + 6, this.sideW - 8, 1, look.rule());
                   } else {
                      int captionRoom = this.sideW - 8;
                      int captionX = x + 4;
                      int captionY = ry + 4;
                      int captionRight = x + this.sideW - 4;
                      Component caption = this.styledCaptions.computeIfAbsent(e.caption(), GroupHeaderStyle::display);
                      int captionWidth = this.font.width(caption);
                      boolean captionFits = GroupHeaderLayout.fits(captionWidth, captionRoom);
                      g.drawString(this.font,
                            captionFits ? caption.getVisualOrderText() : UiDraw.truncate(caption, captionRoom),
                            captionX, captionY, look.muted(), look.shadow());
                      boolean firstGroup = e.group() != null && e.group().equals(firstGroupId);
                      if (GroupHeaderLayout.shouldDrawRule(firstGroup, captionFits, captionX, captionWidth, captionRight)) {
                         UiDraw.hline(g, GroupHeaderLayout.ruleStart(captionX, captionWidth),
                               GroupHeaderLayout.ruleY(ry),
                               GroupHeaderLayout.ruleLength(captionX, captionWidth, captionRight), look.rule());
                      }
                   }
               }
            } else {
               boolean sel = tab == open;
               boolean source = tab == held;
               boolean hov = !source && over && mouseY >= ry && mouseY < ry + 20;
               if (source) {
                  int fill = DragFeedback.sourceFill(p);
                  if (look.vanilla()) {
                     g.fill(x, ry, x + this.sideW, ry + 20, fill);
                  } else {
                     UiDraw.pixelRound(g, x, ry, this.sideW, 20, fill, t.radius());
                  }
                  DragFeedback.drawSource(g, t, p, x, ry, this.sideW, 20);
               } else if (!sel && (hov || tab == back)) {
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
                  Component label;
                  Component page;
                  if (e.modRow() && e.caption() != null) {
                     label = e.caption();
                     page = hov ? this.tabName(tab) : null;
                  } else {
                     label = this.tabName(tab);
                     page = label;
                  }
                  int room = this.sideW - 27;
                  g.drawString(
                      this.font,
                      UiDraw.truncate(label, room),
                      x + 23,
                      UiDraw.textY(ry, 20),
                      source ? p.accentInk() : !sel && !hov ? look.muted() : look.text(),
                      look.shadow()
                  );
                  if (hov && (this.font.width(label) > room
                        || (page != label && !label.getString().equals(page.getString())))) {
                     this.tip = tab;
                  }
               }
            }
         }
      }

      if (held != null && this.dragLineY >= 0) {
         int lineY = top - offset + this.dragLineY;
         if (lineY >= top && lineY <= top + viewH) {
            int lineRoom = this.sideW - 4;
            DragFeedback.drawInsertionLine(g, x + 2, lineY, lineRoom, p);
         }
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
         ScrollbarGeometry.Thumb thumb = this.sidebarScrollThumb();
         ScrollbarPainter.drawDivider(g, p, this.leftPos + this.sidebarScrollCenterX(),
               this.topPos + thumb.y(), thumb.size(), scrollHover, this.sideScrollDragging);
      }

      SidebarFooterGeometry.Footer footer = SidebarFooterGeometry.footer(this.imageHeight);
      int sidebarFooterTop = this.topPos + footer.top();
      int sidebarFooterBottom = this.topPos + footer.bottom();
      int sidebarFooterSeparator = this.topPos + footer.separatorY();
      boolean selectionOnSeparator = selectedRowTop != Integer.MIN_VALUE && open != held
            && SidebarFooterGeometry.separatorTouchesRow(selectedRowTop, 20, this.topPos, footer);
      if (offset >= max) {
         if (!selectionOnSeparator) {
            UiDraw.hline(g, x, sidebarFooterSeparator, this.sideW, look.rule());
         } else if (look.vanilla()) {
            // The vanilla selection frame's bottom edge is borderStrong; restore it here
            // instead of overwriting it with the regular separator color.
            UiDraw.hline(g, x, sidebarFooterSeparator, this.sideW, p.borderStrong());
         }
         // Modern themes draw the selected row as a pixel-rounded surfaceActive pill.
         // Keeping that pixel row untouched makes the pill's own bottom edge the separator.
      }
      boolean settingsHover = mouseX >= x && mouseX < x + this.sideW
            && mouseY >= sidebarFooterTop && mouseY < sidebarFooterBottom;
      if (settingsHover) {
         if (look.vanilla()) {
            g.fill(x, sidebarFooterTop, x + this.sideW, sidebarFooterBottom, p.surfaceHover());
         } else {
            UiDraw.pixelRound(g, x, sidebarFooterTop, this.sideW, footer.height(), p.surfaceHover(), t.radius());
         }
      }

      // Keep the original 12 px gear but center it in the 16 px icon column and the 20 px row,
      // matching the page-tab icons (x + 4 + 8, rowTop + 2 + 8).
      Icons.draw(g, Icon.SETTINGS, x + 6, sidebarFooterTop + 4, 12, settingsHover ? look.text() : look.muted());
      if (this.sideCollapsed) {
         if (settingsHover) {
            this.extraTip = SETTINGS_LABEL;
         }
      } else {
         int settingsRoom = this.sideW - 27;
         g.drawString(this.font,
               UiDraw.truncate(SETTINGS_LABEL, settingsRoom),
               x + 23, UiDraw.textY(sidebarFooterTop, footer.height()), settingsHover ? look.text() : look.muted(), look.shadow());
      }

   }

   private void header(GuiGraphics g, Look look, CreativeModeTab tab, int mouseX, int mouseY, float partialTick) {
      EditBox field = this.box;
      if (field != null) {
         int x = this.leftPos;
         int y = this.topPos;
         int textY = y + 7 + 4;
         Component title = this.tabName(tab);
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
         boolean focused = live && field.isFocused();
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
      } else {
            g.drawString(
               this.font, UiDraw.truncate(SEARCH_HINT, this.fieldW - 20), fx + 15, textY, look.muted(), look.shadow()
            );
         }
      }
   }

   private void redrawSearchField(GuiGraphics g, int mouseX, int mouseY, boolean covered) {
      EditBox field = this.box;
      if (field == null || !field.isVisible()) {
         return;
      }

       Look look = Look.current();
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
      SearchTextLayout layout = this.searchTextLayout(field);
      int bx = layout.x();
      int by = layout.y();
      if (layout.selEnd() > layout.selStart()) {
         int x1 = bx + layout.selX1();
         int x2 = bx + layout.selX2();
         g.fill(RenderType.guiTextHighlight(), x1, by - 1, x2, by + 10, -16776961);
      }

      g.drawString(this.font, layout.shown(), bx, by, look.text(), false);
      if (focused && Util.getMillis() / 300L % 2L == 0L) {
         int cx = bx + layout.caretX();
         g.fill(cx, by - 1, cx + 1, by + 10, -3092272);
      }
   }

   private SearchTextLayout searchTextLayout(EditBox field) {
      String value = field.getValue();
      int displayPos = Math.max(0, Math.min(CreativeAccess.editBoxDisplayPos(field), value.length()));
      int innerWidth = field.getInnerWidth();
      int x = field.getX();
      int y = field.getY();
      int cursor = field.getCursorPosition();
      int highlight = CreativeAccess.editBoxHighlightPos(field);
      SearchTextLayout cached = this.searchTextLayout;
      if (cached != null && cached.font() == this.font && cached.x() == x && cached.y() == y
            && cached.innerWidth() == innerWidth && cached.displayPos() == displayPos
            && cached.cursor() == cursor && cached.highlight() == highlight
            && cached.value().equals(value)) {
         return cached;
      }

      String shown = this.font.plainSubstrByWidth(value.substring(displayPos), innerWidth);
      int shownLen = shown.length();
      int selStart = Math.max(0, Math.min(Math.min(cursor, highlight) - displayPos, shownLen));
      int selEnd = Math.max(0, Math.min(Math.max(cursor, highlight) - displayPos, shownLen));
      int selX1 = this.font.width(shown.substring(0, selStart));
      int selX2 = this.font.width(shown.substring(0, selEnd));
      int caret = Math.max(0, Math.min(cursor - displayPos, shownLen));
      int caretX = this.font.width(shown.substring(0, caret));
      SearchTextLayout layout = new SearchTextLayout(value, displayPos, cursor, highlight, innerWidth,
            x, y, this.font, shown, selStart, selEnd, selX1, selX2, caretX);
      this.searchTextLayout = layout;
      return layout;
   }

   private record SearchTextLayout(String value, int displayPos, int cursor, int highlight, int innerWidth,
         int x, int y, Font font, String shown, int selStart, int selEnd, int selX1, int selX2, int caretX) {
   }

   @Nullable
   private Component line(CreativeModeTab tab) {
      return switch (tab.getType()) {
         case INVENTORY -> null;
         case HOTBAR -> {
            if (this.minecraft == null) {
               yield null;
            }
            yield Component.translatable("inventory.hotbarInfo",
                  new Object[]{this.minecraft.options.keySaveHotbarActivator.getTranslatedKeyMessage(), HOTBAR_SLOTS});
         }
         default -> {
            int n = ((ItemPickerMenu)this.menu).items.size();
            if (this.lineCount == null || this.lineCountN != n) {
               this.lineCountN = n;
               this.lineCount = Component.translatable(
                     n == 1 ? "creativeinv.menu.creative.item" : "creativeinv.menu.creative.items", new Object[]{n});
            }
            yield this.lineCount;
         }
      };
   }

    private void item(ItemStack stack, int cellX, int cellY) {
      if (!stack.isEmpty()) {
         this.batch.add(stack, cellX + 1, cellY + 1);
      }
   }

    private void grid(GuiGraphics g, int mouseX, int mouseY) {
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
         boolean hovered = this.grabbed || ScrollbarGeometry.hitTrack(
            mouseX, mouseY, bx + ScrollbarPainter.THUMB_WIDTH / 2, gy,
            track, ScrollbarPainter.HIT_HALF_WIDTH
         );
         Theme theme = Theme.current();
         ScrollbarPainter.draw(g, theme, theme.palette(), bx + 2, ty, thumb, hovered, this.grabbed);
      }
   }

   private void inventory(GuiGraphics g, Look look, int mouseX, int mouseY) {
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
            for (int[] span : this.cachedArmorSpans) {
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
   private List<int[]> computeArmorSpans() {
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
      for (int[] span : this.cachedArmorSpans) {
         UiDraw.outline(g, x + span[0] - 1, y + span[1] - 1, span[2] + 2, span[3] + 2, border, 0);
      }
   }

   private void dock(GuiGraphics g, Look look, CreativeModeTab tab, int mouseX, int mouseY) {
      boolean inventory = tab.getType() == Type.INVENTORY;
      int x = this.leftPos;
      int y = this.topPos + this.hotbarY;
      int hx = x + (inventory ? this.midX : this.hotbarX);
      boolean checker = Theme.current().gridStyle() == GridStyle.CHECKER;
      int border = Theme.current().slots().border();
      int hotbarHover = inventory ? -1 : SlotHighlight.hotbarColumn(mouseX, mouseY, hx, y);
      g.drawString(this.font, HOTBAR_LABEL, hx, y - 11, look.dim(), look.shadow());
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
         g.drawString(this.font, RECENT_LABEL, x + this.recentX, y - 11, look.dim(), look.shadow());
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

}
