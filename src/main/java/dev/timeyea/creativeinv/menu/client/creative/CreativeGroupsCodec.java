package dev.timeyea.creativeinv.menu.client.creative;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.util.ArrayList;
import java.util.List;
import org.jetbrains.annotations.Nullable;

/**
 * Pure JSON parsing for {@code creativeinv-groups.json}: schema-2 modern groups and the legacy
 * schema-1 shape. Free of loader-dependent statics so it can be unit tested.
 */
final class CreativeGroupsCodec {
    static final int SCHEMA = 2;

    record LegacyGroup(@Nullable String anchor, @Nullable String id, @Nullable String name, List<String> members) {
    }

    /**
     * @param modern       true when the groups use the schema-2 "tabs" layout
     * @param needsRewrite true when the file should be written back with the schema marker
     */
    record Parsed(boolean modern, boolean needsRewrite, List<ModGroupDef> definitions,
            @Nullable List<LegacyGroup> legacy) {
    }

    private CreativeGroupsCodec() {
    }

    /**
     * @throws IllegalArgumentException when the root has no {@code groups} array
     */
    static Parsed parse(JsonObject root) {
        int schema = 0;
        JsonElement schemaElement = root.get("schema");
        if (schemaElement != null && schemaElement.isJsonPrimitive()) {
            try {
                schema = schemaElement.getAsInt();
            } catch (RuntimeException ignored) {
                schema = 0;
            }
        }
        JsonElement groupsElement = root.get("groups");
        if (groupsElement == null || !groupsElement.isJsonArray()) {
            throw new IllegalArgumentException("missing groups array");
        }
        JsonArray groups = groupsElement.getAsJsonArray();
        boolean migrated = false;
        if (schema <= 0 && looksModern(groups)) {
            // A file without the schema marker whose groups already carry "tabs"
            // lists is a schema-2 store written by an older build; read it as
            // modern and rewrite it with the marker so it is self-describing.
            schema = SCHEMA;
            migrated = true;
        }
        if (schema >= SCHEMA) {
            return new Parsed(true, migrated, ModGroupDefs.normalize(readModern(groups)), null);
        }
        return new Parsed(false, false, List.of(), readLegacy(groups));
    }

    static List<ModGroupDef> readModern(JsonArray groups) {
        List<ModGroupDef> out = new ArrayList<>();
        for (int i = 0; i < groups.size(); i++) {
            try {
                JsonElement element = groups.get(i);
                if (!element.isJsonObject()) {
                    continue;
                }
                JsonObject obj = element.getAsJsonObject();
                String id = string(obj, "id");
                if (id == null || id.isBlank()) {
                    continue;
                }
                List<String> tabs = new ArrayList<>();
                JsonElement tabsElement = obj.get("tabs");
                if (tabsElement != null && tabsElement.isJsonArray()) {
                    for (JsonElement tab : tabsElement.getAsJsonArray()) {
                        if (isString(tab)) {
                            tabs.add(tab.getAsString());
                        }
                    }
                }
                // Old "icon", "anchor" and "members" fields are deliberately ignored.
                out.add(new ModGroupDef(id, string(obj, "name"), tabs));
            } catch (RuntimeException ignored) {
                // Skip malformed groups.
            }
        }
        return out;
    }

    static List<LegacyGroup> readLegacy(JsonArray groups) {
        List<LegacyGroup> out = new ArrayList<>();
        for (int i = 0; i < groups.size(); i++) {
            try {
                JsonElement element = groups.get(i);
                if (!element.isJsonObject()) {
                    continue;
                }
                JsonObject obj = element.getAsJsonObject();
                String anchor = string(obj, "anchor");
                String id = string(obj, "id");
                String name = string(obj, "name");
                List<String> members = new ArrayList<>();
                JsonElement membersElement = obj.get("members");
                if (membersElement != null && membersElement.isJsonArray()) {
                    for (JsonElement member : membersElement.getAsJsonArray()) {
                        if (isString(member)) {
                            members.add(member.getAsString());
                        }
                    }
                }
                if ((anchor == null || anchor.isBlank()) && (id == null || id.isBlank())) {
                    continue;
                }
                out.add(new LegacyGroup(anchor, id, name, List.copyOf(members)));
            } catch (RuntimeException ignored) {
                // Skip malformed groups.
            }
        }
        return out;
    }

    /** True when the first group object already uses the schema-2 "tabs" array layout. */
    static boolean looksModern(JsonArray groups) {
        for (int i = 0; i < groups.size(); i++) {
            JsonElement element = groups.get(i);
            if (element.isJsonObject()) {
                JsonElement tabs = element.getAsJsonObject().get("tabs");
                return tabs != null && tabs.isJsonArray();
            }
        }
        return false;
    }

    private static boolean isString(JsonElement element) {
        return element != null && element.isJsonPrimitive() && element.getAsJsonPrimitive().isString();
    }

    private static String string(JsonObject obj, String member) {
        JsonElement element = obj.get(member);
        return isString(element) ? element.getAsString() : null;
    }
}
