package dev.timeyea.creativeinv.menu.client.creative;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class CreativeSettingsLayoutTest {
   @Test
   void scalesFollowPanelPreset() {
      assertEquals(1.0F, CreativeSettingsLayout.scale("auto"));
      assertEquals(0.94F, CreativeSettingsLayout.scale(CreativeLayout.PANEL_MEDIUM));
      assertEquals(0.88F, CreativeSettingsLayout.scale(CreativeLayout.PANEL_SMALL));
      assertEquals(1.0F, CreativeSettingsLayout.scale("unknown"));

      assertEquals(256, CreativeSettingsLayout.panelW(1.0F));
      assertEquals(241, CreativeSettingsLayout.panelW(0.94F));
      assertEquals(225, CreativeSettingsLayout.panelW(0.88F));

      assertEquals(26, CreativeSettingsLayout.headH(1.0F));
      assertEquals(24, CreativeSettingsLayout.headH(0.94F));
      assertEquals(23, CreativeSettingsLayout.headH(0.88F));

      assertEquals(22, CreativeSettingsLayout.rowH(1.0F));
      assertEquals(21, CreativeSettingsLayout.rowH(0.94F));
      assertEquals(20, CreativeSettingsLayout.rowH(0.88F));

      assertEquals(30, CreativeSettingsLayout.footH(1.0F));
      assertEquals(28, CreativeSettingsLayout.footH(0.94F));
      assertEquals(26, CreativeSettingsLayout.footH(0.88F));

      assertEquals(240, CreativeSettingsLayout.panelH(1.0F));
      assertEquals(228, CreativeSettingsLayout.panelH(0.94F));
      assertEquals(217, CreativeSettingsLayout.panelH(0.88F));
   }

   @Test
   void panelAndFooterAnchorInsideScreen() {
      float scale = 1.0F;
      assertEquals(32, CreativeSettingsLayout.panelX(320, scale));
      assertEquals(10, CreativeSettingsLayout.panelY(260, scale));
      assertEquals(8, CreativeSettingsLayout.panelY(180, scale));
      assertEquals(220, CreativeSettingsLayout.footerY(260, scale));
      assertEquals(8, CreativeSettingsLayout.footerPadH(scale));
      assertEquals(7, CreativeSettingsLayout.footerPadH(0.88F));

      Rect reset = CreativeSettingsLayout.footerButton(320, 260, scale, 50, false);
      assertEquals(new Rect(40, 226, 50, 18), reset);
      Rect done = CreativeSettingsLayout.footerButton(320, 260, scale, 50, true);
      assertEquals(new Rect(230, 226, 50, 18), done);
      Rect close = CreativeSettingsLayout.closeRect(320, 260, scale);
      assertEquals(new Rect(268, 17, 12, 12), close);
   }

   @Test
   void segmentsAndSliderStayWithinControlColumn() {
      float scale = 1.0F;
      assertEquals(120, CreativeSettingsLayout.controlX(320, scale));
      assertEquals(160, CreativeSettingsLayout.controlW(scale));
      assertEquals(38, CreativeSettingsLayout.rowY(0, 260, scale));
      assertEquals(126, CreativeSettingsLayout.rowY(4, 260, scale));

      Rect first = CreativeSettingsLayout.segmentRect(0, 0, 3, 320, 260, scale);
      Rect second = CreativeSettingsLayout.segmentRect(0, 1, 3, 320, 260, scale);
      Rect third = CreativeSettingsLayout.segmentRect(0, 2, 3, 320, 260, scale);
      assertEquals(new Rect(120, 41, 51, 16), first);
      assertEquals(new Rect(174, 41, 51, 16), second);
      assertEquals(new Rect(228, 41, 51, 16), third);

      Rect track = CreativeSettingsLayout.sliderTrack(4, 320, 260, scale);
      assertEquals(new Rect(180, 135, 100, 4), track);
      assertEquals(12, CreativeSettingsLayout.sliderValue(0, 4, 12, 28, 320, 260, scale));
      assertEquals(12, CreativeSettingsLayout.sliderValue(183, 4, 12, 28, 320, 260, scale));
      assertEquals(20, CreativeSettingsLayout.sliderValue(230, 4, 12, 28, 320, 260, scale));
      assertEquals(28, CreativeSettingsLayout.sliderValue(999, 4, 12, 28, 320, 260, scale));
   }
}
