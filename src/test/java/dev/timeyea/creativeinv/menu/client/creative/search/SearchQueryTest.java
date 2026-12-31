package dev.timeyea.creativeinv.menu.client.creative.search;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;

class SearchQueryTest {
   @Test
   void plainTerm() {
      List<SearchQuery.Group> groups = SearchQuery.parse("stone");
      assertEquals(1, groups.size());
      assertEquals(List.of(new SearchQuery.Term('\0', "stone")), groups.get(0).positive());
      assertTrue(groups.get(0).negative().isEmpty());
   }

   @Test
   void lowercasesInput() {
      assertEquals(List.of(new SearchQuery.Term('\0', "stone")), SearchQuery.parse("STONE").get(0).positive());
   }

   @Test
   void parsesPrefixes() {
      List<SearchQuery.Term> terms = SearchQuery.parse("#log $durability @minecraft").get(0).positive();
      assertEquals(3, terms.size());
      assertEquals(new SearchQuery.Term('#', "log"), terms.get(0));
      assertEquals(new SearchQuery.Term('$', "durability"), terms.get(1));
      assertEquals(new SearchQuery.Term('@', "minecraft"), terms.get(2));
   }

   @Test
   void orOperatorSplitsGroups() {
      List<SearchQuery.Group> groups = SearchQuery.parse("a|b");
      assertEquals(2, groups.size());
      assertEquals(List.of(new SearchQuery.Term('\0', "a")), groups.get(0).positive());
      assertEquals(List.of(new SearchQuery.Term('\0', "b")), groups.get(1).positive());
   }

   @Test
   void leadingDashExcludes() {
      SearchQuery.Group group = SearchQuery.parse("a -b").get(0);
      assertEquals(List.of(new SearchQuery.Term('\0', "a")), group.positive());
      assertEquals(List.of(new SearchQuery.Term('\0', "b")), group.negative());
   }

   @Test
   void exclusionWithoutPositive() {
      SearchQuery.Group group = SearchQuery.parse("-a").get(0);
      assertTrue(group.positive().isEmpty());
      assertEquals(List.of(new SearchQuery.Term('\0', "a")), group.negative());
   }

   @Test
   void quotesGroupWords() {
      List<SearchQuery.Group> groups = SearchQuery.parse("\"iron ingot\"");
      assertEquals(1, groups.size());
      assertEquals(List.of(new SearchQuery.Term('\0', "iron ingot")), groups.get(0).positive());
   }

   @Test
   void quotedPrefixTerm() {
      assertEquals(List.of(new SearchQuery.Term('@', "foo bar")), SearchQuery.parse("@\"foo bar\"").get(0).positive());
   }

   @Test
   void barePrefixesAreIgnored() {
      assertTrue(SearchQuery.parse("@").isEmpty());
      assertTrue(SearchQuery.parse("#").isEmpty());
      assertTrue(SearchQuery.parse("$").isEmpty());
      assertTrue(SearchQuery.parse("|").isEmpty());
      assertTrue(SearchQuery.parse("   ").isEmpty());
   }

   @Test
   void backslashEscapesSpecialCharacters() {
      assertEquals(List.of(new SearchQuery.Term('\0', "-a")), SearchQuery.parse("\\-a").get(0).positive());
      List<SearchQuery.Group> escapedPipe = SearchQuery.parse("a\\|b");
      assertEquals(1, escapedPipe.size());
      assertEquals(List.of(new SearchQuery.Term('\0', "a|b")), escapedPipe.get(0).positive());
      List<SearchQuery.Group> escapedSpace = SearchQuery.parse("a\\ b");
      assertEquals(1, escapedSpace.size());
      assertEquals(List.of(new SearchQuery.Term('\0', "a b")), escapedSpace.get(0).positive());
   }

   @Test
   void unknownPrefixIsPlainText() {
      assertEquals(List.of(new SearchQuery.Term('\0', "^foo")), SearchQuery.parse("^foo").get(0).positive());
      assertEquals(List.of(new SearchQuery.Term('\0', "minecraft:stone")), SearchQuery.parse("minecraft:stone").get(0).positive());
   }

   @Test
   void detectsOnlyTooltipPrefixTerms() {
      assertTrue(SearchQuery.hasTooltipTerm(SearchQuery.parse("$durability")));
      assertTrue(SearchQuery.hasTooltipTerm(SearchQuery.parse("stone -$durability")));
      assertFalse(SearchQuery.hasTooltipTerm(SearchQuery.parse("foo$bar stone")));
      assertFalse(SearchQuery.hasTooltipTerm(SearchQuery.parse("@$foo")));
      assertFalse(SearchQuery.hasTooltipTerm(SearchQuery.parse("$")));
      assertFalse(SearchQuery.hasTooltipTerm(SearchQuery.parse("stone")));
   }

   @Test
   void tooltipOnlyQueriesSkipNameIndex() {
      assertFalse(SearchQuery.needsIndex(SearchQuery.parse("$durability")));
      assertFalse(SearchQuery.needsIndex(SearchQuery.parse("$durability -$binding")));
      assertFalse(SearchQuery.needsIndex(SearchQuery.parse("$")));
      assertTrue(SearchQuery.needsIndex(SearchQuery.parse("stone")));
      assertTrue(SearchQuery.needsIndex(SearchQuery.parse("@minecraft $durability")));
      assertTrue(SearchQuery.needsIndex(SearchQuery.parse("-$durability stone")));
      assertTrue(SearchQuery.needsIndex(SearchQuery.parse("#log")));
   }
}
