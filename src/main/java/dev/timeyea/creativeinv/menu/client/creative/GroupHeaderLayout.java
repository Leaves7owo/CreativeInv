package dev.timeyea.creativeinv.menu.client.creative;

/**
 * Pure geometry for a sidebar group caption with an optional trailing hairline.
 */
public final class GroupHeaderLayout {
   public static final int RULE_GAP = 4;
   public static final int MIN_RULE = 8;
   private static final int RULE_Y_IN_ROW = 8;

   private GroupHeaderLayout() {
   }

   public static boolean fits(int labelWidth, int captionRoom) {
      return labelWidth <= captionRoom;
   }

   public static int ruleStart(int textX, int labelWidth) {
      return textX + labelWidth + RULE_GAP;
   }

   public static int ruleLength(int textX, int labelWidth, int rightEdge) {
      return Math.max(0, rightEdge - ruleStart(textX, labelWidth));
   }

   public static boolean ruleFits(int textX, int labelWidth, int rightEdge) {
      return ruleLength(textX, labelWidth, rightEdge) >= MIN_RULE;
   }

   public static boolean shouldDrawRule(boolean firstGroup, boolean labelFits, int textX, int labelWidth, int rightEdge) {
      return !firstGroup && labelFits && ruleFits(textX, labelWidth, rightEdge);
   }

   public static int ruleY(int captionTop) {
      return captionTop + RULE_Y_IN_ROW;
   }
}
