package dev.timeyea.creativeinv.menu.client.creative;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonParser;
import java.util.List;
import org.junit.jupiter.api.Test;

class CreativeGroupsCodecTest {
    private static CreativeGroupsCodec.Parsed parse(String text) {
        return CreativeGroupsCodec.parse(JsonParser.parseString(text).getAsJsonObject());
    }

    @Test
    void modernSchemaTwoGroupsSkipInvalidEntries() {
        CreativeGroupsCodec.Parsed parsed = parse("""
                {
                  "schema": 2,
                  "groups": [
                    {"id": "create", "name": "Create", "tabs": ["create:main", 7, "create:extra"]},
                    {"id": "", "tabs": []},
                    42,
                    {"name": "no id"},
                    {"id": "custom:mine", "tabs": []}
                  ]
                }
                """);
        assertTrue(parsed.modern());
        assertFalse(parsed.needsRewrite());
        assertNull(parsed.legacy());
        assertEquals(2, parsed.definitions().size());
        ModGroupDef first = parsed.definitions().get(0);
        assertEquals("create", first.id());
        assertEquals("Create", first.name());
        assertEquals(List.of("create:main", "create:extra"), first.tabs());
        assertEquals("custom:mine", parsed.definitions().get(1).id());
    }

    @Test
    void missingSchemaWithTabsLayoutIsModernAndRewritten() {
        CreativeGroupsCodec.Parsed parsed = parse("""
                {"groups": [{"id": "create", "tabs": ["create:main"]}]}
                """);
        assertTrue(parsed.modern());
        assertTrue(parsed.needsRewrite());
        assertEquals(1, parsed.definitions().size());
        assertNull(parsed.legacy());

        CreativeGroupsCodec.Parsed zero = parse("""
                {"schema": 0, "groups": [{"id": "create", "tabs": []}]}
                """);
        assertTrue(zero.modern());
        assertTrue(zero.needsRewrite());
    }

    @Test
    void missingSchemaLegacyGroupsAreReadWithoutRewrite() {
        CreativeGroupsCodec.Parsed parsed = parse("""
                {
                  "groups": [
                    {"anchor": "create", "name": "Create", "members": ["create", "minecraft"]},
                    {"id": "custom:foo", "members": ["x", 3]},
                    {"name": "nameless"},
                    7
                  ]
                }
                """);
        assertFalse(parsed.modern());
        assertFalse(parsed.needsRewrite());
        assertTrue(parsed.definitions().isEmpty());
        List<CreativeGroupsCodec.LegacyGroup> legacy = parsed.legacy();
        assertNotNull(legacy);
        assertEquals(2, legacy.size());
        CreativeGroupsCodec.LegacyGroup first = legacy.get(0);
        assertEquals("create", first.anchor());
        assertNull(first.id());
        assertEquals("Create", first.name());
        assertEquals(List.of("create", "minecraft"), first.members());
        CreativeGroupsCodec.LegacyGroup second = legacy.get(1);
        assertNull(second.anchor());
        assertEquals("custom:foo", second.id());
        assertEquals(List.of("x"), second.members());
    }

    @Test
    void numericSchemaOneStaysLegacyEvenWithTabs() {
        CreativeGroupsCodec.Parsed parsed = parse("""
                {"schema": 1, "groups": [{"id": "create", "tabs": []}]}
                """);
        assertFalse(parsed.modern());
        assertFalse(parsed.needsRewrite());
        List<CreativeGroupsCodec.LegacyGroup> legacy = parsed.legacy();
        assertNotNull(legacy);
        assertEquals(1, legacy.size());
        assertEquals("create", legacy.get(0).id());
    }

    @Test
    void numericStringSchemaIsTolerated() {
        CreativeGroupsCodec.Parsed parsed = parse("""
                {"schema": "2", "groups": [{"id": "create", "tabs": []}]}
                """);
        assertTrue(parsed.modern());
        assertFalse(parsed.needsRewrite());
    }

    @Test
    void unparseableSchemaFallsBackToZeroAndLegacyShape() {
        CreativeGroupsCodec.Parsed parsed = parse("""
                {"schema": true, "groups": [{"anchor": "create"}]}
                """);
        assertFalse(parsed.modern());
        assertFalse(parsed.needsRewrite());
        assertNotNull(parsed.legacy());
    }

    @Test
    void looksModernSkipsNonObjectEntries() {
        CreativeGroupsCodec.Parsed parsed = parse("""
                {"groups": [7, {"id": "create", "tabs": []}]}
                """);
        assertTrue(parsed.modern());
        assertTrue(parsed.needsRewrite());
    }

    @Test
    void missingOrNonArrayGroupsAreRejected() {
        assertThrows(IllegalArgumentException.class, () -> parse("""
                {"schema": 2}
                """));
        assertThrows(IllegalArgumentException.class, () -> parse("""
                {"schema": 2, "groups": {"id": "create"}}
                """));
        assertThrows(IllegalArgumentException.class, () -> parse("""
                {"schema": 2, "groups": "nope"}
                """));
    }
}
