package dev.timeyea.creativeinv.menu.client.creative.search;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class PinyinTest {
   @Test
   void fallbackMatchesFullInitialAndMixed() {
      assertTrue(Pinyin.available());
      assertTrue(Pinyin.contains("钻石镐", "zuanshigao"));
      assertTrue(Pinyin.contains("钻石镐", "zsg"));
      assertTrue(Pinyin.contains("钻石镐", "zsgao"));
      assertTrue(Pinyin.contains("钻石镐", "钻石gao"));
      assertTrue(Pinyin.contains("钻石镐", "zuan"));
   }

   @Test
   void matchesAnywhereInName() {
      assertTrue(Pinyin.contains("铁镐", "gao"));
      assertTrue(Pinyin.contains("铁镐", "tie"));
      assertTrue(Pinyin.contains("附魔铁剑", "tiejian"));
   }

   @Test
   void handlesPolyphonicCharacters() {
      assertTrue(Pinyin.contains("重", "zhong"));
      assertTrue(Pinyin.contains("重", "chong"));
      assertTrue(Pinyin.contains("长", "chang"));
      assertTrue(Pinyin.contains("长", "zhang"));
   }

   @Test
   void rejectsUnrelatedQueries() {
      assertFalse(Pinyin.contains("钻石镐", "xyz"));
      assertFalse(Pinyin.contains("钻石镐", "abc"));
   }

   @Test
   void latinNamesUseLiteralMatching() {
      assertTrue(Pinyin.contains("Diamond Pickaxe", "pick"));
      assertFalse(Pinyin.contains("Diamond Pickaxe", "zsg"));
   }

   @Test
   void treeSearchReportsIndices() {
      Object tree = Pinyin.newTreeSearcher();
      assertNotNull(tree);
      Pinyin.put(tree, "钻石镐", 0);
      Pinyin.put(tree, "铁镐", 1);
      Pinyin.put(tree, "Diamond Sword", 2);

      List<Integer> gao = new ArrayList<>();
      Pinyin.search(tree, "gao", 3, gao::add);
      assertEquals(List.of(0, 1), gao);

      List<Integer> zsg = new ArrayList<>();
      Pinyin.search(tree, "zsg", 3, zsg::add);
      assertEquals(List.of(0), zsg);

      List<Integer> diamond = new ArrayList<>();
      Pinyin.search(tree, "diamond", 3, diamond::add);
      assertEquals(List.of(2), diamond);
   }
}
