package dev.timeyea.creativeinv.menu.client.creative;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import net.minecraft.network.chat.Component;
import org.junit.jupiter.api.Test;

class ModPanelFilterTest {
   private static ModCatalog.Tab tab(String label, String namespace, boolean movable) {
      return new ModCatalog.Tab(null, Component.literal(label), movable, namespace + ":main", namespace);
   }

   private static ModCatalog.Group group(String id, String label, boolean custom, ModCatalog.Tab... tabs) {
      return new ModCatalog.Group(id, Component.literal(label), List.of(tabs), custom);
   }

   @Test
   void groupMatchesByLabelIdMemberNamespaceOrAnyTabTitle() {
      ModCatalog.Group group = group("custom:macaw", "Macaw's Mods", true,
            tab("Door", "mcwdoors", true), tab("Fence", "mcwfences", true));

      assertTrue(ModPanelFilter.matchesGroup(group, "macaw"));
      assertTrue(ModPanelFilter.matchesGroup(group, "custom:macaw"));
      assertTrue(ModPanelFilter.matchesGroup(group, "mcwdoors"));
      assertTrue(ModPanelFilter.matchesGroup(group, "fence"));
      assertTrue(ModPanelFilter.matchesGroup(group, "  "));
      assertTrue(ModPanelFilter.matchesGroup(group, null));
      assertFalse(ModPanelFilter.matchesGroup(group, "machines"));
   }

   @Test
   void matchingTabsKeepsOnlyTabsMatchingTheQuery() {
      ModCatalog.Group group = group("custom:macaw", "Macaw's Mods", true,
            tab("Door", "mcwdoors", true), tab("Fence", "mcwfences", true));

      assertEquals(List.of("Fence"), ModPanelFilter.matchingTabs(group, "fence")
            .stream().map(tab -> tab.label().getString()).toList());
      assertEquals(List.of("Door", "Fence"), ModPanelFilter.matchingTabs(group, "")
            .stream().map(tab -> tab.label().getString()).toList());
      assertTrue(ModPanelFilter.matchingTabs(group, "stone").isEmpty());
   }

   @Test
   void groupNameMatchingIgnoresTabTitlesButUsesMemberNamespaces() {
      ModCatalog.Group group = group("custom:macaw", "Macaw's Mods", true,
            tab("Door", "mcwdoors", true), tab("Fence", "mcwfences", true));

      assertTrue(ModPanelFilter.matchesGroupName(group, "Macaw"));
      assertTrue(ModPanelFilter.matchesGroupName(group, "mcwdoors"));
      assertFalse(ModPanelFilter.matchesGroupName(group, "Handle"));
   }

   @Test
   void defaultNamespaceGroupStillMatchesItsIdAndTabTitles() {
      ModCatalog.Group group = group("mydoors", "麦考的门", false,
            tab("Door", "mydoors", true), tab("Fence", "mydoors", true));

      assertTrue(ModPanelFilter.matchesGroup(group, "门"));
      assertTrue(ModPanelFilter.matchesGroup(group, "mydoors"));
      assertTrue(ModPanelFilter.matchesGroup(group, "fence"));
      assertFalse(ModPanelFilter.matchesGroup(group, "machines"));
   }
}
