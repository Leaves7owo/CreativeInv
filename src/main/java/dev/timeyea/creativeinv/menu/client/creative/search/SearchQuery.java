package dev.timeyea.creativeinv.menu.client.creative.search;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import org.jetbrains.annotations.Nullable;

/**
 * JEI-style search query parser, ported from JEI 15.75.0's SearchTokenizer and
 * ElementPrefixParser basics. JEI is licensed under the MIT License; see
 * THIRD_PARTY_NOTICES.md in the project root for the full notice.
 *
 * <p>Supported syntax: space separated terms are AND, "|" is OR, a leading "-" is NOT,
 * quotes group text with spaces, backslash escapes the next character. Prefixes:
 * '@' mod name, '#' tag, '$' tooltip. A bare prefix (for example just "@") is ignored,
 * matching JEI's behavior. Unknown prefixes are treated as plain text.</p>
 */
public final class SearchQuery {
   private SearchQuery() {
   }

   public record Term(char prefix, String text) {
   }

   public record Group(List<Term> positive, List<Term> negative) {
   }

   public static List<Group> parse(@Nullable String raw) {
      if (raw == null || raw.isEmpty()) {
         return List.of();
      }

      List<Token> tokens = tokenize(raw.toLowerCase(Locale.ROOT));
      if (tokens.isEmpty()) {
         return List.of();
      }

      List<List<Token>> rawGroups = splitByOperators(tokens);
      List<Group> groups = new ArrayList<>(rawGroups.size());
      for (List<Token> rawGroup : rawGroups) {
         List<Term> positive = new ArrayList<>();
         List<Term> negative = new ArrayList<>();
         for (Token token : rawGroup) {
            Term term = parseTerm(token.text());
            if (term == null) {
               continue;
            }

            if (token.exclusion()) {
               negative.add(term);
            } else {
               positive.add(term);
            }
         }

         if (!positive.isEmpty() || !negative.isEmpty()) {
            groups.add(new Group(List.copyOf(positive), List.copyOf(negative)));
         }
      }

      return List.copyOf(groups);
   }

   static boolean hasTooltipTerm(List<Group> groups) {
      for (Group group : groups) {
         for (Term term : group.positive()) {
            if (term.prefix() == '$') {
               return true;
            }
         }
         for (Term term : group.negative()) {
            if (term.prefix() == '$') {
               return true;
            }
         }
      }

      return false;
   }

   /** True when any term needs the item name/tag/mod index rather than only tooltips. */
   static boolean needsIndex(List<Group> groups) {
      return usesPrefix(groups, '\0') || usesPrefix(groups, '@') || usesPrefix(groups, '#');
   }

   /** True when any positive or negative term uses the given prefix ({@code \0} = plain). */
   static boolean usesPrefix(List<Group> groups, char prefix) {
      for (Group group : groups) {
         for (Term term : group.positive()) {
            if (term.prefix() == prefix) {
               return true;
            }
         }
         for (Term term : group.negative()) {
            if (term.prefix() == prefix) {
               return true;
            }
         }
      }

      return false;
   }

   @Nullable
   private static Term parseTerm(String text) {
      char first = text.charAt(0);
      if (first != '@' && first != '#' && first != '$') {
         return new Term('\0', text);
      }

      if (text.length() == 1) {
         return null;
      }

      String term = text.substring(1).trim();
      return term.isEmpty() ? null : new Term(first, term);
   }

   private record Token(String text, boolean exclusion, boolean operator) {
   }

   private static List<Token> tokenize(String filterText) {
      List<Token> tokens = new ArrayList<>();
      if (filterText.isEmpty()) {
         return tokens;
      }

      StringBuilder current = new StringBuilder();
      boolean insideQuotes = false;
      boolean exclusion = false;
      boolean escaped = false;
      for (int i = 0; i < filterText.length(); i++) {
         char c = filterText.charAt(i);
         if (escaped) {
            current.append(c);
            escaped = false;
         } else if (c == '\\') {
            escaped = true;
         } else if (c == '"') {
            if (insideQuotes) {
               addToken(tokens, current, exclusion);
               current.setLength(0);
               insideQuotes = false;
               exclusion = false;
            } else if (!current.isEmpty() && !isPrefix(current.toString())) {
               addToken(tokens, current, exclusion);
               current.setLength(0);
               exclusion = false;
            } else {
               insideQuotes = true;
            }
         } else if (!insideQuotes && Character.isWhitespace(c)) {
            if (!current.isEmpty()) {
               addToken(tokens, current, exclusion);
               current.setLength(0);
            }

            exclusion = false;
         } else if (!insideQuotes && c == '|') {
            if (!current.isEmpty()) {
               addToken(tokens, current, exclusion);
               current.setLength(0);
            }

            tokens.add(new Token("|", false, true));
            exclusion = false;
         } else if (!insideQuotes && current.isEmpty() && c == '-') {
            exclusion = true;
         } else {
            current.append(c);
         }
      }

      if (!current.isEmpty() || insideQuotes) {
         addToken(tokens, current, exclusion);
      }

      return tokens;
   }

   private static List<List<Token>> splitByOperators(List<Token> tokens) {
      List<List<Token>> groups = new ArrayList<>();
      List<Token> current = new ArrayList<>();
      for (Token token : tokens) {
         if (token.operator()) {
            groups.add(current);
            current = new ArrayList<>();
         } else {
            current.add(token);
         }
      }

      groups.add(current);
      return groups;
   }

   private static void addToken(List<Token> tokens, StringBuilder content, boolean exclusion) {
      String text = content.toString().trim();
      if (!text.isEmpty()) {
         tokens.add(new Token(text, exclusion, false));
      }
   }

   private static boolean isPrefix(String text) {
      if (text.length() != 1) {
         return false;
      }

      char c = text.charAt(0);
      return !Character.isLetterOrDigit(c) && c != '-' && c != '|';
   }
}
