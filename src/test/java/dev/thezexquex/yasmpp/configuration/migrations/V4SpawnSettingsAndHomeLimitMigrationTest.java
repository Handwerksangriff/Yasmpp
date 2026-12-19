package dev.thezexquex.yasmpp.configuration.migrations;

import org.junit.jupiter.api.Test;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.node.ObjectNode;

import static org.junit.jupiter.api.Assertions.*;

class V4SpawnSettingsAndHomeLimitMigrationTest {

    private static ObjectNode parse(String json) {
        return (ObjectNode) JsonMapper.builder().build().readTree(json);
    }

    @Test
    void teleportCoolDownMovesToSpawnAndHomeShopIsRemoved() {
        var root = parse("""
                {
                  "teleport": {"cancelOnMove": true, "teleportCoolDownInSeconds": 7},
                  "homes": {
                    "enabled": true,
                    "teleportCoolDownInSeconds": 10,
                    "homeSlots": [{"index": 1, "currencyName": "DIAMOND", "amount": 64}],
                    "lockedHomeSlotMaterial": "IRON_BARS",
                    "unlockedHomeSlotMaterial": "SLIME_BALL",
                    "homeShopGuiStructure": ["x x x"]
                  }
                }""");

        V4SpawnSettingsAndHomeLimitMigration.migrateConfig(root);

        assertEquals(7, root.path("spawn").path("teleportCoolDownInSeconds").asInt());
        assertFalse(root.path("teleport").has("teleportCoolDownInSeconds"));
        assertTrue(root.path("teleport").path("cancelOnMove").asBoolean());
        var homes = root.path("homes");
        assertFalse(homes.has("homeSlots"));
        assertFalse(homes.has("lockedHomeSlotMaterial"));
        assertFalse(homes.has("unlockedHomeSlotMaterial"));
        assertFalse(homes.has("homeShopGuiStructure"));
        assertTrue(homes.path("enabled").asBoolean());
        assertEquals(10, homes.path("teleportCoolDownInSeconds").asInt());
    }

    @Test
    void missingSettingsAreLeftAlone() {
        var root = parse("{\"general\": {}}");

        V4SpawnSettingsAndHomeLimitMigration.migrateConfig(root);

        assertFalse(root.has("spawn"));
        assertFalse(root.has("homes"));
    }
}
